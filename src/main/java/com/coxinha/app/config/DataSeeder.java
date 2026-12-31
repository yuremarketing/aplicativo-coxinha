package com.coxinha.app.config;

import com.coxinha.app.model.*;
import com.coxinha.app.repository.FranchiseUnitRepository;
import com.coxinha.app.repository.FrozenBatchRepository;
import com.coxinha.app.repository.ProductRepository;
import com.coxinha.app.repository.UserRepository;
import com.coxinha.app.service.PaymentConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Value("${app.security.seed.admin-password:admin123}")
    private String adminPassword;

    @Value("${app.security.seed.pdv-password:pdv123}")
    private String pdvPassword;

    @Value("${app.security.seed.cozinha-password:cozinha123}")
    private String cozinhaPassword;

    @Value("${app.security.seed.customer-password:123456}")
    private String customerPassword;

    @Bean
    CommandLineRunner seedDatabase(
            UserRepository userRepository,
            ProductRepository productRepository,
            FranchiseUnitRepository unitRepository,
            FrozenBatchRepository batchRepository,
            PaymentConfigService paymentConfigService,
            PasswordEncoder passwordEncoder,
            Environment environment
    ) {
        return args -> {
            paymentConfigService.ensureDefaultsSeeded();
            // 1. Preserva IDs 1 e 2 (Cliente Teste e Maria Silva) para retrocompatibilidade dos testes e dados existentes
            if (userRepository.count() == 0) {
                userRepository.saveAll(List.of(
                        User.builder()
                                .name("Cliente Teste")
                                .email("cliente@coxinha.com")
                                .password(passwordEncoder.encode(customerPassword))
                                .role(UserRole.CUSTOMER)
                                .userType("CUSTOMER")
                                .phone("(11) 99999-0001")
                                .creditLimit(new BigDecimal("150.00"))
                                .build(),
                        User.builder()
                                .name("Maria Silva")
                                .email("maria@coxinha.com")
                                .password(passwordEncoder.encode(customerPassword))
                                .role(UserRole.CUSTOMER)
                                .userType("CUSTOMER")
                                .phone("(11) 99999-0002")
                                .creditLimit(new BigDecimal("0.00"))
                                .build()
                ));
            }

            // 2. Seed idempotente das contas operacionais (funciona em H2 novo e MySQL já populado)
            seedOperationalUserIfMissing(
                    userRepository, passwordEncoder,
                    "Administrador Coxinha", "admin@coxinha.com", adminPassword, UserRole.ADMIN, "(61) 99999-9000"
            );
            seedOperationalUserIfMissing(
                    userRepository, passwordEncoder,
                    "Operador PDV", "pdv@coxinha.com", pdvPassword, UserRole.PDV, "(61) 99999-9001"
            );
            seedOperationalUserIfMissing(
                    userRepository, passwordEncoder,
                    "Equipe Cozinha", "cozinha@coxinha.com", cozinhaPassword, UserRole.COZINHA, "(61) 99999-9002"
            );

            // 3. Migração defensiva de registros legados (ex.: MySQL pré-Sprint 3 com senha em texto plano ou role nulo)
            migrateLegacyUsers(userRepository, passwordEncoder);

            // 4. Alerta de segurança caso perfil MySQL utilize senhas padrão de desenvolvimento
            boolean mysqlActive = Arrays.asList(environment.getActiveProfiles()).contains("mysql");
            if (mysqlActive && ("admin123".equals(adminPassword)
                    || "pdv123".equals(pdvPassword)
                    || "cozinha123".equals(cozinhaPassword))) {
                log.warn("[SECURITY] Perfil 'mysql' ativo com senhas padrão de desenvolvimento. "
                        + "Configure APP_ADMIN_PASSWORD, APP_PDV_PASSWORD e APP_COZINHA_PASSWORD no .env.");
            }

            if (productRepository.count() == 0) {
                productRepository.saveAll(List.of(
                        // IDs 1..5 preservados (preços e flags active) para retrocompatibilidade com a suíte existente
                        Product.builder()
                                .name("Coxinha Tradicional de Frango")
                                .description("Massa crocante recheada com frango desfiado temperado")
                                .price(new BigDecimal("8.50"))
                                .category("Tradicionais")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(100)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Coxinha de Frango com Catupiry")
                                .description("Frango desfiado cremoso com Catupiry original")
                                .price(new BigDecimal("10.00"))
                                .category("Especiais")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(100)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Coxinha de Carne Seca com Requeijão")
                                .description("Carne seca desfiada com requeijão cremoso")
                                .price(new BigDecimal("12.00"))
                                .category("Gourmet")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(100)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Combo Festa (12 Mini Coxinhas)")
                                .description("Porção com 12 mini coxinhas sortidas fritas na hora")
                                .price(new BigDecimal("35.00"))
                                .category("Combos")
                                .modality(ProductModality.COMBO_FESTA)
                                .unitQuantity(12)
                                .unitWeightGrams(25)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Coxinha Doce de Nutella (Indisponível)")
                                .description("Edição limitada fora de estoque")
                                .price(new BigDecimal("11.00"))
                                .category("Doces")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(80)
                                .allergens("Glúten, Leite e Derivados, Avelã, Soja")
                                .active(false)
                                .build(),

                        // Clássicos Brasileiros (Frito na Hora)
                        Product.builder()
                                .name("Bolinha de Queijo (Porção 6 un.)")
                                .description("Massa leve e recheio derretido de muçarela e orégano")
                                .price(new BigDecimal("14.00"))
                                .category("Clássicos")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(6)
                                .unitWeightGrams(25)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Quibe Tradicional Recheado")
                                .description("Trigo para quibe, carne bovina temperada e hortelã fresca")
                                .price(new BigDecimal("9.50"))
                                .category("Clássicos")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(100)
                                .allergens("Glúten")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Risoles de Presunto e Queijo")
                                .description("Massa artesanal dourada com presunto magro e queijo cremoso")
                                .price(new BigDecimal("9.00"))
                                .category("Clássicos")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(100)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),

                        // Linha Diferencial: Sabores do Oriente (Frito na Hora)
                        Product.builder()
                                .name("Korokke Japonês (Batata e Carne)")
                                .description("Croquete japonês empanado na farinha panko com batata cremosa e carne moída")
                                .price(new BigDecimal("11.50"))
                                .category("Sabores do Oriente")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(80)
                                .allergens("Glúten, Ovos, Soja")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Samosa / Sambousek Temperada")
                                .description("Massa fina crocante recheada com especiarias suaves e legumes")
                                .price(new BigDecimal("10.50"))
                                .category("Sabores do Oriente")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(1)
                                .unitWeightGrams(70)
                                .allergens("Glúten")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Falafel Crocante (Porção 6 un.)")
                                .description("Bolinhos de grão-de-bico com ervas frescas e especiarias do Oriente Médio")
                                .price(new BigDecimal("16.00"))
                                .category("Sabores do Oriente")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(6)
                                .unitWeightGrams(30)
                                .allergens("Gergelim")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Rolinho Primavera Crocante (Porção 4 un.)")
                                .description("Massa fina crocante recheada com legumes salteados ao shoyu")
                                .price(new BigDecimal("18.00"))
                                .category("Sabores do Oriente")
                                .modality(ProductModality.FRITO_NA_HORA)
                                .unitQuantity(4)
                                .unitWeightGrams(45)
                                .allergens("Glúten, Soja")
                                .active(true)
                                .build(),

                        // Combos de Festa (12, 50 e 100 un.)
                        Product.builder()
                                .name("Box Sabores do Oriente (12 un.)")
                                .description("Seleção degustação com 12 salgados orientais (Korokke, Samosa, Falafel e Rolinho)")
                                .price(new BigDecimal("48.00"))
                                .category("Combos")
                                .modality(ProductModality.COMBO_FESTA)
                                .unitQuantity(12)
                                .unitWeightGrams(35)
                                .allergens("Glúten, Soja, Ovos, Gergelim")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Meio Cento Misto para Festas (50 un.)")
                                .description("50 mini salgados fritos na hora: coxinha, bolinha de queijo, quibe e risoles")
                                .price(new BigDecimal("58.00"))
                                .category("Combos")
                                .modality(ProductModality.COMBO_FESTA)
                                .unitQuantity(50)
                                .unitWeightGrams(25)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Cento Misto para Festas (100 un.)")
                                .description("100 mini salgados artesanais sortidos ideais para festas e eventos")
                                .price(new BigDecimal("105.00"))
                                .category("Combos")
                                .modality(ProductModality.COMBO_FESTA)
                                .unitQuantity(100)
                                .unitWeightGrams(25)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build(),

                        // Pacotes Congelados para Casa (25 e 50 un.) — com Rotulagem Nutricional B2B
                        Product.builder()
                                .name("Pacote Congelado Coxinha de Frango (25 un.)")
                                .description("25 mini coxinhas de frango ultracongeladas prontas para airfryer ou fritura")
                                .price(new BigDecimal("29.90"))
                                .category("Congelados")
                                .modality(ProductModality.CONGELADO)
                                .unitQuantity(25)
                                .unitWeightGrams(25)
                                .allergens("Glúten, Leite e Derivados")
                                .nutritionalInfo(NutritionalInfo.builder()
                                        .portionDescription("50g (2 unidades)")
                                        .energyKcal(142)
                                        .carbsGrams(new BigDecimal("16.50"))
                                        .proteinsGrams(new BigDecimal("6.80"))
                                        .totalFatGrams(new BigDecimal("5.40"))
                                        .sodiumMg(265)
                                        .storageInstructions("Manter congelado a -18°C. Não recongelar após descongelado.")
                                        .build())
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Pacote Congelado Misto Clássicos (50 un.)")
                                .description("50 mini salgados congelados sortidos para preparo doméstico ou revenda")
                                .price(new BigDecimal("52.00"))
                                .category("Congelados")
                                .modality(ProductModality.CONGELADO)
                                .unitQuantity(50)
                                .unitWeightGrams(25)
                                .allergens("Glúten, Leite e Derivados")
                                .nutritionalInfo(NutritionalInfo.builder()
                                        .portionDescription("50g (2 unidades)")
                                        .energyKcal(148)
                                        .carbsGrams(new BigDecimal("15.90"))
                                        .proteinsGrams(new BigDecimal("6.40"))
                                        .totalFatGrams(new BigDecimal("6.20"))
                                        .sodiumMg(290)
                                        .storageInstructions("Manter congelado a -18°C. Validade 90 dias fechado.")
                                        .build())
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Pacote Congelado Sabores do Oriente (25 un.)")
                                .description("25 unidades congeladas da linha Sabores do Oriente prontas para fritar ou assar")
                                .price(new BigDecimal("38.90"))
                                .category("Congelados")
                                .modality(ProductModality.CONGELADO)
                                .unitQuantity(25)
                                .unitWeightGrams(30)
                                .allergens("Glúten, Soja, Gergelim")
                                .nutritionalInfo(NutritionalInfo.builder()
                                        .portionDescription("60g (2 unidades)")
                                        .energyKcal(156)
                                        .carbsGrams(new BigDecimal("18.20"))
                                        .proteinsGrams(new BigDecimal("6.10"))
                                        .totalFatGrams(new BigDecimal("6.50"))
                                        .sodiumMg(240)
                                        .storageInstructions("Manter congelado a -18°C. Fritar a 180°C por 4 minutos.")
                                        .build())
                                .active(true)
                                .build(),

                        // Complementos
                        Product.builder()
                                .name("Molho Especial de Alho e Ervas")
                                .description("Pote individual de molho cremoso artesanal da casa")
                                .price(new BigDecimal("4.50"))
                                .category("Complementos")
                                .modality(ProductModality.COMPLEMENTO)
                                .unitQuantity(1)
                                .unitWeightGrams(50)
                                .allergens("Ovos, Leite e Derivados")
                                .active(true)
                                .build(),
                        Product.builder()
                                .name("Mini Churros de Doce de Leite (Porção 6 un.)")
                                .description("6 mini churros crocantes recheados com doce de leite e açúcar com canela")
                                .price(new BigDecimal("15.00"))
                                .category("Complementos")
                                .modality(ProductModality.COMPLEMENTO)
                                .unitQuantity(6)
                                .unitWeightGrams(25)
                                .allergens("Glúten, Leite e Derivados")
                                .active(true)
                                .build()
                ));
            }

            if (unitRepository.count() == 0) {
                FranchiseUnit central = unitRepository.save(FranchiseUnit.builder()
                        .code("MATRIZ-BSB")
                        .name("Cozinha Central Brasília")
                        .unitType(UnitType.PRODUCAO_CENTRAL)
                        .city("Brasília")
                        .state("DF")
                        .active(true)
                        .build());

                unitRepository.save(FranchiseUnit.builder()
                        .code("LOJA-AGUAS-CLARAS")
                        .name("Loja Delivery Águas Claras")
                        .unitType(UnitType.LOJA_PROPRIA)
                        .city("Águas Claras")
                        .state("DF")
                        .active(true)
                        .build());

                if (batchRepository.count() == 0) {
                    List<Product> frozenProducts = productRepository.searchCatalog(true, ProductModality.CONGELADO, null);
                    if (!frozenProducts.isEmpty()) {
                        batchRepository.save(FrozenBatch.builder()
                                .batchCode("LOTE-2026-001")
                                .product(frozenProducts.get(0))
                                .originUnit(central)
                                .productionDate(LocalDate.now().minusDays(2))
                                .expirationDate(LocalDate.now().plusDays(88))
                                .initialQuantity(120)
                                .availableQuantity(120)
                                .storageTempCelsius(new BigDecimal("-18.0"))
                                .status(BatchStatus.DISPONIVEL)
                                .build());
                    }
                    if (frozenProducts.size() > 1) {
                        batchRepository.save(FrozenBatch.builder()
                                .batchCode("LOTE-2026-002")
                                .product(frozenProducts.get(1))
                                .originUnit(central)
                                .productionDate(LocalDate.now().minusDays(5))
                                .expirationDate(LocalDate.now().plusDays(15))
                                .initialQuantity(80)
                                .availableQuantity(80)
                                .storageTempCelsius(new BigDecimal("-18.0"))
                                .status(BatchStatus.DISPONIVEL)
                                .build());
                    }
                }
            }
        };
    }

    private void seedOperationalUserIfMissing(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String name,
            String email,
            String rawPassword,
            UserRole role,
            String phone
    ) {
        if (userRepository.findByEmailIgnoreCase(email).isEmpty()) {
            userRepository.save(User.builder()
                    .name(name)
                    .email(email)
                    .password(passwordEncoder.encode(rawPassword))
                    .role(role)
                    .userType(role.name())
                    .phone(phone)
                    .creditLimit(BigDecimal.ZERO)
                    .build());
        }
    }

    private void migrateLegacyUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        List<User> users = userRepository.findAll();
        int migratedCount = 0;
        for (User user : users) {
            boolean changed = false;
            if (user.getRole() == null) {
                UserRole derivedRole = UserRole.fromStringOrDefault(user.getUserType(), UserRole.CUSTOMER);
                user.setRole(derivedRole);
                user.setUserType(derivedRole.name());
                changed = true;
            }
            String pw = user.getPassword();
            if (pw != null && !pw.isBlank() && !isBcryptHash(pw)) {
                user.setPassword(passwordEncoder.encode(pw));
                changed = true;
            }
            if (changed) {
                userRepository.save(user);
                migratedCount++;
            }
        }
        if (migratedCount > 0) {
            log.info("[SECURITY] Migração defensiva concluída para {} usuário(s) legado(s) (BCrypt/UserRole).", migratedCount);
        }
    }

    private boolean isBcryptHash(String value) {
        return value.length() == 60
                && (value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$"));
    }
}
