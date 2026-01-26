package com.membership.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.membership.dao.Operations;
import com.membership.dao.User;
import com.membership.dto.CreateUserRequest;
import com.membership.dto.getUserRequest;
import com.membership.service.IdempotencyExecutorService;
import com.membership.service.UserService;

import jakarta.validation.Valid;
import tools.jackson.core.type.TypeReference;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;


@RestController
@RequestMapping("api/v1")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private IdempotencyExecutorService idempotencyExecutorService;

    @PostMapping("/create-users")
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
