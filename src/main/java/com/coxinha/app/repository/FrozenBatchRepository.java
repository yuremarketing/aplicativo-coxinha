package com.coxinha.app.repository;

import com.coxinha.app.model.BatchStatus;
import com.coxinha.app.model.FrozenBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface FrozenBatchRepository extends JpaRepository<FrozenBatch, Long> {

    List<FrozenBatch> findAllByOrderByExpirationDateAsc();

    List<FrozenBatch> findByStatusOrderByExpirationDateAsc(BatchStatus status);

    @Query("""
            SELECT b FROM FrozenBatch b
            WHERE b.status = com.coxinha.app.model.BatchStatus.DISPONIVEL
              AND b.availableQuantity > 0
              AND b.expirationDate >= :today
              AND b.expirationDate <= :limitDate
            ORDER BY b.expirationDate ASC
            """)
    List<FrozenBatch> findExpiringUntil(
            @Param("today") LocalDate today,
            @Param("limitDate") LocalDate limitDate
    );
}
