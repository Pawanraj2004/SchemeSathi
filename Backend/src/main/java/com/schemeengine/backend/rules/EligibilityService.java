package com.schemeengine.backend.rules;

import com.schemeengine.backend.entity.SchemeRule;
import com.schemeengine.backend.entity.UserProfile;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

@Service
public class EligibilityService {

    private static final Set<String> NUMERIC =
            Set.of("income", "age");

    public boolean isEligible(
            UserProfile profile,
            java.util.List<SchemeRule> rules
    ) {

        return rules == null ||
                rules.stream().allMatch(rule ->
                        evaluate(
                                value(profile, rule.getFieldName()),
                                rule.getFieldName(),
                                rule.getOperator(),
                                rule.getValue()
                        )
                );
    }

    private Object value(UserProfile profile, String field) {

        if (field == null) {
            throw new IllegalArgumentException(
                    "Rule field cannot be blank"
            );
        }

        return switch (field.trim().toLowerCase(Locale.ROOT)) {

            case "income" -> profile.getIncome();
            case "age" -> profile.getAge();
            case "caste" -> profile.getCaste();
            case "state" -> profile.getState();
            case "occupation" -> profile.getOccupation();

            default -> throw new IllegalArgumentException(
                    "Unsupported eligibility field: " + field
            );
        };
    }

    private boolean evaluate(
            Object actual,
            String field,
            String operator,
            String expected
    ) {

        if (actual == null || operator == null || expected == null) {
            return false;
        }

        String op = operator.trim().toUpperCase(Locale.ROOT);

        if (NUMERIC.contains(
                field.trim().toLowerCase(Locale.ROOT)
        )) {

            double a = ((Number) actual).doubleValue();

            try {

                return switch (op) {

                    case "<" ->
                            a < Double.parseDouble(expected.trim());

                    case "<=" ->
                            a <= Double.parseDouble(expected.trim());

                    case ">" ->
                            a > Double.parseDouble(expected.trim());

                    case ">=" ->
                            a >= Double.parseDouble(expected.trim());

                    case "=", "==" ->
                            Double.compare(
                                    a,
                                    Double.parseDouble(expected.trim())
                            ) == 0;

                    case "!=" ->
                            Double.compare(
                                    a,
                                    Double.parseDouble(expected.trim())
                            ) != 0;

                    case "BETWEEN" -> {

                        String[] parts = expected.split(",", -1);

                        if (parts.length != 2) {
                            throw new IllegalArgumentException(
                                    "BETWEEN requires min,max"
                            );
                        }

                        double min = Double.parseDouble(parts[0].trim());
                        double max = Double.parseDouble(parts[1].trim());

                        if (min > max) {
                            throw new IllegalArgumentException(
                                    "BETWEEN minimum cannot exceed maximum"
                            );
                        }

                        yield a >= min && a <= max;
                    }

                    default -> throw new IllegalArgumentException(
                            "Unsupported numeric operator: " + operator
                    );
                };

            } catch (NumberFormatException ex) {

                throw new IllegalArgumentException(
                        "Invalid numeric rule value: " + expected,
                        ex
                );
            }
        }

        String actualText = actual.toString().trim();

        return switch (op) {

            case "=", "==" ->
                    actualText.equalsIgnoreCase(expected.trim());

            case "!=" ->
                    !actualText.equalsIgnoreCase(expected.trim());

            case "IN" ->
                    Arrays.stream(expected.split(","))
                            .map(String::trim)
                            .anyMatch(v ->
                                    v.equalsIgnoreCase(actualText)
                            );

            default -> throw new IllegalArgumentException(
                    "Unsupported text operator: " + operator
            );
        };
    }
}