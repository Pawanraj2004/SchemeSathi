package com.schemeengine.backend;

import com.schemeengine.backend.entity.SchemeRule;
import com.schemeengine.backend.entity.UserProfile;
import com.schemeengine.backend.rules.EligibilityService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end tests for the Government Scheme Engine backend.
 *
 * These tests call the real Spring controllers, security filters, services,
 * repositories and configured MySQL database through MockMvc.
 *
 * Test data is created with unique email addresses and scheme names so that
 * repeated test runs do not depend on fixed IDs or collide with old records.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SchemeEngineIntegrationTest {

    private static final String USER_PASSWORD = "Test@12345";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EligibilityService eligibilityService;

    private String adminToken;
    private String adminEmail;
    private final List<String> createdEmails = Collections.synchronizedList(new ArrayList<>());
    private final List<String> createdSchemeNames = Collections.synchronizedList(new ArrayList<>());

    @BeforeAll
    void createAdminAccount() throws Exception {
        adminEmail = uniqueEmail("admin");
        register(adminEmail, "Test Admin", USER_PASSWORD);

        // Public registration intentionally creates USER accounts only.
        // Promote this disposable test account directly in the test database.
        jdbcTemplate.update(
                "UPDATE users SET role = 'ADMIN' WHERE email = ?",
                adminEmail
        );

        adminToken = login(adminEmail, USER_PASSWORD);
        assertNotNull(adminToken);
        assertFalse(adminToken.isBlank());
    }

    @AfterAll
    void cleanupTestRecords() {
        for (String schemeName : createdSchemeNames) {
            jdbcTemplate.update(
                    "DELETE sr FROM scheme_rules sr JOIN schemes s ON sr.scheme_id = s.id WHERE s.name = ?",
                    schemeName
            );
            jdbcTemplate.update("DELETE FROM schemes WHERE name = ?", schemeName);
        }

        for (String email : createdEmails) {
            jdbcTemplate.update(
                    "DELETE up FROM user_profiles up JOIN users u ON up.user_id = u.id WHERE u.email = ?",
                    email
            );
            jdbcTemplate.update("DELETE FROM users WHERE email = ?", email);
        }
    }

    // ---------------------------------------------------------------------
    // AUTHENTICATION AND JWT SECURITY
    // ---------------------------------------------------------------------

    @Test
    void registrationShouldReturnJwtToken() throws Exception {
        String email = uniqueEmail("register");

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, "New User", USER_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        String token = result.getResponse().getContentAsString();
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void duplicateRegistrationShouldReturnConflict() throws Exception {
        String email = uniqueEmail("duplicate");
        register(email, "Duplicate User", USER_PASSWORD);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, "Duplicate User", USER_PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    void registrationWithInvalidEmailShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("not-an-email", "Invalid User", USER_PASSWORD)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationWithShortPasswordShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(uniqueEmail("shortpass"), "Short Password", "123")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginWithCorrectCredentialsShouldReturnToken() throws Exception {
        String email = uniqueEmail("login");
        register(email, "Login User", USER_PASSWORD);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, USER_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        assertFalse(result.getResponse().getContentAsString().isBlank());
    }

    @Test
    void loginWithWrongPasswordShouldReturnUnauthorized() throws Exception {
        String email = uniqueEmail("wrongpass");
        register(email, "Wrong Password User", USER_PASSWORD);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, "Wrong@Password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithUnknownEmailShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(uniqueEmail("unknown"), USER_PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointWithoutTokenShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/user/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointWithInvalidTokenShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/user/me")
                        .header("Authorization", "Bearer this-is-not-a-valid-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicRegistrationMustAlwaysCreateUserRole() throws Exception {
        String email = uniqueEmail("normalrole");
        String token = register(email, "Normal User", USER_PASSWORD);

        mockMvc.perform(get("/api/user/me")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void currentUserEndpointShouldReturnAuthenticatedUserDetails() throws Exception {
        String email = uniqueEmail("currentuser");
        String token = register(email, "Current User", USER_PASSWORD);

        mockMvc.perform(get("/api/user/me")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Current User"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.id").isNumber());
    }

    // ---------------------------------------------------------------------
    // USER PROFILE
    // ---------------------------------------------------------------------

    @Test
    void profileShouldInitiallyReturnNotFound() throws Exception {
        String token = createUserToken("profilemissing");

        mockMvc.perform(get("/api/profile/me")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void profileCanBeCreatedAndRetrieved() throws Exception {
        String token = createUserToken("profilecreate");

        mockMvc.perform(post("/api/profile")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProfileJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.age").value(25))
                .andExpect(jsonPath("$.income").value(350000))
                .andExpect(jsonPath("$.caste").value("OBC"))
                .andExpect(jsonPath("$.occupation").value("Student"))
                .andExpect(jsonPath("$.state").value("Madhya Pradesh"));

        mockMvc.perform(get("/api/profile/me")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.age").value(25))
                .andExpect(jsonPath("$.email").exists());
    }

    @Test
    void savingProfileAgainShouldUpdateExistingProfile() throws Exception {
        String token = createUserToken("profileupdate");

        mockMvc.perform(post("/api/profile")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validProfileJson()));

        String updatedProfile = """
                {
                  "age": 26,
                  "income": 400000,
                  "caste": "SC",
                  "occupation": "Employee",
                  "state": "Madhya Pradesh"
                }
                """;

        mockMvc.perform(post("/api/profile")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedProfile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.age").value(26))
                .andExpect(jsonPath("$.income").value(400000))
                .andExpect(jsonPath("$.caste").value("SC"));
    }

    @Test
    void profileWithInvalidAgeShouldReturnBadRequest() throws Exception {
        String token = createUserToken("profileinvalidage");
        String invalidProfile = """
                {
                  "age": 0,
                  "income": 350000,
                  "caste": "OBC",
                  "occupation": "Student",
                  "state": "Madhya Pradesh"
                }
                """;

        mockMvc.perform(post("/api/profile")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidProfile))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileWithNegativeIncomeShouldReturnBadRequest() throws Exception {
        String token = createUserToken("profilenegativeincome");
        String invalidProfile = """
                {
                  "age": 25,
                  "income": -1,
                  "caste": "OBC",
                  "occupation": "Student",
                  "state": "Madhya Pradesh"
                }
                """;

        mockMvc.perform(post("/api/profile")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidProfile))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------------
    // SCHEME AND ADMIN AUTHORIZATION
    // ---------------------------------------------------------------------

    @Test
    void normalUserMustNotCreateScheme() throws Exception {
        String userToken = createUserToken("schemeforbidden");

        mockMvc.perform(post("/api/schemes")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSchemeJson(uniqueSchemeName("Forbidden"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateAndListSchemes() throws Exception {
        String schemeName = uniqueSchemeName("AdminCreated");

        mockMvc.perform(post("/api/schemes")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSchemeJson(schemeName)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value(schemeName));

        mockMvc.perform(get("/api/schemes")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void schemeWithMinimumIncomeGreaterThanMaximumShouldReturnBadRequest() throws Exception {
        String invalidScheme = """
                {
                  "name": "Invalid Income Range",
                  "description": "Negative test",
                  "minIncome": 500000,
                  "maxIncome": 100000,
                  "minAge": 18,
                  "maxAge": 60
                }
                """;

        mockMvc.perform(post("/api/schemes")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidScheme))
                .andExpect(status().isBadRequest());
    }

    @Test
    void schemeWithMinimumAgeGreaterThanMaximumShouldReturnBadRequest() throws Exception {
        String invalidScheme = """
                {
                  "name": "Invalid Age Range",
                  "minAge": 60,
                  "maxAge": 18
                }
                """;

        mockMvc.perform(post("/api/schemes")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidScheme))
                .andExpect(status().isBadRequest());
    }

    @Test
    void schemeWithBlankNameShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/schemes")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"   ","description":"Invalid scheme"}
                                """))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------------
    // SCHEME RULES
    // ---------------------------------------------------------------------

    @Test
    void adminCanAddRuleToExistingScheme() throws Exception {
        long schemeId = createSchemeAndGetId("RuleAdded");

        mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("income", "<=", "500000")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.schemeId").value(schemeId))
                .andExpect(jsonPath("$.fieldName").value("income"))
                .andExpect(jsonPath("$.operator").value("<="));
    }

    @Test
    void normalUserMustNotAddSchemeRule() throws Exception {
        long schemeId = createSchemeAndGetId("RuleForbidden");
        String userToken = createUserToken("ruleforbidden");

        mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("age", ">=", "18")))
                .andExpect(status().isForbidden());
    }

    @Test
    void addingRuleToUnknownSchemeShouldReturnNotFound() throws Exception {
        mockMvc.perform(post("/api/schemes/{id}/rules", 999999999L)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("age", ">=", "18")))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedRuleFieldShouldReturnBadRequest() throws Exception {
        long schemeId = createSchemeAndGetId("UnsupportedField");

        mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("height", ">", "170")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedNumericOperatorShouldReturnBadRequest() throws Exception {
        long schemeId = createSchemeAndGetId("UnsupportedNumericOperator");

        mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("income", "CONTAINS", "100000")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedTextOperatorShouldReturnBadRequest() throws Exception {
        long schemeId = createSchemeAndGetId("UnsupportedTextOperator");

        mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("caste", ">", "OBC")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidNumericRuleValueShouldReturnBadRequest() throws Exception {
        long schemeId = createSchemeAndGetId("InvalidNumericValue");

        mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("income", ">=", "abc")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/schemes")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Broken\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void adminCanListAndDeleteSchemeAndRule() throws Exception {
        long schemeId = createSchemeAndGetId("DeleteFlow");

        MvcResult ruleResult = mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson("age", ">=", "18")))
                .andExpect(status().isOk())
                .andReturn();

        String ruleBody = ruleResult.getResponse().getContentAsString();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"id\"\\s*:\\s*(\\d+)")
                .matcher(ruleBody);
        assertTrue(matcher.find());
        long ruleId = Long.parseLong(matcher.group(1));

        mockMvc.perform(get("/api/schemes/{id}/rules", schemeId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ruleId));

        String userToken = createUserToken("deleteforbidden");
        mockMvc.perform(delete("/api/schemes/{id}/rules/{ruleId}", schemeId, ruleId)
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/schemes/{id}", schemeId)
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/schemes/{id}/rules/{ruleId}", schemeId, ruleId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/schemes/{id}", schemeId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void healthTestEndpointShouldBePublic() throws Exception {
        mockMvc.perform(get("/api/test"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------------
    // ELIGIBILITY ENDPOINT AND SCORE
    // ---------------------------------------------------------------------

    @Test
    void eligibleEndpointWithoutProfileShouldReturnNotFound() throws Exception {
        String token = createUserToken("eligiblewithoutprofile");

        mockMvc.perform(get("/api/schemes/eligible")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void eligibleEndpointShouldReturnMatchingSchemeAndScore() throws Exception {
        String token = createUserToken("eligiblepositive");
        saveStandardProfile(token);

        String schemeName = uniqueSchemeName("EligiblePositive");
        createScheme(schemeName, """
                {
                  "minIncome": 100000,
                  "maxIncome": 400000,
                  "caste": "OBC",
                  "state": "Madhya Pradesh",
                  "minAge": 18,
                  "maxAge": 30,
                  "occupation": "Student"
                }
                """);

        MvcResult result = mockMvc.perform(get("/api/schemes/eligible")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        assertTrue(response.contains(schemeName), "The matching scheme should be returned");
        assertTrue(response.contains("\"score\""), "Eligibility response should include a score");
    }

    @Test
    void eligibleEndpointShouldExcludeSchemeOutsideIncomeRange() throws Exception {
        String token = createUserToken("eligiblenegative");
        saveStandardProfile(token);

        String schemeName = uniqueSchemeName("IncomeMismatch");
        createScheme(schemeName, """
                {
                  "minIncome": 500000,
                  "maxIncome": 900000,
                  "state": "Madhya Pradesh"
                }
                """);

        MvcResult result = mockMvc.perform(get("/api/schemes/eligible")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();

        assertFalse(result.getResponse().getContentAsString().contains(schemeName));
    }

    @Test
    void additionalSchemeRuleShouldFilterOutOtherwiseMatchingScheme() throws Exception {
        String token = createUserToken("eligibilityrulefilter");
        saveStandardProfile(token);

        long schemeId = createSchemeAndGetId("RuleFilters");
        mockMvc.perform(post("/api/schemes/{id}/rules", schemeId)
                .header("Authorization", bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(ruleJson("income", ">", "500000")))
                .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/schemes/eligible")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();

        assertFalse(result.getResponse().getContentAsString().contains("RuleFilters"),
                "A scheme that fails one of its additional rules must be excluded");
    }

    // ---------------------------------------------------------------------
    // ELIGIBILITY RULE ENGINE: OPERATORS AND BOUNDARIES
    // ---------------------------------------------------------------------

    @ParameterizedTest(name = "Numeric operator {0} with value {1} should evaluate to {2}")
    @CsvSource({
            "'<', 26, true",
            "'<=', 25, true",
            "'>', 24, true",
            "'>=', 25, true",
            "'=', 25, true",
            "'==', 25, true",
            "'!=', 24, true",
            "BETWEEN, '18,25', true",
            "BETWEEN, '26,40', false"
    })
    void numericAgeOperatorsShouldWork(String operator, String expected, boolean result) {
        UserProfile profile = testProfile();
        assertEquals(result, eligibilityService.isEligible(profile,
                List.of(rule("age", operator, expected))));
    }

    @ParameterizedTest(name = "Text operator {0} with value {1} should evaluate to {2}")
    @CsvSource({
            "'=', OBC, true",
            "'==', obc, true",
            "'!=', SC, true",
            "IN, 'SC,OBC,ST', true",
            "IN, 'GENERAL,SC', false"
    })
    void textOperatorsShouldWork(String operator, String expected, boolean result) {
        UserProfile profile = testProfile();
        assertEquals(result, eligibilityService.isEligible(profile,
                List.of(rule("caste", operator, expected))));
    }

    @Test
    void allRulesMustPassAndOneFailedRuleMustMakeUserIneligible() {
        UserProfile profile = testProfile();

        assertTrue(eligibilityService.isEligible(profile, List.of(
                rule("age", ">=", "18"),
                rule("income", "<=", "500000"),
                rule("state", "=", "Madhya Pradesh")
        )));

        assertFalse(eligibilityService.isEligible(profile, List.of(
                rule("age", ">=", "18"),
                rule("income", "<=", "100000"),
                rule("state", "=", "Madhya Pradesh")
        )));
    }

    @Test
    void betweenWithInvalidRangeShouldThrowException() {
        UserProfile profile = testProfile();

        assertThrows(IllegalArgumentException.class,
                () -> eligibilityService.isEligible(profile,
                        List.of(rule("age", "BETWEEN", "30,18"))));
    }

    @Test
    void numericRuleWithNonNumericValueShouldThrowException() {
        UserProfile profile = testProfile();

        assertThrows(IllegalArgumentException.class,
                () -> eligibilityService.isEligible(profile,
                        List.of(rule("income", ">=", "not-a-number"))));
    }

    @Test
    void emptyRuleListShouldBeEligible() {
        assertTrue(eligibilityService.isEligible(testProfile(), List.of()));
    }

    // ---------------------------------------------------------------------
    // TEST HELPERS
    // ---------------------------------------------------------------------

    private String createUserToken(String prefix) throws Exception {
        return register(uniqueEmail(prefix), "Test " + prefix, USER_PASSWORD);
    }

    private String register(String email, String name, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, name, password)))
                .andExpect(status().isOk())
                .andReturn();

        return result.getResponse().getContentAsString().trim();
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        return result.getResponse().getContentAsString().trim();
    }

    private void saveStandardProfile(String token) throws Exception {
        mockMvc.perform(post("/api/profile")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProfileJson()))
                .andExpect(status().isOk());
    }

    private long createSchemeAndGetId(String label) throws Exception {
        String name = uniqueSchemeName(label);
        MvcResult result = createScheme(name, """
                {
                  "minIncome": 100000,
                  "maxIncome": 400000,
                  "caste": "OBC",
                  "state": "Madhya Pradesh",
                  "minAge": 18,
                  "maxAge": 30,
                  "occupation": "Student"
                }
                """);

        String body = result.getResponse().getContentAsString();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"id\"\\s*:\\s*(\\d+)")
                .matcher(body);
        assertTrue(matcher.find(), "Created scheme response should contain an id: " + body);
        return Long.parseLong(matcher.group(1));
    }

    
private MvcResult createScheme(String name, String criteriaJson) throws Exception {

    String criteria = criteriaJson.strip();

    if (!criteria.startsWith("{") || !criteria.endsWith("}")) {
        throw new IllegalArgumentException(
                "Invalid scheme criteria JSON: " + criteriaJson
        );
    }

    String criteriaFields = criteria
            .substring(1, criteria.length() - 1)
            .strip();

    String json = """
            {
              "name": "%s",
              "description": "Created automatically by integration test",
              %s
            }
            """.formatted(name, criteriaFields);

    return mockMvc.perform(post("/api/schemes")
                    .header("Authorization", bearer(adminToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json))
            .andExpect(status().isOk())
            .andReturn();
}


    private UserProfile testProfile() {
        UserProfile profile = new UserProfile();
        profile.setAge(25);
        profile.setIncome(BigDecimal.valueOf(350000));
        profile.setCaste("OBC");
        profile.setOccupation("Student");
        profile.setState("Madhya Pradesh");
        return profile;
    }

    private SchemeRule rule(String field, String operator, String value) {
        SchemeRule rule = new SchemeRule();
        rule.setFieldName(field);
        rule.setOperator(operator);
        rule.setValue(value);
        return rule;
    }

    private String registerJson(String email, String name, String password) {
        return """
                {"name":"%s","email":"%s","password":"%s"}
                """.formatted(name, email, password);
    }

    private String loginJson(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private String validProfileJson() {
        return """
                {
                  "age": 25,
                  "income": 350000,
                  "caste": "OBC",
                  "occupation": "Student",
                  "state": "Madhya Pradesh"
                }
                """;
    }

    private String validSchemeJson(String name) {
        return """
                {
                  "name": "%s",
                  "description": "Automated test scheme",
                  "minIncome": 100000,
                  "maxIncome": 400000,
                  "caste": "OBC",
                  "state": "Madhya Pradesh",
                  "minAge": 18,
                  "maxAge": 30,
                  "occupation": "Student"
                }
                """.formatted(name);
    }

    private String ruleJson(String field, String operator, String value) {
        return """
                {"fieldName":"%s","operator":"%s","value":"%s"}
                """.formatted(field, operator, value);
    }

    private String uniqueEmail(String prefix) {
        String email = prefix + "." + UUID.randomUUID().toString().replace("-", "")
                + "@example.com";
        createdEmails.add(email);
        return email;
    }

    private String uniqueSchemeName(String prefix) {
        String name = prefix + " " + UUID.randomUUID().toString().substring(0, 8);
        createdSchemeNames.add(name);
        return name;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
