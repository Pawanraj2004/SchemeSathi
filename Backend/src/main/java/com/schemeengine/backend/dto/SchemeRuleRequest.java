package com.schemeengine.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Data;

@Data
public class SchemeRuleRequest {

    @NotBlank
    @Size(max = 40)
    private String fieldName;

    @NotBlank
    @Size(max = 30)
    private String operator;

    @NotBlank
    @Size(max = 500)
    private String value;
}