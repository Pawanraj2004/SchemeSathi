package com.schemeengine.backend.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class SchemeResponse {

    private Long id;
    private String name;
    private String description;

    private BigDecimal minIncome;
    private BigDecimal maxIncome;

    private String caste;
    private String state;

    private Integer minAge;
    private Integer maxAge;

    private String occupation;

    private Integer score;
}