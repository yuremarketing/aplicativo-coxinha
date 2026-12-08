package com.coxinha.app.controller;

import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.User;
import com.coxinha.app.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Usuários", description = "Clientes cadastrados no delivery")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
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
        return userRepository.save(user);
    }
}
