package com.coxinha.app.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Lote de produção congelada para controle de validade, cadeia do frio e despacho B2B/franquias.
 */
@Entity
@Table(name = "frozen_batches")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FrozenBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String batchCode;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "origin_unit_id", nullable = false)
    private FranchiseUnit originUnit;

    @Column(nullable = false)
    private LocalDate productionDate;

    @Column(nullable = false)
    private LocalDate expirationDate;

    @Column(nullable = false)
    private Integer initialQuantity;

    @Column(nullable = false)
    private Integer availableQuantity;

    @Column(nullable = false, precision = 5, scale = 1)
    @Builder.Default
    private BigDecimal storageTempCelsius = new BigDecimal("-18.0");

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BatchStatus status = BatchStatus.DISPONIVEL;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    void normalizeDefaults() {
        if (storageTempCelsius == null) {
            storageTempCelsius = new BigDecimal("-18.0");
        }
        if (status == null) {
            status = BatchStatus.DISPONIVEL;
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
