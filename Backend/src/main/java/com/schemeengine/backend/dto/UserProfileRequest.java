package com.schemeengine.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

import lombok.Data;

@Data
public class UserProfileRequest {

    @NotNull
    @Min(1)
    @Max(120)
    private Integer age;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal income;

    @NotBlank
    @Size(max = 50)
    private String caste;

    @NotBlank
    @Size(max = 100)
    private String occupation;

    @NotBlank
    @Size(max = 100)
    private String state;
}