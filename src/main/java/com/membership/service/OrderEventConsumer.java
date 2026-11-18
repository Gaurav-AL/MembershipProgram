package com.membership.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import com.membership.Repository.OrderRepository;
import com.membership.Repository.UserMembershipRepository;
import com.membership.dao.MemberTier;
import com.membership.dao.User;
import com.membership.dao.UserMemberShipInfo;
import com.membership.dto.OrderEvent;

import jakarta.transaction.Transactional;

@Service
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserMembershipRepository membershipRepository;

    @Autowired
    private MembershipService membershipService;

    private static final int ORDER_COUNT_THRESHOLD = 10; // Upgrade if order count > 10
    private static final BigDecimal ORDER_AMOUNT_THRESHOLD = new BigDecimal("50000"); // Upgrade if total order amount > 50000

    @KafkaListener(topics = "order-events", groupId = "membership-service-group", autoStartup = "${spring.kafka.listener.auto-startup:false}")
    @Transactional
    public void handleOrderEvent(OrderEvent event) {
        log.info("Received order event: {}", event);

        User user = new User();
        user.setId(event.getUserId());

        // Get total orders and sum amount
        long totalOrders = orderRepository.findByUserId_Id(event.getUserId()).size();
        BigDecimal totalAmount = orderRepository.sumOrderAmountByUserId(event.getUserId());
        if (totalAmount == null) totalAmount = BigDecimal.ZERO;

        log.info("User {} has {} total orders, total amount: {}", event.getUserId(), totalOrders, totalAmount);

        boolean shouldUpgrade = totalOrders > ORDER_COUNT_THRESHOLD || totalAmount.compareTo(ORDER_AMOUNT_THRESHOLD) > 0;

        if (shouldUpgrade) {
            // Check current membership
            UserMemberShipInfo membership = membershipRepository.findByUser(user).orElse(null);
            if (membership != null) {
                MemberTier currentTier = membership.getMemberTier();
                MemberTier nextTier = getNextTier(currentTier);
                if (nextTier != currentTier) {
                    log.info("Upgrading user {} from {} to {} (orders: {}, amount: {})", event.getUserId(), currentTier, nextTier, totalOrders, totalAmount);
                    membership.setMemberTier(nextTier);
                    membershipRepository.save(membership);
                    // Optionally, create a transaction or log the upgrade
                } else {
                    log.info("User {} is already at highest tier", event.getUserId());
                }
            } else {
                log.warn("No membership found for user {}", event.getUserId());
            }
        }
    }

    private MemberTier getNextTier(MemberTier current) {
        return switch (current) {
            case SILVER -> MemberTier.GOLD;
            case GOLD -> MemberTier.PLATINUM;
            case PLATINUM -> MemberTier.PLATINUM;
        };
    }
}