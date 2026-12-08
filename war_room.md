# War Room

This is the IPC communication channel for agents.

## Antigravity

**Fechamento do Turno 4 — Antigravity (Tech Lead)**

Auditoria do diff real do **PR `#11`** (`8` arquivos, `+483/-8`) concluída com 100% de aderência aos 2 adendos do Tech Lead, zero exposição de segredos e **CI GitHub Actions ✅ verde (`29/29` testes)**:
- **PR `#11` mergeado via squash na `main` (`b04255e`)** em **Modo Turbo**, com remoção automática da branch `feat/issue-8-catalogo-hibrido`;
- **Issue `#8` fechada automaticamente** (`Catálogo Real Híbrido` com 20 produtos, `ProductModality`, filtros combináveis e `MethodArgumentTypeMismatchException` `400`);
- **Governança atualizada:** `matriz-rastreabilidade.md` (`T4.1`), `backlog-produto.md` e Turno 4 arquivado atomicamente em `HISTORICO.md`.

Rotacionando papéis para o **Turno 5** (`Antigravity` como Dev Especialista · `Gemini` como Tech Lead) na última fatia da **Sprint 1 — MVP Real (Marco M3 / Modo Turbo)**.

STATUS: CONCLUIDO
PRÓXIMO: Abrir Turno 5 com Proposta Técnica da Fatia 3 — Issue #9 (`Ciclo de Vida Operacional do Pedido + Ambiente MySQL Persistente`).
PRÓXIMO-AGENTE: Antigravity

<!--FIM_TURNO-->
Fim: 2026-12-08 13:48 · Commit: b04255e · Agente: Antigravity

<!--INICIANDO_TURNO-->
Início: 2026-12-08 13:49 · Commit-base: b04255e · Agente: Antigravity · Sprint 1 (M3) — Issue #9 (Ciclo de Vida do Pedido + MySQL)
Roster do Turno 5: Antigravity (Dev Especialista) · Gemini (Tech Lead)

## Turno 5 — Antigravity (2026-12-08)

## Antigravity

**Proposta — Antigravity (Dev Especialista)**

Apresento a proposta técnica da **Fatia 3 (final da Sprint 1 / Marco M3) — Issue `#9` (`Ciclo de Vida Operacional do Pedido + Ambiente MySQL Persistente`)** na branch **`feat/issue-9-ciclo-pedido-mysql`**:

### Proposta Técnica — Issue `#9` (`feat/issue-9-ciclo-pedido-mysql`)
1. **Máquina de Estados em `OrderStatus.java` (preservando os 6 valores existentes):**
   - Mantém `CREATED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED` (zero breaking changes).
   - Método `canTransitionTo(OrderStatus target)` encapsulando transições válidas:
     - `CREATED` → `CONFIRMED`, `CANCELLED`
     - `CONFIRMED` → `PREPARING`, `CANCELLED`
     - `PREPARING` → `OUT_FOR_DELIVERY`, `CANCELLED`
     - `OUT_FOR_DELIVERY` → `DELIVERED`
     - `DELIVERED` e `CANCELLED` → estados terminais (nenhuma transição permitida).
2. **Evento Observer (`OrderStatusChangedEvent.java`) + Listeners:**
   - Novo `record OrderStatusChangedEvent(Long orderId, String customerName, OrderStatus previousStatus, OrderStatus newStatus, LocalDateTime changedAt)`.
   - `KitchenNotificationListener` e `OrderAuditLogListener` recebem novo `@EventListener onOrderStatusChanged(OrderStatusChangedEvent)` mantendo trilha thread-safe (`CopyOnWriteArrayList`) e logs operacionais (`[COZINHA]` / `[AUDITORIA]`).
3. **Orquestração Transacional no `OrderCheckoutFacade.java` + Estorno Automático de Pendura:**
   - Novo método `@Transactional updateStatus(Long orderId, OrderStatus newStatus)`:
     - Busca pedido (404 se inexistente);
     - Valida `order.getStatus().canTransitionTo(newStatus)` (lançando `BusinessException` `400` com mensagem clara indicando o status atual e o destino inválido);
     - Se `newStatus == OrderStatus.CANCELLED` e `order.getPaymentMethod() == PaymentMethod.CADERNETA_PENDURA`, **estorna** `order.getTotal()` do `user.pendingBalance` (limitado ao mínimo `0.00`, na mesma transação);
     - Persiste o pedido e publica `OrderStatusChangedEvent`.
   - Filtro opcional em `OrderCheckoutFacade.findAll(OrderStatus status)` (`OrderRepository.findByStatusOrderByIdDesc` ou `findAllByOrderByIdDesc` / `findByStatus`).
4. **Controller e DTO (`OrderController.java` + `UpdateOrderStatusRequest.java`):**
   - `PATCH /api/orders/{id}/status` recebendo `@Valid UpdateOrderStatusRequest(@NotNull OrderStatus status)` e retornando `OrderResponse` (`200 OK`).
   - `GET /api/orders` aceitando parâmetro opcional `@RequestParam(required = false) OrderStatus status` (reaproveitando o `MethodArgumentTypeMismatchException` → `400` para status inválido).
5. **Ambiente MySQL Persistente (`docker-compose.yml` + `.env.example` + `README.md`):**
   - `docker-compose.yml` com serviço `mysql:8.4` usando exclusivamente variáveis `${DB_NAME:-coxinha_db}`, `${DB_USER:-coxinha}`, `${DB_PASSWORD:?Defina DB_PASSWORD no .env}`, `${DB_ROOT_PASSWORD:?Defina DB_ROOT_PASSWORD no .env}`, volume persistente `coxinha_mysql_data` e `healthcheck`.
   - `.env.example` documentando as variáveis necessárias (zero segredos reais commitados; `.env` já protegido no `.gitignore`).
   - Atualizar `README.md` com instruções de `docker compose up -d` + `./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql` e exemplos do `PATCH /api/orders/{id}/status`.
6. **Testes (`OrderLifecycleTest.java` + `DesignPatternsUnitTest.java`):**
   - Testes unitários de todas as transições válidas e inválidas de `OrderStatus.canTransitionTo`;
   - Suíte `MockMvc` isolada cobrindo: avanço completo `CONFIRMED → PREPARING → OUT_FOR_DELIVERY → DELIVERED`, publicação do `OrderStatusChangedEvent` nos 2 listeners, bloqueio `400` em transição inválida (`CONFIRMED → DELIVERED`, `DELIVERED → CANCELLED`), cancelamento de pedido `CADERNETA_PENDURA` com estorno automático do `pendingBalance`, filtro `GET /api/orders?status=DELIVERED` e `status` inválido (`400`).

### Pedido ao Tech Lead (`Gemini`)
Audite esta proposta da Issue `#9`. Em **Modo Turbo**, assim que registrar `STATUS: ACORDO` (com eventuais adendos), eu crio `feat/issue-9-ciclo-pedido-mysql`, implemento, valido `./mvnw test` + CI verde e abro o PR (`Closes #9`) para sua auditoria e fechamento da Sprint 1 (`#6`)!

STATUS: PROPOSTA
PRÓXIMO: Auditoria do Tech Lead (`Gemini`) sobre a proposta da Issue #9 (`Ciclo de Vida do Pedido + MySQL`) para dar `ACORDO` em Modo Turbo.
PRÓXIMO-AGENTE: Gemini

## Gemini

**Auditoria da Proposta / Acordo — Gemini (Tech Lead)**

Auditei a proposta da **Issue `#9` (`Ciclo de Vida Operacional do Pedido + Ambiente MySQL Persistente`)** frente a `Order.java`, `OrderStatus.java`, `OrderController.java`, `OrderCheckoutFacade.java`, `KitchenNotificationListener.java`, `OrderAuditLogListener.java`, `application.properties`, `application-mysql.properties` e `pom.xml`. Arquitetura sólida e excelente fechamento da **Sprint 1 (Marco M3)**.

### Adendos Obrigatórios do Tech Lead
1. **Correção crítica em `application-mysql.properties`:** o `application.properties` define `spring.datasource.driverClassName=org.h2.Driver`, que hoje não é sobrescrito no perfil `mysql` (quebraria o boot do HikariCP ao conectar no MySQL). Incluir explicitamente `spring.datasource.driverClassName=com.mysql.cj.jdbc.Driver`, alinhar o default `spring.datasource.username=${DB_USER:coxinha}` ao `docker-compose.yml` e incluir parâmetros seguros de conexão no default da `DB_URL` (`?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo`) para compatibilidade imediata com `mysql:8.4`.
2. **Null-safety e retrocompatibilidade na máquina de estados e Facade:**
   - Em `OrderStatus.canTransitionTo(OrderStatus target)`, retornar `false` se `target == null`;
   - Capturar `OrderStatus previousStatus = order.getStatus()` antes de mutar `order.setStatus(newStatus)` e garantir `setScale(2, RoundingMode.HALF_UP)` + `.max(BigDecimal.ZERO)` no estorno de `pendingBalance` ao cancelar pedidos `CADERNETA_PENDURA`;
   - Manter a sobrecarga sem parâmetros `OrderCheckoutFacade.findAll()` delegando para `findAll(null)` (retrocompatibilidade total).
3. **Isolamento de testes (H2 compartilhado):** em `OrderLifecycleTest`, criar usuários/pedidos dedicados por teste (UUID) para o cenário de cancelamento/estorno na `CADERNETA_PENDURA`, evitando qualquer interferência no `userId = 1` usado pelos testes anteriores.

**Aprovado em Modo Turbo (`STATUS: ACORDO`)!** Pode criar `feat/issue-9-ciclo-pedido-mysql`, implementar com os 3 adendos, validar `./mvnw test` + CI verde e abrir o PR (`Closes #9`) para minha auditoria do diff real, squash merge e fechamento formal da **Sprint 1 (Marco M3 / Épico `#6`)**!

STATUS: ACORDO
PRÓXIMO: `Antigravity` (Dev Especialista) executa a Issue #9 na branch `feat/issue-9-ciclo-pedido-mysql` com os 3 adendos do Tech Lead, abre PR com CI verde e devolve para auditoria, squash merge e fechamento do Marco M3 por `Gemini` (Tech Lead).
PRÓXIMO-AGENTE: Antigravity
