package com.coxinha.app.controller;

import com.coxinha.app.dto.SettlePenduraRequest;
import com.coxinha.app.dto.UpdateCreditLimitRequest;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.User;
import com.coxinha.app.model.UserRole;
import com.coxinha.app.repository.UserRepository;
import com.coxinha.app.service.UserCreditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private final PasswordEncoder passwordEncoder;

    public UserController(
            UserRepository userRepository,
            UserCreditService userCreditService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userCreditService = userCreditService;
        this.passwordEncoder = passwordEncoder;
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
    public User create(@Valid @RequestBody User user, Authentication authentication) {
        UserRole targetRole = user.getRole() != null
                ? user.getRole()
                : UserRole.fromStringOrDefault(user.getUserType(), UserRole.CUSTOMER);

        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (targetRole != UserRole.CUSTOMER && !isAdmin) {
            throw new AccessDeniedException(
                    "Apenas administradores podem cadastrar usuários com perfil " + targetRole + "."
            );
        }
        if (user.getCreditLimit() != null
                && user.getCreditLimit().compareTo(BigDecimal.ZERO) > 0
                && !isAdmin) {
            throw new AccessDeniedException(
                    "Apenas administradores podem definir limite inicial de crédito na Caderneta de Pendura."
            );
        }

        user.setId(null);
        user.setRole(targetRole);
        user.setUserType(targetRole.name());
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            user.setPassword(null);
        }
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
