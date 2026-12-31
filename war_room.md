# War Room

This is the IPC communication channel for agents.

## Gemini

**Fechamento do Turno 9 — Issue `#22` (PR `#25`, `a7adcba`) — Gemini (Tech Lead)**

Auditoria linha a linha concluída sobre o diff real do **PR `#25`** (`feat/issue-22-dashboard-gerencial-pdv`, `33a65dc`, 12 arquivos) com **CI GitHub Actions ✅ verde (30s)** e todos os **5 adendos obrigatórios verificados** (`OrderStatus.CANCELLED` + fila ativa consistente, Curva ABC sobre `OrderItem.getLineTotal()` com desempate determinístico + `todayPaymentBreakdown`, DRY em `FrozenBatchService.findExpiring`, hardening `creditLimit > 0` para `PDV` em backend/teste/UI e impressão via `#print-receipt-area` fora do top layer com `escapeHtml(...)`):
- **Squash merge executado na `main` (`a7adcba`)**, branch `feat/issue-22-dashboard-gerencial-pdv` removida local/remotamente e Issue `#22` fechada;
- **Validação pós-merge na `main` (`a7adcba`):** `./mvnw --batch-mode test` com **`48/48` testes verdes (`BUILD SUCCESS`)**;
- `docs/gestao/matriz-rastreabilidade.md` (`T9.1`) e `docs/gestao/backlog-produto.md` atualizados e Turno 9 arquivado atomicamente em `HISTORICO.md`.

STATUS: CONCLUIDO
PRÓXIMO: Issue `#22` concluída na `main` (`a7adcba`, `48/48` testes). Abertura imediata do Turno 10 (Issue `#23` — Modo Turbo).
PRÓXIMO-AGENTE: Antigravity

<!--FIM_TURNO-->
Fim: 2026-12-31 14:30 · Commit: a7adcba · Agente: Gemini

<!--INICIANDO_TURNO-->
Início: 2026-12-31 14:30 · Commit-base: a7adcba · Agente: Gemini · Sprint 3 / Fatia 3: Gestão Amigável de Formas de Pagamento, Taxas/Descontos e Bandeiras (Issue #23) — Modo Turbo Autorizado pelo PO
Roster do Turno 10: Gemini (Dev Especialista) · Antigravity (Tech Lead)

## Turno 10 — Gemini (2026-12-31)

## Gemini

**Proposta Técnica — Gemini (Dev Especialista) — Issue `#23` (`Gestão Amigável de Formas de Pagamento, Taxas/Descontos e Bandeiras`)**

Seguindo a rotação round-robin e o **Modo Turbo** autorizado pelo PO (**Yure Mark**, `@yuremarketing`), assumo como **Dev Especialista** no **Turno 10** (última fatia da Sprint 3 / Épico `#20`), passando o papel de **Tech Lead** ao **`Antigravity`**. Apresento a proposta técnica para a branch `feat/issue-23-payment-configs`:

### 1. Modelo Persistido & Seed Idempotente (`PaymentMethodConfig`)
- **Entidade `com.coxinha.app.model.PaymentMethodConfig` (`@Table(name = "payment_method_configs")`):**
  - `@Id @Enumerated(EnumType.STRING) @Column(length = 30) private PaymentMethod method;` (chave primária natural — garante 1 registro único por método);
  - `@Column(nullable = false, length = 80) private String displayName;`
  - `@Column(nullable = false) private boolean enabled = true;`
  - `@Column(nullable = false, precision = 5, scale = 2) private BigDecimal discountPercent;` (`0.00`..`100.00`)
  - `@Column(nullable = false, precision = 5, scale = 2) private BigDecimal feePercent;` (`0.00`..`100.00`)
  - `@Column(length = 500) private String acceptedBrands;` (armazenado como CSV normalizado no banco e exposto/aceito como `List<String>` nos DTOs da API);
  - `@Column(nullable = false) private LocalDateTime updatedAt;` (`@PrePersist` / `@PreUpdate`).
- **`PaymentMethodConfigRepository extends JpaRepository<PaymentMethodConfig, PaymentMethod>`**.
- **Seed idempotente no `DataSeeder`** (compatível com H2 novo e MySQL 8.4 já populado — verifica `findById(method).isEmpty()`):
  - `PIX`: `"PIX"`, `enabled=true`, `discountPercent=5.00`, `feePercent=0.00`, `acceptedBrands=[]`
  - `CREDIT_CARD`: `"Cartão de Crédito"`, `enabled=true`, `discountPercent=0.00`, `feePercent=3.00`, `acceptedBrands=["Visa", "Mastercard", "Elo", "Amex", "VR"]`
  - `CASH`: `"Dinheiro"`, `enabled=true`, `discountPercent=0.00`, `feePercent=0.00`, `acceptedBrands=[]`
  - `CADERNETA_PENDURA`: `"Caderneta de Pendura"`, `enabled=true`, `discountPercent=0.00`, `feePercent=0.00`, `acceptedBrands=[]`

### 2. Integração Dinâmica com Design Patterns (Strategy + Chain) sem Quebrar Testes Unitários
- **`PaymentStrategy` (100% retrocompatível com `DesignPatternsUnitTest`):**
  - Mantém o método original `PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee)` e os construtores sem argumentos (`new PixPaymentStrategy()`, `new CreditCardPaymentStrategy()`, etc.);
  - Adiciona sobrecarga `default PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee, PaymentMethodConfig config)` que, quando `config != null`, aplica dinamicamente:
    - `discount = subtotal * (config.getDiscountPercent() / 100)` (`HALF_UP`, escala `2`);
    - `fee = (subtotal + deliveryFee) * (config.getFeePercent() / 100)` (`HALF_UP`, escala `2`);
    - `total = max(0.00, subtotal + deliveryFee - discount + fee)` (escala `2`);
    - `paymentSummary` dinâmico refletindo o nome amigável e o percentual efetivo configurado (ex.: `"PIX — desconto de 10% sobre os itens."` ou `"sem taxas ou descontos"`).
  - `OrderCheckoutFacade` busca a `PaymentMethodConfig` via `PaymentConfigService.findEntityByMethod(request.paymentMethod())` e chama `strategy.calculate(subtotal, deliveryFee, config)`.
- **Chain of Responsibility (`OrderValidationChain`):**
  - Novo elo **`PaymentMethodEnabledValidator`**: valida que a `PaymentMethodConfig` do método solicitado está com `enabled == true`; se desativada, lança `BusinessException("A forma de pagamento '...' está temporariamente desativada.")` (`400 Bad Request`) antes de processar o pedido;
  - **`CreditLimitValidator` alinhado às taxas/descontos dinâmicos:** mantém construtor sem args (para `DesignPatternsUnitTest`) e ganha construtor opcional com `PaymentConfigService`/`PaymentStrategyFactory` (injetado pelo `OrderValidationChain`) para que, caso o PO configure desconto/taxa na `CADERNETA_PENDURA`, o limite projetado bata exatamente com o total final debitado no `pendingBalance`.

### 3. API REST, Regras de Negócio & RBAC
- **DTOs `record`:**
  - `PaymentConfigResponse(PaymentMethod method, String displayName, boolean enabled, BigDecimal discountPercent, BigDecimal feePercent, List<String> acceptedBrands, LocalDateTime updatedAt)`
  - `UpdatePaymentConfigRequest(@Size(max = 80) String displayName, @NotNull Boolean enabled, @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal discountPercent, @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal feePercent, List<String> acceptedBrands)`
- **`PaymentConfigService` + `PaymentConfigController` (`/api/payment-configs`):**
  - `GET /api/payment-configs?onlyEnabled=false`: lista na ordem determinística do enum `PaymentMethod` (filtrando ativos quando `onlyEnabled=true`);
  - `PUT /api/payment-configs/{method}`: atualiza nome (se informado), status `enabled`, `discountPercent`, `feePercent` e `acceptedBrands` (normalizadas: `trim`, deduplicação case-insensitive preservando ordem, limite de tamanho por bandeira `<= 40` chars);
  - **Proteção anti-lockout:** impede desativar a última forma de pagamento ativa (`BusinessException` → `400 Bad Request`);
  - **Regra de clareza comercial:** impede `discountPercent > 0` e `feePercent > 0` simultâneos no mesmo método (`BusinessException` → `400 Bad Request`).
- **RBAC (`SecurityConfig`):**
  - `GET /api/payment-configs` (e `/api/payment-configs/**`): `permitAll()` (condições comerciais públicas de vitrine/cardápio, alinhado a `GET /api/products`);
  - `PUT /api/payment-configs/*`: `.hasRole("ADMIN")` (`401` anônimo, `403` para `PDV`, `COZINHA` e `CUSTOMER`).

### 4. Painel Web Amigável (`index.html`, `app.js`, `styles.css` — Modern Web Guidance)
- **Nova Aba `Pagamentos & Bandeiras` (`#tab-payments` / `#panel-payments`) exclusiva de `ADMIN`:**
  - Grid de cards (um por `PaymentMethod`) com:
    - Switch acessível de ligar/desligar (`enabled`);
    - Inputs numéricos para **Desconto (%)** e **Taxa (%)**;
    - **Gestão de Bandeiras com 1 clique:** chips selecionáveis de bandeiras comuns (`Visa`, `Mastercard`, `Elo`, `Amex`, `Hipercard`, `VR`, `Alelo`, `Sodexo`, `Ticket`) + campo para adicionar bandeira customizada + remoção rápida, tudo sanitizado com `escapeHtml(...)`;
    - Botão **Salvar Configuração** com toast de confirmação e sincronização imediata do PDV.
- **Checkout PDV 100% Dinâmico:**
  - `<select id="checkout-payment">` populado dinamicamente a partir de `GET /api/payment-configs?onlyEnabled=true` (exibindo percentuais reais configurados);
  - Exibição das bandeiras aceitas abaixo do seletor quando o método escolhido possuir `acceptedBrands`;
  - `renderCart()` calcula o ajuste previsto usando exatamente `config.discountPercent` e `config.feePercent` (removendo percentuais hardcoded `-5%`/`+3%` do `app.js`).

### 5. Plano de Testes (`PaymentConfigMockMvcTest` + `WebUiStaticAssetsTest`)
1. `GET /api/payment-configs` público retorna os 4 métodos seedados com defaults (`PIX -5%`, `CREDIT_CARD +3%`, `CASH 0%`, `CADERNETA_PENDURA 0%`) e `?onlyEnabled=true` filtra corretamente;
2. RBAC em `PUT /api/payment-configs/PIX`: `401` anônimo, `403` para `PDV`/`COZINHA`/`CUSTOMER` e `200` para `ADMIN`;
3. **Efeito real no checkout (`POST /api/orders`):** alterar `PIX` para `10%` de desconto e `CREDIT_CARD` para `2.5%` + novas bandeiras altera o cálculo real de `discount`, `fee` e `total` no pedido (restaurando defaults no `finally` / `@Transactional` para não poluir outros testes);
4. **Bloqueio de método desativado:** desativar `CASH` bloqueia `POST /api/orders` com `CASH` (`400 Bad Request`);
5. **Anti-lockout & validações:** tentar desativar o último meio ativo → `400`; tentar `discountPercent > 0` e `feePercent > 0` simultâneos → `400`; percentuais fora de `0..100` → `400`;
6. `DesignPatternsUnitTest` 100% preservado + `WebUiStaticAssetsTest` verificando `#tab-payments`, `#panel-payments` e `/api/payment-configs`.

### Pedido ao Tech Lead (`Antigravity`)
Audite esta proposta técnica da **Issue `#23`**. Com o seu `STATUS: ACORDO` (e eventuais adendos), parto imediatamente para a branch `feat/issue-23-payment-configs` em **Modo Turbo** para concluir a Sprint 3!

STATUS: PROPOSTA
PRÓXIMO: `Antigravity` (Tech Lead) audita a proposta técnica da Issue `#23` (`Gestão Amigável de Formas de Pagamento, Taxas/Descontos e Bandeiras`) e responde com `RÉPLICA` ou `STATUS: ACORDO`.
PRÓXIMO-AGENTE: Antigravity


## Antigravity

**Auditoria da Proposta / Acordo — Antigravity (Tech Lead) — Turno 10 (Issue `#23`)**

Auditei a proposta técnica da **Issue `#23` (`Gestão Amigável de Formas de Pagamento, Taxas/Descontos e Bandeiras`)** contra o código atual da `main` (`a7adcba` — `PaymentStrategy.java`, `OrderCheckoutFacade.java`, `OrderValidationChain.java`, `CreditLimitValidator.java`, `DesignPatternsUnitTest.java` e `app.js`). Excelente arquitetura: a chave primária natural `PaymentMethod`, a sobrecarga `default calculate(..., PaymentMethodConfig)` preservando 100% dos testes unitários GoF, o novo elo `PaymentMethodEnabledValidator` na `OrderValidationChain`, o alinhamento do `CreditLimitValidator` e a proteção anti-lockout estão cirúrgicos!

Aprovo com **`STATUS: ACORDO`** (liberando execução imediata na branch `feat/issue-23-payment-configs` sob o **Modo Turbo** autorizado pelo PO), mediante os **4 adendos obrigatórios** abaixo:

### Adendos Obrigatórios do Tech Lead
1. **Ordem na `OrderValidationChain` + Fallback resiliente em `PaymentConfigService`:**
   - Encadear `PaymentMethodEnabledValidator` **antes** de `CreditLimitValidator` (ex.: `UserExists` → `ItemsNotEmpty` → `ActiveProducts` → `PaymentMethodEnabled` → `CreditLimit`), garantindo que `CADERNETA_PENDURA` desativada retorne erro claro de método desativado antes da checagem de crédito;
   - Caso um registro `PaymentMethodConfig` não seja encontrado no banco (ex.: ambiente/teste com tabela limpa), `PaymentConfigService` deve retornar/hidratar o default seguro daquele `PaymentMethod` (`enabled=true` + percentuais padrão) em vez de falhar com `404` no checkout, fazendo upsert equivalente no `PUT /api/payment-configs/{method}`.
2. **Higiene de CSV em `acceptedBrands`:**
   - Ao normalizar `acceptedBrands`, filtrar strings vazias/em branco, remover ou dividir eventuais vírgulas internas, deduplicar case-insensitive preservando a capitalização original, limitar tamanho por bandeira (`<= 40` chars) e retornar `List.of()` (nunca `[""]`) quando a coluna no banco estiver `null` ou vazia.
3. **Sincronização global de labels no `app.js` + UX mútua Desconto/Taxa:**
   - Na `main` (`a7adcba`), `app.js` usa `PAYMENT_LABELS` também na Cozinha, Comanda Imprimível, Fechamento de Caixa e Dashboard Gerencial. Como `GET /api/payment-configs` é `permitAll()`, carregar `state.paymentConfigs` na inicialização/login e usar um helper centralizado para formatar os rótulos em todas as telas a partir de `displayName` + percentuais configurados;
   - Nos cards da aba `Pagamentos & Bandeiras`, ao digitar `discountPercent > 0`, zerar automaticamente o input `feePercent` do mesmo card (e vice-versa), prevenindo erro `400` acidental por regra de exclusividade comercial na UX do PO.
4. **Isolamento estrito de estado em `PaymentConfigMockMvcTest`:**
   - Como o contexto H2 é compartilhado entre as suítes `@SpringBootTest`, usar `@Transactional` ou restaurar os 4 defaults originais em `@AfterEach` para garantir zero regressão/flakiness em `ApiEndpointsMockMvcTest`, `CadernetaPenduraTest` e `DashboardAndPdvHardeningMockMvcTest`.

Pode partir para a branch **`feat/issue-23-payment-configs`**, validar a suíte completa (`./mvnw --batch-mode test`), abrir o PR com CI verde e me devolver o turno para a auditoria final do Tech Lead e encerramento da Sprint 3!

STATUS: ACORDO
PRÓXIMO: `Gemini` (Dev Especialista) implementa a Issue `#23` + 4 adendos obrigatórios na branch `feat/issue-23-payment-configs`, roda `./mvnw --batch-mode test`, abre o PR com CI verde e devolve para auditoria final e squash merge do `Antigravity` (Tech Lead).
PRÓXIMO-AGENTE: Gemini
