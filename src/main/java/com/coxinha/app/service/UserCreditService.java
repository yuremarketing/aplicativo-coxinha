package com.coxinha.app.service;

import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.User;
import com.coxinha.app.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Serviço transacional para gestão da Caderneta de Pendura (limite de crédito e quitação de saldo).
 */
@Service
public class UserCreditService {

    private final UserRepository userRepository;

    public UserCreditService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User updateCreditLimit(Long userId, BigDecimal creditLimit) {
        User user = findUserOrThrow(userId);
        user.setCreditLimit(creditLimit.setScale(2, RoundingMode.HALF_UP));
        return userRepository.save(user);
    }

    @Transactional
    public User settlePendura(Long userId, BigDecimal amount) {
        User user = findUserOrThrow(userId);
        BigDecimal currentBalance = user.getPendingBalance() != null
                ? user.getPendingBalance().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal payment = amount.setScale(2, RoundingMode.HALF_UP);

        if (currentBalance.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("O cliente não possui saldo pendente na Caderneta de Pendura (Saldo atual: R$ 0.00).");
        }

        if (payment.compareTo(currentBalance) > 0) {
            throw new BusinessException(String.format(
                    "Valor de quitação (R$ %s) excede o saldo devedor atual (R$ %s).",
                    payment, currentBalance
            ));
        }

        user.setPendingBalance(currentBalance.subtract(payment).setScale(2, RoundingMode.HALF_UP));
        return userRepository.save(user);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com id: " + userId));
    }
}
