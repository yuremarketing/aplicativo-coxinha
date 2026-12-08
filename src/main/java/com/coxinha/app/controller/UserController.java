package com.coxinha.app.controller;

import com.coxinha.app.dto.SettlePenduraRequest;
import com.coxinha.app.dto.UpdateCreditLimitRequest;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.User;
import com.coxinha.app.repository.UserRepository;
import com.coxinha.app.service.UserCreditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Usuários", description = "Clientes cadastrados no delivery e gestão da Caderneta de Pendura")
public class UserController {

    private final UserRepository userRepository;
    private final UserCreditService userCreditService;

    public UserController(UserRepository userRepository, UserCreditService userCreditService) {
        this.userRepository = userRepository;
        this.userCreditService = userCreditService;
    }

    @GetMapping
    @Operation(summary = "Listar todos os usuários")
    public List<User> findAll() {
        return userRepository.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar usuário por ID")
    public User findById(@PathVariable Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com id: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar novo usuário")
    public User create(@Valid @RequestBody User user) {
        user.setId(null);
        user.setCreditLimit(user.getCreditLimit() != null
                ? user.getCreditLimit().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        user.setPendingBalance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        return userRepository.save(user);
    }

    @PatchMapping("/{id}/credit-limit")
    @Operation(summary = "Atualizar limite de crédito da Caderneta de Pendura")
    public User updateCreditLimit(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCreditLimitRequest request
    ) {
        return userCreditService.updateCreditLimit(id, request.creditLimit());
    }

    @PostMapping("/{id}/pendura/settle")
    @Operation(summary = "Registrar pagamento/quitação parcial ou total na Caderneta de Pendura")
    public User settlePendura(
            @PathVariable Long id,
            @Valid @RequestBody SettlePenduraRequest request
    ) {
        return userCreditService.settlePendura(id, request.amount());
    }
}
