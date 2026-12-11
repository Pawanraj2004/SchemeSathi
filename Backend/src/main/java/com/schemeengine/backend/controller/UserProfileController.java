package com.schemeengine.backend.controller;

import com.schemeengine.backend.dto.UserProfileRequest;
import com.schemeengine.backend.dto.UserProfileResponse;
import com.schemeengine.backend.service.UserProfileService;
import com.schemeengine.backend.entity.User;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService profileService;

    @PostMapping
    public UserProfileResponse saveProfile(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UserProfileRequest request
    ) {

        return profileService.saveProfile(user, request);
    }

    @GetMapping("/me")
    public UserProfileResponse getProfile(
            @AuthenticationPrincipal User user
    ) {

        return profileService.getProfile(user);
    }
}