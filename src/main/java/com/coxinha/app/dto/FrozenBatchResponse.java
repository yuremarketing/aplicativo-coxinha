package com.coxinha.app.dto;

import com.coxinha.app.model.BatchStatus;
import com.coxinha.app.model.FrozenBatch;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record FrozenBatchResponse(
        Long id,
        String batchCode,
        Long productId,
        String productName,
        Long originUnitId,
        String originUnitCode,
        String originUnitName,
        LocalDate productionDate,
        LocalDate expirationDate,
        Integer initialQuantity,
        Integer availableQuantity,
        BigDecimal storageTempCelsius,
        BatchStatus status,
        LocalDateTime createdAt
) {
    public static FrozenBatchResponse from(FrozenBatch batch) {
        return new FrozenBatchResponse(
                batch.getId(),
                batch.getBatchCode(),
                batch.getProduct().getId(),
                batch.getProduct().getName(),
                batch.getOriginUnit().getId(),
                batch.getOriginUnit().getCode(),
                batch.getOriginUnit().getName(),
                batch.getProductionDate(),
                batch.getExpirationDate(),
                batch.getInitialQuantity(),
                batch.getAvailableQuantity(),
                batch.getStorageTempCelsius(),
                batch.getStatus(),
                batch.getCreatedAt()
        );
    }
}
