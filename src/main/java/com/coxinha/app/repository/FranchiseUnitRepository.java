package com.coxinha.app.repository;

import com.coxinha.app.model.FranchiseUnit;
import com.coxinha.app.model.UnitType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FranchiseUnitRepository extends JpaRepository<FranchiseUnit, Long> {

    @Query("""
            SELECT u FROM FranchiseUnit u
            WHERE (:onlyActive = false OR u.active = true)
              AND (:unitType IS NULL OR u.unitType = :unitType)
            ORDER BY u.id ASC
            """)
    List<FranchiseUnit> searchUnits(
            @Param("onlyActive") boolean onlyActive,
            @Param("unitType") UnitType unitType
    );
}
