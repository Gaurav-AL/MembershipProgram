package com.membership.controllers;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.membership.dao.Operations;
import com.membership.dao.UserMemberShipInfo;
import com.membership.dto.PlanRequest;
import com.membership.service.IdempotencyExecutorService;
import com.membership.service.MembershipService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import tools.jackson.core.type.TypeReference;

@RestController
@RequestMapping("/api/membership")
@Tag(name = "Membership Management", description = "APIs for managing user memberships: subscribe, upgrade, downgrade, cancel, and get info")
public class MembershipController {

    @Autowired
    private MembershipService membershipService;

    @Autowired
    private IdempotencyExecutorService idempotencyExecutorService;

    @PostMapping("/subscribe")
    @Operation(summary = "Subscribe to a membership plan", description = "Allows a user to subscribe to a new membership plan")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully subscribed"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "409", description = "User already has a membership")
    })
    public ResponseEntity<?> subscribe(
        @RequestHeader("Idempotency-Key") String key,
        @RequestBody @Validated PlanRequest request)
    {
        String canonicalString =  request.getPlanId() +"|" 
                                + request.getUserId() +"|" 
                                + request.getPlanTier() +"|"
                                + request.getPlanType(); 
        
        UserMemberShipInfo response = idempotencyExecutorService.execute(key,
                                                    Operations.POST_SUBSCRIBE, 
                                                    canonicalString,
                                                    () -> membershipService.subscribe(request),
                                                    new TypeReference<UserMemberShipInfo>() {});

        return ResponseEntity.ok(response);
    }

    @PostMapping("/upgrade")
    @Operation(summary = "Upgrade membership tier", description = "Upgrades the user's membership tier")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully upgraded"),
        @ApiResponse(responseCode = "400", description = "Invalid request or already at highest tier"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<?> upgrade(
        @RequestHeader("Idempotency-Key") String key,
        @RequestBody @Validated PlanRequest request)
    {
        String canonicalString =  request.getPlanId() +"|" 
                                + request.getUserId() +"|" 
                                + request.getPlanTier() + "|"
                                + request.getPlanType(); 
        
        UserMemberShipInfo response = idempotencyExecutorService.execute(key,
                                                    Operations.POST_UPGRADE, 
                                                    canonicalString,
                                                    () -> membershipService.upgrade(request),
                                                    new TypeReference<UserMemberShipInfo>() {});

        return ResponseEntity.ok(response);
    }

    @PostMapping("/downgrade")
    @Operation(summary = "Downgrade membership tier", description = "Downgrades the user's membership tier")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully downgraded"),
        @ApiResponse(responseCode = "400", description = "Invalid request or already at lowest tier"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<?> downgrade(
        @RequestHeader("Idempotency-Key") String key,
        @RequestBody @Validated PlanRequest request)
    {
        String canonicalString =  request.getPlanId() +"|" 
                                + request.getUserId() +"|" 
                                + request.getPlanTier() + "|" 
                                + request.getPlanType(); 
        
        UserMemberShipInfo response = idempotencyExecutorService.execute(key,
                                                    Operations.POST_DOWNGRADE, 
                                                    canonicalString,
                                                    () -> membershipService.downgrade(request),
                                                    new TypeReference<UserMemberShipInfo>() {});

        return ResponseEntity.ok(response);
    }

    @PostMapping("/cancel")
    @Operation(summary = "Cancel membership", description = "Cancels the user's membership")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully cancelled"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<?> cancel(
        @RequestHeader("Idempotency-Key") String key,
        @RequestBody @Validated PlanRequest request)
    {
        String canonicalString =  request.getPlanId() +"|" 
                                + request.getUserId() +"|" 
                                + request.getPlanTier() + "|"
                                + request.getPlanType(); 
        
        UserMemberShipInfo response = idempotencyExecutorService.execute(key,
                                                    Operations.POST_CANCEL, 
                                                    canonicalString,
                                                    () -> membershipService.cancel(request),
                                                    new TypeReference<UserMemberShipInfo>() {});

        return ResponseEntity.ok(response);
    }

    @GetMapping("/info")
    @Operation(summary = "Get membership info", description = "Retrieves membership information for a user")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Membership info retrieved"),
        @ApiResponse(responseCode = "404", description = "User or membership not found")
    })
    public ResponseEntity<?> info(
            @RequestHeader("Idempotency-Key") String key,
            @RequestParam UUID userId) {
        String canonicalString =  userId +"|" ;
        
        UserMemberShipInfo response = idempotencyExecutorService.execute(key,
                                                    Operations.GET_INFO, 
                                                    canonicalString,
                                                    () -> membershipService.getMembership(userId),
                                                    new TypeReference<UserMemberShipInfo>() {});

        return ResponseEntity.ok(response);
    }

    @GetMapping("/check")
    @Operation(summary = "Check membership status by email or userId", description = "High-speed entitlement verification for JobHunter microservice integration")
    public ResponseEntity<?> check(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) UUID userId) {
        return ResponseEntity.ok(membershipService.checkMembershipStatus(email, userId));
    }

    @PostMapping("/subscribe-by-email")
    @Operation(summary = "Subscribe by email", description = "Subscribes a candidate by email without requiring pre-registered UUID")
    public ResponseEntity<?> subscribeByEmail(
            @RequestBody java.util.Map<String, String> payload) {
        String email = payload.get("email");
        String firstName = payload.get("firstName");
        String lastName = payload.get("lastName");
        String planTierStr = payload.getOrDefault("planTier", "PREMIUM");
        String planTypeStr = payload.getOrDefault("planType", "MONTHLY");

        com.membership.dao.PlanTier planTier = com.membership.dao.PlanTier.valueOf(planTierStr.toUpperCase());
        com.membership.dao.PlanType planType = com.membership.dao.PlanType.valueOf(planTypeStr.toUpperCase());

        com.membership.dao.UserMemberShipInfo info = membershipService.subscribeByEmail(email, firstName, lastName, planTier, planType);
        return ResponseEntity.ok(info);
    }
}

