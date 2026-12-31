package com.coxinha.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Informações nutricionais obrigatórias para rotulagem de pacotes congelados
 * comercializados no canal B2B (supermercados, padarias e revenda).
 */
@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NutritionalInfo {

    private String portionDescription;
    private Integer energyKcal;

    @Column(precision = 6, scale = 2)
    private BigDecimal carbsGrams;

    @Column(precision = 6, scale = 2)
    private BigDecimal proteinsGrams;

    @Column(precision = 6, scale = 2)
    private BigDecimal totalFatGrams;

    private Integer sodiumMg;
    private String storageInstructions;
}
