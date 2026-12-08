package com.coxinha.app.config;

import com.coxinha.app.model.Product;
import com.coxinha.app.model.User;
import com.coxinha.app.repository.ProductRepository;
import com.coxinha.app.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedDatabase(UserRepository userRepository, ProductRepository productRepository) {
        return args -> {
            if (userRepository.count() == 0) {
                userRepository.saveAll(List.of(
                        User.builder()
                                .name("Cliente Teste")
                                .email("cliente@coxinha.com")
                                .password("123456")
                                .userType("CUSTOMER")
                                .phone("(11) 99999-0001")
                                .creditLimit(new BigDecimal("150.00"))
                                .build(),
                        User.builder()
                                .name("Maria Silva")
                                .email("maria@coxinha.com")
                                .password("123456")
                                .userType("CUSTOMER")
                                .phone("(11) 99999-0002")
                                .creditLimit(new BigDecimal("0.00"))
                                .build()
                ));
            }

            if (productRepository.count() == 0) {
                productRepository.saveAll(List.of(
                        Product.builder()
                                .name("Coxinha Tradicional de Frango")
                                .description("Massa crocante recheada com frango desfiado temperado")
                                .price(new BigDecimal("8.50"))
                                .category("Tradicionais")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Coxinha de Frango com Catupiry")
                                .description("Frango desfiado cremoso com Catupiry original")
                                .price(new BigDecimal("10.00"))
                                .category("Especiais")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Coxinha de Carne Seca com Requeijão")
                                .description("Carne seca desfiada com requeijão cremoso")
                                .price(new BigDecimal("12.00"))
                                .category("Gourmet")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Combo Festa (10 Mini Coxinhas)")
                                .description("Porção com 10 mini coxinhas sortidas")
                                .price(new BigDecimal("35.00"))
                                .category("Combos")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Coxinha Doce de Nutella (Indisponível)")
                                .description("Edição limitada fora de estoque")
                                .price(new BigDecimal("11.00"))
                                .category("Doces")
                                .active(false)
                                .build()
                ));
            }
        };
    }
}
