# ADR-0001 — Stack Java 17 + Spring Boot 3.5 e Padrões de Projeto (GoF + Spring)

- **Status:** Aceita
- **Data:** 2026-12-08
- **Autores:** Antigravity (documentação retroativa do código-base) · Aprovação PO: Yure Mark

## Contexto
O `aplicativo-coxinha` precisa atender dois objetivos convergentes definidos no [Termo de Abertura](../../gestao/termo-abertura.md):
1. Entregar o desafio da DIO *"Design Patterns com Java: Dos Clássicos (GoF) ao Spring Framework"* demonstrando aplicação real (não artificial) de padrões clássicos integrados ao ecossistema Spring.
2. Servir como base arquitetural limpa e extensível para a operação real da empresa de coxinha do PO (centos/festas → loja física/delivery híbrido → B2B supermercados → franquias).

## Decisão
Adotar **Java 17**, **Spring Boot 3.5** (Maven Wrapper `./mvnw`) e estruturar o domínio com os seguintes padrões GoF integrados a beans Spring:
- **Singleton:** `DeliveryPricingConfig` e beans gerenciados pelo container IoC do Spring para parâmetros globais de precificação/entrega.
- **Strategy + Factory:** `PaymentStrategy` (`PIX`, `CREDIT_CARD`, `CASH` e futura `CADERNETA_PENDURA`) + `PaymentStrategyFactory` para encapsular regras de pagamento sem condicionais acopladas.
- **Chain of Responsibility:** `OrderValidationChain` para validar sequencialmente usuário, itens e produtos ativos (e futuramente limite de crédito da Caderneta de Pendura).
- **Facade:** `OrderCheckoutFacade` para orquestrar validação, precificação, pagamento e persistência em uma interface única para os controllers.

## Consequências
- **Positivas:** Baixo acoplamento, alta testabilidade unitária e de integração, e facilidade para adicionar novas estratégias (ex.: `CADERNETA_PENDURA`) ou novos validadores sem quebrar fluxos existentes.
- **Trade-offs:** Maior número de classes pequenas; exige disciplina na Sprint DEV para manter consistência de pacotes, DTOs e testes automatizados (`./mvnw test`).
