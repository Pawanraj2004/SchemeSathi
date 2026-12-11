package com.schemeengine.backend.dto;

import com.schemeengine.backend.entity.Role;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class UserResponse {

    Long id;
    String name;
    String email;
    Role role;
}