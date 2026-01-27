package com.membership.controllers;


import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.membership.dao.Operations;
import com.membership.dao.Order;
import com.membership.dto.OrderRequest;
import com.membership.service.IdempotencyExecutorService;
import com.membership.service.OrderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import tools.jackson.core.type.TypeReference;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/orders")
@Tag(name = "Order Management", description = "APIs for managing orders: create order, get orders by user")
public class OrderController {
    
    @Autowired
    private OrderService orderService;

    @Autowired
    private IdempotencyExecutorService idempotencyExecutorService;

    @PostMapping("/create")
    @Operation(summary = "Create a new order", description = "Creates a new order for a user and product")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "User or product not found")
    })
    public ResponseEntity<?> createOrder(
        @RequestHeader("Idempotency-Key") String key,
        @RequestBody @Validated OrderRequest request)
    {
        String canonicalString =  request.getProductId() +"|" + request.getProductId() +"|" ; 
        
        Order response = idempotencyExecutorService.execute(key,
                                                    Operations.POST_UPGRADE, 
                                                    canonicalString,
                                                    () -> orderService.createOrders(request),
                                                    new TypeReference<Order>() {});

        return ResponseEntity.ok(response);
    }

    @GetMapping("/get")
    @Operation(summary = "Get orders by user ID", description = "Retrieves all orders for a specific user")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Orders retrieved"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<?>  getOrderByUserId(
        @RequestHeader("Idempotency-Key") String key,
        @RequestParam("userId") UUID userId) {
        String canonicalString =  userId +"|";

        List<Order> response = idempotencyExecutorService.execute(key,
                                                    Operations.POST_UPGRADE,
                                                    canonicalString,
                                                    () -> orderService.getOrderByUserId(userId),
                                                    new TypeReference<List<Order>>() {});

        return ResponseEntity.ok(response);
    }
    

}
