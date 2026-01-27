package com.membership.service;

import java.util.Optional;
import java.util.UUID;

import javax.management.RuntimeErrorException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.membership.Repository.UserRepository;
import com.membership.dao.User;
import com.membership.dto.CreateUserRequest;
import com.membership.dto.getUserRequest;

@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;

    public User createUser(CreateUserRequest request){
        User user = mapToEntity(request);
        userRepository.save(user);
        return user;
    }

    public User getUsersByEmail(getUserRequest request){
        String email = request.getEmail();
        User user = userRepository.findByEmail(email);
        return user;
    }

    public User getUsersById(getUserRequest request){
        UUID id = request.getUserId();
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User Doesn't Exists"));
        return user;
    }

    User mapToEntity(CreateUserRequest dto) {
        User user = new User();
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(dto.getEmail());
        user.setContact(dto.getContact());
        return user;
    }
}
