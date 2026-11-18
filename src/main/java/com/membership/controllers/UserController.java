package com.membership.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.membership.dao.Operations;
import com.membership.dao.User;
import com.membership.dto.CreateUserRequest;
import com.membership.dto.getUserRequest;
import com.membership.service.IdempotencyExecutorService;
import com.membership.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import tools.jackson.core.type.TypeReference;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;


@RestController
@RequestMapping("api/v1")
@Tag(name = "User Management", description = "APIs for managing users: create, get by email, get by ID")
public class UserController {

    private final UserService userService;

    private final IdempotencyExecutorService idempotencyExecutorService;

    UserController(UserService userService, IdempotencyExecutorService idempotencyExecutorService) {
        this.userService = userService;
        this.idempotencyExecutorService = idempotencyExecutorService;
    }

    @PostMapping("/create-users")
    @Operation(summary = "Create a new user", description = "Creates a new user account")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "User created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "409", description = "User already exists")
    })
    public ResponseEntity<?> createUsers(
        @RequestHeader("Idempotency-Key") String key,
        @Valid @RequestBody CreateUserRequest request) {
        String canonicalString =  request.getContact() +"|" 
                                + request.getCountry() +"|" 
                                + request.getEmail() + "|"
                                + request.getFirstName() + "|"
                                + request.getLastName(); 
                        
        
        User response = idempotencyExecutorService.execute(key,
                                                    Operations.CREATE_USERS, 
                                                    canonicalString,
                                                    () -> userService.createUser(request),
                                                    new TypeReference<User>() {});

        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-users-by-email")
    @Operation(summary = "Get user by email", description = "Retrieves user details by email")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "User found"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<?> GetUsersByEmail(
        @RequestHeader("Idempotency-Key") String key,
        @Valid @RequestBody getUserRequest request) {
        String canonicalString =  request.getContact() +"|" 
                                + request.getEmail() ;
                        
        
        User response = idempotencyExecutorService.execute(key,
                                                    Operations.GET_USERS_BY_EMAIL, 
                                                    canonicalString,
                                                    () -> userService.getUsersByEmail(request),
                                                    new TypeReference<User>() {});

        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-users-by-id")
    @Operation(summary = "Get user by ID", description = "Retrieves user details by user ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "User found"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<?> GetUsersById(
        @RequestHeader("Idempotency-Key") String key,
        @Valid @RequestBody getUserRequest request) {
        String canonicalString =  request.getContact() +"|" 
                                + request.getEmail() + "|"
                                + request.getUserId();
                        
        
        User response = idempotencyExecutorService.execute(key,
                                                    Operations.GET_USERS_BY_EMAIL, 
                                                    canonicalString,
                                                    () -> userService.getUsersById(request),
                                                    new TypeReference<User>() {});

        return ResponseEntity.ok(response);
    }
}
