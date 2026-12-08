package com.coxinha.app.pattern.chain;

import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.User;
import com.coxinha.app.repository.UserRepository;

public class UserExistsValidator extends OrderValidator {

    private final UserRepository userRepository;

    public UserExistsValidator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doValidate(OrderValidationContext context) {
        Long userId = context.getRequest().userId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com id: " + userId));
        context.setUser(user);
    }
}
