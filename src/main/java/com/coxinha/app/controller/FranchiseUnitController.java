package com.coxinha.app.controller;

import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.FranchiseUnit;
import com.coxinha.app.model.UnitType;
import com.coxinha.app.repository.FranchiseUnitRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/units")
@Tag(name = "Unidades & Franquias", description = "Gestão multi-unidade (cozinha central, lojas próprias, dark kitchens e franquias)")
public class FranchiseUnitController {

    private final FranchiseUnitRepository unitRepository;

    public FranchiseUnitController(FranchiseUnitRepository unitRepository) {
        this.unitRepository = unitRepository;
    }

    @GetMapping
    @Operation(summary = "Listar unidades e franquias com filtros opcionais")
    public List<FranchiseUnit> findAll(
            @RequestParam(required = false, defaultValue = "false") boolean onlyActive,
            @RequestParam(required = false) UnitType unitType
    ) {
        return unitRepository.searchUnits(onlyActive, unitType);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar unidade por ID")
    public FranchiseUnit findById(@PathVariable Long id) {
        return unitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade não encontrada com id: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar nova unidade ou franquia")
    public FranchiseUnit create(@Valid @RequestBody FranchiseUnit unit) {
        unit.setId(null);
        unit.setCode(unit.getCode().trim().toUpperCase());
        unit.setState(unit.getState().trim().toUpperCase());
        if (unit.getUnitType() == null) {
            unit.setUnitType(UnitType.LOJA_PROPRIA);
        }
        if (unit.getActive() == null) {
            unit.setActive(true);
        }
        return unitRepository.save(unit);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Ativar ou desativar uma unidade/franquia")
    public FranchiseUnit updateActive(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        FranchiseUnit unit = unitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade não encontrada com id: " + id));
        Boolean active = body.get("active");
        if (active != null) {
            unit.setActive(active);
        }
        return unitRepository.save(unit);
    }
}
