package com.coxinha.app.repository;

import com.coxinha.app.model.Product;
import com.coxinha.app.model.ProductModality;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByActiveTrue();

    @Query("""
            SELECT p FROM Product p
            WHERE (:onlyActive = false OR p.active = true)
              AND (:modality IS NULL OR p.modality = :modality)
              AND (:category IS NULL OR LOWER(p.category) = :category)
            ORDER BY p.id ASC
            """)
    List<Product> searchCatalog(
            @Param("onlyActive") boolean onlyActive,
            @Param("modality") ProductModality modality,
            @Param("category") String category
    );
}
