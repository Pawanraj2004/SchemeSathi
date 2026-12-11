package com.schemeengine.backend.controller;

import com.schemeengine.backend.dto.SchemeResponse;
import com.schemeengine.backend.dto.SchemeRuleRequest;
import com.schemeengine.backend.dto.SchemeRuleResponse;
import com.schemeengine.backend.entity.Scheme;
import com.schemeengine.backend.entity.User;
import com.schemeengine.backend.service.SchemeService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schemes")
@RequiredArgsConstructor
public class SchemeController {

    private final SchemeService schemeService;

    @PostMapping
    public Scheme addScheme(
            @Valid @RequestBody Scheme scheme
    ) {

        return schemeService.addScheme(scheme);
    }

    @PostMapping("/{schemeId}/rules")
    public SchemeRuleResponse addRule(
            @PathVariable Long schemeId,
            @Valid @RequestBody SchemeRuleRequest request
    ) {

        return schemeService.addRule(schemeId, request);
    }

    @GetMapping("/{schemeId}/rules")
    public List<SchemeRuleResponse> getRules(
            @PathVariable Long schemeId
    ) {

        return schemeService.getRulesForScheme(schemeId);
    }

    @DeleteMapping("/{schemeId}/rules/{ruleId}")
    public ResponseEntity<Void> deleteRule(
            @PathVariable Long schemeId,
            @PathVariable Long ruleId
    ) {

        schemeService.deleteRule(schemeId, ruleId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{schemeId}")
    public ResponseEntity<Void> deleteScheme(
            @PathVariable Long schemeId
    ) {

        schemeService.deleteScheme(schemeId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public List<Scheme> getAllSchemes() {
        return schemeService.getAllSchemes();
    }

    @GetMapping("/eligible")
    public List<SchemeResponse> getEligibleSchemes(
            @AuthenticationPrincipal User user
    ) {

        return schemeService.getEligibleSchemesForUser(user);
    }
}