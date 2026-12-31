package com.coxinha.app.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUnitStatusRequest(
        @NotNull(message = "active é obrigatório (true ou false)")
        Boolean active
) {
}
