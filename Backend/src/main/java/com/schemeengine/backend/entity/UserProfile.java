package com.schemeengine.backend.entity;

import jakarta.persistence.*;

import lombok.Getter;
import java.math.BigDecimal;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(
    name = "user_profiles",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_profile_user",
        columnNames = "user_id"
    )
)
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int age;

    @Column(nullable = false, precision = 14, scale = 2)
private BigDecimal income;

    @Column(nullable = false, length = 50)
    private String caste;

    @Column(nullable = false, length = 100)
    private String occupation;

    @Column(nullable = false, length = 100)
    private String state;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "user_id",
        nullable = false,
        unique = true
    )
    private User user;
}