package com.coxinha.app.controller;

import com.coxinha.app.dto.NutritionLabelResponse;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.Product;
import com.coxinha.app.model.ProductModality;
import com.coxinha.app.repository.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Produtos", description = "Catálogo híbrido de salgados (fritos na hora, congelados, combos de festa e complementos)")
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping
    @Operation(summary = "Listar produtos com filtros opcionais por status, modalidade e categoria")
    public List<Product> findAll(
            @RequestParam(required = false, defaultValue = "false") boolean onlyActive,
            @RequestParam(required = false) ProductModality modality,
            @RequestParam(required = false) String category
    ) {
        String normalizedCategory = (category == null || category.isBlank())
                ? null
                : category.trim().toLowerCase(Locale.ROOT);
        return productRepository.searchCatalog(onlyActive, modality, normalizedCategory);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar produto por ID")
    public Product findById(@PathVariable Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + id));
    }

    @GetMapping("/{id}/nutrition-label")
    @Operation(summary = "Consultar rotulagem nutricional B2B (ANVISA) de um produto")
    public NutritionLabelResponse getNutritionLabel(@PathVariable Long id) {
        Product product = findById(id);
        if (product.getNutritionalInfo() == null) {
            throw new BusinessException("O produto '" + product.getName() + "' não possui tabela nutricional cadastrada.");
        }
        return NutritionLabelResponse.from(product);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar novo produto no catálogo")
    public Product create(@Valid @RequestBody Product product) {
        product.setId(null);
        if (product.getModality() == null) {
            product.setModality(ProductModality.FRITO_NA_HORA);
        }
        if (product.getUnitQuantity() == null) {
            product.setUnitQuantity(1);
        }
        if (product.getActive() == null) {
            product.setActive(true);
        }
        return productRepository.save(product);
    }
}
