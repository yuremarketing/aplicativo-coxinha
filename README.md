# Coxinha Delivery API — Design Patterns com Java & Spring Boot

API REST de delivery de coxinhas desenvolvida em **Java 17 + Spring Boot 3.5** para o desafio **Design Patterns com Java: Dos Clássicos (GoF) ao Spring Framework** da DIO.

O objetivo do projeto é demonstrar, em um domínio real de e-commerce/delivery, como **Padrões de Projeto clássicos (GoF)** trabalham em conjunto com os recursos nativos do **Spring Framework**.

---

## Padrões de Projeto Aplicados

| Padrão | Categoria | Implementação no Projeto | Papel |
| :--- | :--- | :--- | :--- |
| **Singleton** | Criacional | [`DeliveryPricingConfig`](src/main/java/com/coxinha/app/pattern/singleton/DeliveryPricingConfig.java) + Beans Spring (`@Service`, `@Component`, `@Repository`) | Centraliza regras globais de frete, taxa e desconto em uma única instância thread-safe (Bill Pugh Holder) e aproveita o escopo singleton padrão do container Spring. |
| **Strategy** | Comportamental | [`PaymentStrategy`](src/main/java/com/coxinha/app/pattern/strategy/PaymentStrategy.java), [`PixPaymentStrategy`](src/main/java/com/coxinha/app/pattern/strategy/PixPaymentStrategy.java), [`CreditCardPaymentStrategy`](src/main/java/com/coxinha/app/pattern/strategy/CreditCardPaymentStrategy.java), [`CashPaymentStrategy`](src/main/java/com/coxinha/app/pattern/strategy/CashPaymentStrategy.java), [`CadernetaPenduraPaymentStrategy`](src/main/java/com/coxinha/app/pattern/strategy/CadernetaPenduraPaymentStrategy.java), [`PaymentStrategyFactory`](src/main/java/com/coxinha/app/pattern/strategy/PaymentStrategyFactory.java) | Encapsula as regras de cálculo de cada forma de pagamento (`PIX`: 5% de desconto, `CREDIT_CARD`: 3% de taxa, `CASH`: 0%, `CADERNETA_PENDURA`: crédito local na caderneta), selecionadas dinamicamente sem `if/else`. |
| **Chain of Responsibility** | Comportamental | [`OrderValidator`](src/main/java/com/coxinha/app/pattern/chain/OrderValidator.java), [`UserExistsValidator`](src/main/java/com/coxinha/app/pattern/chain/UserExistsValidator.java), [`ItemsNotEmptyValidator`](src/main/java/com/coxinha/app/pattern/chain/ItemsNotEmptyValidator.java), [`ActiveProductsValidator`](src/main/java/com/coxinha/app/pattern/chain/ActiveProductsValidator.java), [`CreditLimitValidator`](src/main/java/com/coxinha/app/pattern/chain/CreditLimitValidator.java), [`OrderValidationChain`](src/main/java/com/coxinha/app/pattern/chain/OrderValidationChain.java) | Encadeia validações independentes antes de confirmar o pedido (existência do cliente, itens válidos, produtos ativos e limite disponível na Caderneta de Pendura). |
| **Facade** | Estrutural | [`OrderCheckoutFacade`](src/main/java/com/coxinha/app/pattern/facade/OrderCheckoutFacade.java) | Oferece uma interface única (`checkout`) para o `OrderController`, escondendo a orquestração entre validações, precificação, estratégia de pagamento, persistência e disparo de eventos. |
| **Observer** | Comportamental | [`OrderConfirmedEvent`](src/main/java/com/coxinha/app/pattern/observer/OrderConfirmedEvent.java), [`KitchenNotificationListener`](src/main/java/com/coxinha/app/pattern/observer/KitchenNotificationListener.java), [`OrderAuditLogListener`](src/main/java/com/coxinha/app/pattern/observer/OrderAuditLogListener.java) | Publica eventos de domínio via `ApplicationEventPublisher` e notifica múltiplos observadores (`@EventListener`) de forma desacoplada (fila de preparo da cozinha e trilha de auditoria). |

### Fluxo de Checkout (`POST /api/orders`)

```text
OrderController
   └── OrderCheckoutFacade (Facade)
         ├── 1. OrderValidationChain (Chain of Responsibility)
         │       ├── UserExistsValidator
         │       ├── ItemsNotEmptyValidator
         │       ├── ActiveProductsValidator
         │       └── CreditLimitValidator (Caderneta de Pendura)
         ├── 2. DeliveryPricingConfig.getInstance() (Singleton)
         ├── 3. PaymentStrategyFactory -> PaymentStrategy (Strategy)
         │       ├── PixPaymentStrategy (-5%)
         │       ├── CreditCardPaymentStrategy (+3%)
         │       ├── CashPaymentStrategy (0%)
         │       └── CadernetaPenduraPaymentStrategy (0%, lança no saldo)
         ├── 4. OrderRepository.save(order)
         └── 5. ApplicationEventPublisher.publishEvent(OrderConfirmedEvent) (Observer)
                 ├── KitchenNotificationListener (@EventListener)
                 └── OrderAuditLogListener (@EventListener)
```

---

## Como Executar

O projeto usa **banco em memória H2** por padrão (com dados iniciais semeados automaticamente pelo `DataSeeder`), então não é necessário configurar MySQL para testar.

```bash
# Clonar e entrar no projeto
cd aplicativo-coxinha

# Rodar os testes automatizados
./mvnw test

# Iniciar a API
./mvnw spring-boot:run
```

- **Painel Web Operacional (com Login por Perfil):** `http://localhost:8080/`
- **Swagger UI (Documentação interativa):** `http://localhost:8080/swagger-ui.html`
- **Console H2:** `http://localhost:8080/h2-console` *(JDBC URL: `jdbc:h2:mem:coxinha_db`, user: `sa`, senha em branco)*

### Autenticação e Perfis de Acesso (Sprint 3 — Issue `#21`)
A API e o painel web utilizam **sessão HTTP `HttpOnly` (`SameSite=Lax`)**, senhas criptografadas com **`BCrypt`** e controle de acesso por perfil (`ADMIN`, `PDV`, `COZINHA`, `CUSTOMER`).

Contas semeadas no perfil padrão (H2 dev — em produção/MySQL sobrescreva via `APP_ADMIN_PASSWORD`, `APP_PDV_PASSWORD`, `APP_COZINHA_PASSWORD` e `APP_CUSTOMER_PASSWORD` no `.env`):
- **ADMIN:** `admin@coxinha.com` / `admin123` (acesso completo: cardápio/PDV, cozinha, caderneta/limites, B2B/franquias, **Dashboard Gerencial com Curva ABC** e **Gestão de Pagamentos, Taxas/Descontos & Bandeiras**)
- **PDV:** `pdv@coxinha.com` / `pdv123` (PDV de balcão com busca rápida, fechamento de caixa diário, impressão de comanda, cozinha e quitação/cadastro rápido de clientes na caderneta)
- **COZINHA:** `cozinha@coxinha.com` / `cozinha123` (fila de preparo e consulta de lotes)
- **CUSTOMER:** `cliente@coxinha.com` / `123456` (cardápio e criação de pedidos na própria conta)

```bash
# Exemplo de login via cURL salvando o cookie de sessão
curl -i -c cookies.txt -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@coxinha.com","password":"admin123"}'

# Consultar perfil autenticado usando o cookie
curl -b cookies.txt http://localhost:8080/api/auth/me

# Encerrar sessão
curl -b cookies.txt -X POST http://localhost:8080/api/auth/logout
```

> Para rodar com **MySQL persistente** via Docker Compose:
> ```bash
> cp .env.example .env   # ajuste DB_PASSWORD e DB_ROOT_PASSWORD no .env (fora do Git)
> docker compose up -d
> set -a && source .env && set +a
> ./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
> ```

---

## Exemplos de Requisição

### Listar e filtrar o Catálogo Real Híbrido
```bash
# Listar todo o catálogo semeado (Clássicos, Sabores do Oriente, Combos 12/50/100, Congelados 25/50 e Complementos)
curl http://localhost:8080/api/products

# Filtrar por modalidade (FRITO_NA_HORA, CONGELADO, COMBO_FESTA, COMPLEMENTO)
curl "http://localhost:8080/api/products?onlyActive=true&modality=CONGELADO"

# Filtrar por categoria (case-insensitive) e modalidade combinadas
curl "http://localhost:8080/api/products?onlyActive=true&modality=FRITO_NA_HORA&category=Sabores%20do%20Oriente"
```

### Criar um pedido com PIX (5% de desconto + frete grátis acima de R$ 60,00)
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "paymentMethod": "PIX",
    "items": [
      { "productId": 4, "quantity": 2 }
    ]
  }'
```

### Testar a Chain of Responsibility (produto inativo — retorna `400 Bad Request`)
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "paymentMethod": "CASH",
    "items": [
      { "productId": 5, "quantity": 1 }
    ]
  }'
```

### Caderneta de Pendura (ajustar limite, comprar na pendura e quitar saldo)
```bash
# Ajustar limite de crédito do cliente
curl -X PATCH http://localhost:8080/api/users/1/credit-limit \
  -H "Content-Type: application/json" \
  -d '{ "creditLimit": 150.00 }'

# Criar pedido na Caderneta de Pendura
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "paymentMethod": "CADERNETA_PENDURA",
    "items": [
      { "productId": 4, "quantity": 1 }
    ]
  }'

# Registrar pagamento/quitação parcial ou total
curl -X POST http://localhost:8080/api/users/1/pendura/settle \
  -H "Content-Type: application/json" \
  -d '{ "amount": 20.00 }'
```

### Ciclo de Vida Operacional do Pedido (`PATCH /api/orders/{id}/status`)
```bash
# Avançar status: CONFIRMED -> PREPARING -> OUT_FOR_DELIVERY -> DELIVERED (ou CANCELLED)
curl -X PATCH http://localhost:8080/api/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{ "status": "PREPARING" }'

# Listar pedidos filtrando por status operacional
curl "http://localhost:8080/api/orders?status=PREPARING"
```

---

## Tecnologias

- Java 17
- Spring Boot 3.5.7 (Web, Data JPA, Security, Validation, Spring Events)
- H2 Database (padrão) & MySQL (perfil opcional)
- Springdoc OpenAPI / Swagger UI
- Lombok, JUnit 5 & Spring MockMvc
- GitHub Actions CI (`.github/workflows/ci.yml`)
