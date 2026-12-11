package com.schemeengine.backend.repository;

import com.schemeengine.backend.entity.SchemeRule;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SchemeRuleRepository
        extends JpaRepository<SchemeRule, Long> {

    List<SchemeRule> findBySchemeId(Long schemeId);

    Optional<SchemeRule> findByIdAndSchemeId(Long id, Long schemeId);

    void deleteBySchemeId(Long schemeId);
}