package com.coxinha.app.repository;

import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.PaymentMethodConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentMethodConfigRepository extends JpaRepository<PaymentMethodConfig, PaymentMethod> {

    long countByEnabledTrue();
}
