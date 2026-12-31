package com.coxinha.app.controller;

import com.coxinha.app.dto.DashboardSummaryResponse;
import com.coxinha.app.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard Gerencial & PDV", description = "KPIs financeiros, Curva ABC (PROPAN), fechamento de caixa diário e alertas B2B")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Obter resumo executivo do Dashboard Gerencial, Curva ABC e fechamento de caixa do dia")
    public DashboardSummaryResponse getSummary(@RequestParam(defaultValue = "30") int expiringDays) {
        return dashboardService.getSummary(expiringDays);
    }
}
