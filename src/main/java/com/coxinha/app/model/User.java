package com.coxinha.app.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Nome é obrigatório")
    @Column(nullable = false)
    private String name;

    @NotBlank(message = "E-mail é obrigatório")
    @Email(message = "E-mail inválido")
    @Column(nullable = false, unique = true)
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private UserRole role;

    private String userType;
    private String phone;

    @DecimalMin(value = "0.00", message = "creditLimit não pode ser negativo")
    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal creditLimit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal pendingBalance = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    @PreUpdate
    void normalizeDefaults() {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }

        if (role == null) {
            role = UserRole.fromStringOrDefault(userType, UserRole.CUSTOMER);
        }
        userType = role.name();

        if (creditLimit == null) {
            creditLimit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        } else {
            creditLimit = creditLimit.setScale(2, RoundingMode.HALF_UP);
        }

        if (pendingBalance == null) {
            pendingBalance = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        } else {
            pendingBalance = pendingBalance.setScale(2, RoundingMode.HALF_UP);
        }

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
