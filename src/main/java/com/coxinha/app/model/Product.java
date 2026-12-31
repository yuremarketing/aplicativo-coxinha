package com.coxinha.app.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Nome do produto é obrigatório")
    @Column(nullable = false)
    private String name;

    private String description;

    @NotNull(message = "Preço é obrigatório")
    @Positive(message = "Preço deve ser maior que zero")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private String category;
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ProductModality modality = ProductModality.FRITO_NA_HORA;

    @Positive(message = "Quantidade por embalagem deve ser maior que zero")
    @Column(nullable = false)
    @Builder.Default
    private Integer unitQuantity = 1;

    @Positive(message = "Gramatura unitária deve ser maior que zero")
    private Integer unitWeightGrams;

    private String allergens;

    @Embedded
    private NutritionalInfo nutritionalInfo;

    @Builder.Default
    private Boolean active = true;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    void normalizeDefaults() {
        if (modality == null) {
            modality = ProductModality.FRITO_NA_HORA;
        }
        if (unitQuantity == null) {
            unitQuantity = 1;
        }
        if (active == null) {
            active = true;
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
