package com.coxinha.app.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "payment_method_configs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMethodConfig {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PaymentMethod method;

    @Column(nullable = false, length = 80)
    private String displayName;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal discountPercent = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Column(nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal feePercent = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Column(length = 500)
    @Builder.Default
    private String acceptedBrands = "";

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    public List<String> getAcceptedBrandsList() {
        if (acceptedBrands == null || acceptedBrands.isBlank()) {
            return List.of();
        }
        return Arrays.stream(acceptedBrands.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    @PrePersist
    @PreUpdate
    void normalizeDefaults() {
        if (displayName == null || displayName.isBlank()) {
            displayName = method != null ? method.name() : "Pagamento";
        } else {
            displayName = displayName.trim();
        }
        discountPercent = discountPercent != null
                ? discountPercent.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        feePercent = feePercent != null
                ? feePercent.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (acceptedBrands == null) {
            acceptedBrands = "";
        }
        updatedAt = LocalDateTime.now();
    }
}
