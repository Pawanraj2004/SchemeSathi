package com.schemeengine.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {

    private int age;
    private BigDecimal income;
    private String caste;
    private String occupation;
    private String state;

    private String name;
    private String email;
}