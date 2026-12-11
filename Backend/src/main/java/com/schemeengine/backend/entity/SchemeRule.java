package com.schemeengine.backend.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "scheme_rules")
public class SchemeRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String fieldName;

    @Column(nullable = false, length = 30)
    private String operator;

    @Column(nullable = false, length = 500)
    private String value;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "scheme_id",
        nullable = false
    )
    private Scheme scheme;
}