package com.schemeengine.backend;

import com.schemeengine.backend.rules.EligibilityService;

import com.schemeengine.backend.entity.SchemeRule;
import com.schemeengine.backend.entity.UserProfile;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EligibilityServiceTest {

    private final EligibilityService service =
            new EligibilityService();

    @Test
    void evaluatesNumericRangeAndTextMembership() {

        UserProfile profile = new UserProfile();

        profile.setAge(24);
        profile.setIncome(new BigDecimal("50000"));
        profile.setCaste("OBC");
        profile.setState("Madhya Pradesh");
        profile.setOccupation("Student");

        assertTrue(
                service.isEligible(
                        profile,
                        List.of(
                                rule("age", "BETWEEN", "18,30"),
                                rule("income", "<=", "250000"),
                                rule("caste", "IN", "SC,OBC,ST"),
                                rule("occupation", "=", "Student")
                        )
                )
        );
    }

    @Test
    void rejectsNonMatchingRule() {

        UserProfile profile = new UserProfile();

        profile.setAge(24);

        assertFalse(
                service.isEligible(
                        profile,
                        List.of(
                                rule("age", ">", "30")
                        )
                )
        );
    }

    @Test
    void rejectsUnknownFieldsRatherThanSilentlyMatching() {

        UserProfile profile = new UserProfile();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.isEligible(
                        profile,
                        List.of(
                                rule("height", ">", "170")
                        )
                )
        );
    }

    private SchemeRule rule(
            String field,
            String operator,
            String value
    ) {

        SchemeRule rule = new SchemeRule();

        rule.setFieldName(field);
        rule.setOperator(operator);
        rule.setValue(value);

        return rule;
    }
}