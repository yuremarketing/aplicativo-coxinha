package com.coxinha.app.dto;

import com.coxinha.app.model.NutritionalInfo;
import com.coxinha.app.model.Product;

import java.math.BigDecimal;

public record NutritionLabelResponse(
        Long productId,
        String productName,
        Integer unitQuantity,
        Integer unitWeightGrams,
        String allergens,
        String portionDescription,
        Integer energyKcal,
        BigDecimal carbsGrams,
        BigDecimal proteinsGrams,
        BigDecimal totalFatGrams,
        Integer sodiumMg,
        String storageInstructions
) {
    public static NutritionLabelResponse from(Product product) {
        NutritionalInfo info = product.getNutritionalInfo();
        return new NutritionLabelResponse(
                product.getId(),
                product.getName(),
                product.getUnitQuantity(),
                product.getUnitWeightGrams(),
                product.getAllergens(),
                info.getPortionDescription(),
                info.getEnergyKcal(),
                info.getCarbsGrams(),
                info.getProteinsGrams(),
                info.getTotalFatGrams(),
                info.getSodiumMg(),
                info.getStorageInstructions()
        );
    }
}
