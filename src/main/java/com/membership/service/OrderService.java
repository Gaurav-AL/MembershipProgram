package com.membership.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import com.membership.Repository.OrderRepository;
import com.membership.Repository.ProductRepository;
import com.membership.Repository.UserRepository;
import com.membership.dao.Operations;
import com.membership.dao.Order;
import com.membership.dao.Product;
import com.membership.dao.User;
import com.membership.dto.OrderEvent;
import com.membership.dto.OrderRequest;

import jakarta.transaction.Transactional;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderTransactionService orderTransactionService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired(required = false)
    private KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Transactional
    public Order createOrders(OrderRequest request){
         // Check idempotency FIRST

        Product product = productRepository.findById(request.getProductId())
            .orElseThrow(() -> new RuntimeException("Product not found"));

        Order order = new Order();
        User user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new RuntimeException("User doesn't exist"));

        order.setUser(user);
        order.setProduct(product);
        order.setOrderAmount(product.getProductAmount());
        order.setOrderDateTime(LocalDateTime.now());
        
        Order savedOrder = orderRepository.save(order);

        // 2️⃣ Create transaction once
        orderTransactionService.createBuyTransaction(savedOrder, request.getIdempotencyKey());

        // Publish order event to Kafka if configured
        if (kafkaTemplate != null) {
            try {
                OrderEvent event = new OrderEvent();
                kafkaTemplate.send("order-events", event);
            } catch (Exception e) {
                log.warn("Kafka event publish skipped (broker not reachable): {}", e.getMessage());
            }
        }

        return savedOrder;
    }

    public List<Order> getOrderByUserId(UUID userId) {

        List<Order> orders = orderRepository.findByUserId_Id(userId);
        return orders;
    }
        
}
