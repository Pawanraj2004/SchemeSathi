package com.schemeengine.backend.controller;

import com.schemeengine.backend.dto.UserResponse;
import com.schemeengine.backend.entity.User;
import com.schemeengine.backend.exception.ResourceNotFoundException;
import com.schemeengine.backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public UserResponse getCurrentUser(
            @AuthenticationPrincipal User principal
    ) {

        User user = userRepository.findById(principal.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );

        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }
}