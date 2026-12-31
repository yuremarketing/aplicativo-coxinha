package com.coxinha.app.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "franchise_units")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FranchiseUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Código da unidade é obrigatório")
    @Column(nullable = false, unique = true)
    private String code;

    @NotBlank(message = "Nome da unidade é obrigatório")
    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private UnitType unitType = UnitType.LOJA_PROPRIA;

    @NotBlank(message = "Cidade é obrigatória")
    @Column(nullable = false)
    private String city;

    @NotBlank(message = "UF é obrigatória")
    @Size(min = 2, max = 2, message = "UF deve conter exatamente 2 caracteres")
    @Column(nullable = false, length = 2)
    private String state;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    void normalizeDefaults() {
        if (unitType == null) {
            unitType = UnitType.LOJA_PROPRIA;
        }
        if (active == null) {
            active = true;
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
