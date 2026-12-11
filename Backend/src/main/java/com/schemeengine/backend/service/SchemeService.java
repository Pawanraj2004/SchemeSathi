package com.schemeengine.backend.service;

import com.schemeengine.backend.dto.SchemeResponse;
import com.schemeengine.backend.dto.SchemeRuleRequest;
import com.schemeengine.backend.dto.SchemeRuleResponse;
import java.math.BigDecimal;
import com.schemeengine.backend.entity.SchemeRule;
import com.schemeengine.backend.entity.Scheme;
import com.schemeengine.backend.entity.User;
import com.schemeengine.backend.entity.UserProfile;

import com.schemeengine.backend.exception.ResourceNotFoundException;

import com.schemeengine.backend.repository.SchemeRepository;
import com.schemeengine.backend.repository.SchemeRuleRepository;
import com.schemeengine.backend.repository.UserProfileRepository;

import com.schemeengine.backend.rules.EligibilityService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SchemeService {

    private final SchemeRepository schemeRepository;
    private final UserProfileRepository profileRepository;
    private final SchemeRuleRepository schemeRuleRepository;
    private final EligibilityService eligibilityService;

    @Transactional
    public Scheme addScheme(Scheme scheme) {

        if (scheme.getName() == null ||
                scheme.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Scheme name is required"
            );
        }

        if (scheme.getMinIncome() != null &&
                scheme.getMaxIncome() != null &&
                scheme.getMinIncome().compareTo(scheme.getMaxIncome()) > 0) {

            throw new IllegalArgumentException(
                    "Minimum income cannot exceed maximum income"
            );
        }

        if (scheme.getMinAge() != null &&
                scheme.getMaxAge() != null &&
                scheme.getMinAge() > scheme.getMaxAge()) {

            throw new IllegalArgumentException(
                    "Minimum age cannot exceed maximum age"
            );
        }

        scheme.setId(null);
        scheme.setName(scheme.getName().trim());
        scheme.setDescription(trimOrNull(scheme.getDescription()));
        scheme.setCaste(trimOrNull(scheme.getCaste()));
        scheme.setState(trimOrNull(scheme.getState()));
        scheme.setOccupation(trimOrNull(scheme.getOccupation()));

        return schemeRepository.save(scheme);
    }

    @Transactional
    public SchemeRuleResponse addRule(
            Long schemeId,
            SchemeRuleRequest request
    ) {

        Scheme scheme = schemeRepository.findById(schemeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Scheme not found"
                        )
                );

        String field = request.getFieldName()
                .trim()
                .toLowerCase(java.util.Locale.ROOT);

        String operator = request.getOperator()
                .trim()
                .toUpperCase(java.util.Locale.ROOT);

        String value = request.getValue().trim();

        if (!java.util.Set.of(
                "income",
                "age",
                "caste",
                "state",
                "occupation"
        ).contains(field)) {

            throw new IllegalArgumentException(
                    "Unsupported rule field: " + field
            );
        }

        if (java.util.Set.of("income", "age").contains(field)) {
            if (!java.util.Set.of(
                    "<", "<=", ">", ">=",
                    "=", "==", "!=", "BETWEEN"
            ).contains(operator)) {

                throw new IllegalArgumentException(
                        "Unsupported numeric operator: " + operator
                );
            }

            validateNumericRuleValue(operator, value);
        }

        if (java.util.Set.of(
                "caste", "state", "occupation"
        ).contains(field) &&
                !java.util.Set.of(
                        "=", "==", "!=", "IN"
                ).contains(operator)) {

            throw new IllegalArgumentException(
                    "Unsupported text operator: " + operator
            );
        }

        SchemeRule rule = new SchemeRule();

        rule.setScheme(scheme);
        rule.setFieldName(field);
        rule.setOperator(operator);
        rule.setValue(value);

        SchemeRule saved = schemeRuleRepository.save(rule);

        return mapRuleToResponse(saved, schemeId);
    }

    @Transactional(readOnly = true)
    public List<SchemeRuleResponse> getRulesForScheme(Long schemeId) {

        if (!schemeRepository.existsById(schemeId)) {
            throw new ResourceNotFoundException("Scheme not found");
        }

        return schemeRuleRepository.findBySchemeId(schemeId)
                .stream()
                .map(rule -> mapRuleToResponse(rule, schemeId))
                .toList();
    }

    @Transactional
    public void deleteRule(Long schemeId, Long ruleId) {

        SchemeRule rule = schemeRuleRepository.findByIdAndSchemeId(ruleId, schemeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Rule not found")
                );

        schemeRuleRepository.delete(rule);
    }

    @Transactional
    public void deleteScheme(Long schemeId) {

        Scheme scheme = schemeRepository.findById(schemeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Scheme not found")
                );

        schemeRuleRepository.deleteBySchemeId(schemeId);
        schemeRepository.delete(scheme);
    }

    @Transactional(readOnly = true)
    public List<Scheme> getAllSchemes() {
        return schemeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> getEligibleSchemesForUser(
            User user
    ) {

        UserProfile profile = profileRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Profile not found. Please complete your profile first."
                        )
                );

        return schemeRepository.findAll()
                .stream()
                .filter(scheme -> isEligible(profile, scheme))
                .map(scheme -> mapToResponse(scheme, calculateScore(profile, scheme)))
                .sorted(
                        Comparator.comparing(
                                SchemeResponse::getScore,
                                Comparator.reverseOrder()
                        ).thenComparing(
                                SchemeResponse::getName,
                                Comparator.nullsLast(
                                        String.CASE_INSENSITIVE_ORDER
                                )
                        )
                )
                .toList();
    }

    private boolean isEligible(
            UserProfile profile,
            Scheme scheme
    ) {

        boolean matchesLegacyCriteria =
                (scheme.getMinIncome() == null ||
                        (profile.getIncome() != null &&
                                profile.getIncome().compareTo(scheme.getMinIncome()) >= 0))
                        && (scheme.getMaxIncome() == null ||
                        (profile.getIncome() != null &&
                                profile.getIncome().compareTo(scheme.getMaxIncome()) <= 0))
                        && (scheme.getMinAge() == null ||
                        profile.getAge() >= scheme.getMinAge())
                        && (scheme.getMaxAge() == null ||
                        profile.getAge() <= scheme.getMaxAge())
                        && matches(scheme.getCaste(), profile.getCaste())
                        && matches(scheme.getState(), profile.getState())
                        && matches(scheme.getOccupation(), profile.getOccupation());

        if (!matchesLegacyCriteria) {
            return false;
        }

        List<SchemeRule> rules =
                schemeRuleRepository.findBySchemeId(scheme.getId());

        return rules.isEmpty() ||
                eligibilityService.isEligible(profile, rules);
    }

    private boolean matches(
            String required,
            String actual
    ) {

        return required == null ||
                required.isBlank() ||
                required.equalsIgnoreCase("ALL") ||
                (actual != null &&
                        required.equalsIgnoreCase(actual));
    }

    private int calculateScore(
            UserProfile profile,
            Scheme scheme
    ) {

        int score = 0;

        if (specificMatch(
                scheme.getState(),
                profile.getState()
        )) {
            score += 30;
        }

        if (specificMatch(
                scheme.getCaste(),
                profile.getCaste()
        )) {
            score += 25;
        }

        if (specificMatch(
                scheme.getOccupation(),
                profile.getOccupation()
        )) {
            score += 20;
        }

        if (scheme.getMaxIncome() != null &&
                profile.getIncome() != null &&
                scheme.getMaxIncome().compareTo(profile.getIncome()) >= 0 &&
                scheme.getMaxIncome()
                        .subtract(profile.getIncome())
                        .compareTo(new BigDecimal("100000")) < 0) {

            score += 15;
        }

        if (scheme.getMinAge() != null &&
                scheme.getMaxAge() != null &&
                profile.getAge() >= scheme.getMinAge() &&
                profile.getAge() <= scheme.getMaxAge()) {

            score += 10;
        }

        return score;
    }

    private boolean specificMatch(
            String required,
            String actual
    ) {

        return required != null &&
                !required.isBlank() &&
                !required.equalsIgnoreCase("ALL") &&
                actual != null &&
                required.equalsIgnoreCase(actual);
    }

    private void validateNumericRuleValue(String operator, String value) {
        try {
            if ("BETWEEN".equals(operator)) {
                String[] parts = value.split(",", -1);
                if (parts.length != 2) {
                    throw new IllegalArgumentException("BETWEEN requires min,max");
                }
                double min = Double.parseDouble(parts[0].trim());
                double max = Double.parseDouble(parts[1].trim());
                if (min > max) {
                    throw new IllegalArgumentException("BETWEEN minimum cannot exceed maximum");
                }
            } else {
                Double.parseDouble(value);
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid numeric rule value: " + value, ex);
        }
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SchemeRuleResponse mapRuleToResponse(SchemeRule rule, Long schemeId) {
        return SchemeRuleResponse.builder()
                .id(rule.getId())
                .schemeId(schemeId)
                .fieldName(rule.getFieldName())
                .operator(rule.getOperator())
                .value(rule.getValue())
                .build();
    }

    private SchemeResponse mapToResponse(
            Scheme scheme,
            int score
    ) {

        return SchemeResponse.builder()
                .id(scheme.getId())
                .name(scheme.getName())
                .description(scheme.getDescription())
                .minIncome(scheme.getMinIncome())
                .maxIncome(scheme.getMaxIncome())
                .caste(scheme.getCaste())
                .state(scheme.getState())
                .minAge(scheme.getMinAge())
                .maxAge(scheme.getMaxAge())
                .occupation(scheme.getOccupation())
                .score(score)
                .build();
    }
}