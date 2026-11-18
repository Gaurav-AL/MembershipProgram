package com.membership.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import com.membership.dao.IdempotencyStatus;
import com.membership.dao.Operations;
import com.membership.dto.IdempotentRecord;
import jakarta.transaction.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class IdempotencyExecutorService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyExecutorService.class);

    @Autowired(required = false)
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    // High-performance thread-safe in-memory fallback for zero-cost / single-node deployment
    private final ConcurrentHashMap<String, String> localMemoryCache = new ConcurrentHashMap<>();
    private volatile boolean redisDegraded = false;

    @Transactional
    public <T> T execute(
            String idempotencyKey,
            Operations operation,
            String canonicalRequest,
            Supplier<T> businessLogic,
            TypeReference<T> responseType) {

        String requestHash = HashUtil.sha256(idempotencyKey + "|" + operation + "|" + canonicalRequest);
        String redisCachedKey = "idem:" + idempotencyKey + ":" + operation;

        String cachedResponse = getCachedValue(redisCachedKey);

        if (cachedResponse != null) {
            log.info("Cache Hit found record {} with key {}", cachedResponse, redisCachedKey);
            IdempotentRecord record = deserialize(cachedResponse);

            if (!record.getRequestHash().equals(requestHash)) {
                throw new IllegalStateException("Same Key with different Payload been requested");
            }

            if (record.getStatus() == IdempotencyStatus.SUCCESS) {
                return deserialize(record.getResponse(), responseType);
            }

            throw new IllegalStateException("Request already In Progress");
        }

        log.info("Cache Miss record not found with key {}", redisCachedKey);

        IdempotentRecord idempotentRecord = new IdempotentRecord();
        idempotentRecord.setRequestHash(requestHash);
        idempotentRecord.setStatus(IdempotencyStatus.IN_PROGRESS);
        idempotentRecord.setCreatedAt(LocalDateTime.now());

        try {
            putCachedValue(redisCachedKey, serialize(idempotentRecord), Duration.ofMinutes(10));

            T result = businessLogic.get();

            idempotentRecord.setStatus(IdempotencyStatus.SUCCESS);
            idempotentRecord.setResponse(serialize(result));
            idempotentRecord.setCreatedAt(LocalDateTime.now());

            putCachedValue(redisCachedKey, serialize(idempotentRecord), Duration.ofHours(24));

            return result;

        } catch (Exception e) {
            evictCachedValue(redisCachedKey);
            throw e;
        }
    }

    private String getCachedValue(String key) {
        if (redisTemplate != null && !redisDegraded) {
            try {
                return redisTemplate.opsForValue().get(key);
            } catch (Exception e) {
                log.warn("Redis read failed, degrading to in-memory idempotency cache: {}", e.getMessage());
                redisDegraded = true;
            }
        }
        return localMemoryCache.get(key);
    }

    private void putCachedValue(String key, String value, Duration ttl) {
        if (redisTemplate != null && !redisDegraded) {
            try {
                redisTemplate.opsForValue().set(key, value, ttl);
                return;
            } catch (Exception e) {
                log.warn("Redis write failed, falling back to local memory: {}", e.getMessage());
                redisDegraded = true;
            }
        }
        localMemoryCache.put(key, value);
    }

    private void evictCachedValue(String key) {
        if (redisTemplate != null && !redisDegraded) {
            try {
                redisTemplate.delete(key);
                return;
            } catch (Exception e) {
                redisDegraded = true;
            }
        }
        localMemoryCache.remove(key);
    }

    private String serialize(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new RuntimeException("Serialization failed", e);
        }
    }

    private IdempotentRecord deserialize(String value) {
        try {
            return objectMapper.readValue(value, IdempotentRecord.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private <T> T deserialize(String value, TypeReference<T> type) {
        try {
            return objectMapper.readValue(value, type);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
