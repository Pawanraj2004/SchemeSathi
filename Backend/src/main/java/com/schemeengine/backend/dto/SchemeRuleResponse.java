package com.schemeengine.backend.dto;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class SchemeRuleResponse {

    Long id;
    Long schemeId;
    String fieldName;
    String operator;
    String value;
}