package com.schemeengine.backend.service;

import com.schemeengine.backend.dto.UserProfileRequest;
import com.schemeengine.backend.dto.UserProfileResponse;

import com.schemeengine.backend.entity.User;
import com.schemeengine.backend.entity.UserProfile;

import com.schemeengine.backend.exception.ResourceNotFoundException;
import com.schemeengine.backend.repository.UserProfileRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserProfileRepository profileRepository;

    @Transactional
    public UserProfileResponse saveProfile(
            User user,
            UserProfileRequest request
    ) {

        UserProfile profile = profileRepository.findByUser(user)
                .orElseGet(UserProfile::new);

        profile.setAge(request.getAge());
        profile.setIncome(request.getIncome());

        profile.setCaste(request.getCaste().trim());
        profile.setOccupation(request.getOccupation().trim());
        profile.setState(request.getState().trim());

        profile.setUser(user);

        return map(profileRepository.save(profile), user);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(User user) {

        UserProfile profile = profileRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Profile not found"
                        )
                );

        return map(profile, user);
    }

    private UserProfileResponse map(
            UserProfile profile,
            User user
    ) {

        return UserProfileResponse.builder()
                .age(profile.getAge())
                .income(profile.getIncome())
                .caste(profile.getCaste())
                .occupation(profile.getOccupation())
                .state(profile.getState())
                .name(user.getName())
                .email(user.getEmail())
                .build();
    }
}