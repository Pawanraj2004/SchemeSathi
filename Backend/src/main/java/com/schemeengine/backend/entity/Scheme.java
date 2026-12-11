package com.schemeengine.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "schemes")
public class Scheme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 200)
    @Column(nullable = false, length = 200)
    private String name;

    @Size(max = 2000)
    @Column(length = 2000)
    private String description;

    @PositiveOrZero
    @Column(precision = 14, scale = 2)
    private BigDecimal minIncome;

    @PositiveOrZero
    @Column(precision = 14, scale = 2)
    private BigDecimal maxIncome;

    @Size(max = 50)
    @Column(length = 50)
    private String caste;

    @Size(max = 100)
    @Column(length = 100)
    private String state;

    @Min(0)
    private Integer minAge;

    @Min(0)
    private Integer maxAge;

    @Size(max = 100)
    @Column(length = 100)
    private String occupation;
}