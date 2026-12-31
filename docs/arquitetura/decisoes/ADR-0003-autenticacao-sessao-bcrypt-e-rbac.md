# ADR-0003 — Autenticação via Sessão HTTP (`HttpOnly`), `BCrypt` e Controle de Acesso (RBAC)

- **Status:** Aceita
- **Data:** 2026-12-31
- **Autores:** Gemini (Dev Especialista) · Revisão Tech Lead: Antigravity · Aprovação PO: Yure Mark (`@yuremarketing`)
- **Issue vinculada:** [#21](https://github.com/yuremarketing/aplicativo-coxinha/issues/21)

## Contexto
Para levar o `aplicativo-coxinha` à operação comercial real (Marco M5 — Sprint 3), a API e o painel operacional não podem permanecer abertos sem autenticação: qualquer cliente ou terceiro poderia alterar limites da Caderneta de Pendura, despachar lotes B2B, cancelar pedidos ou criar produtos/franquias.

Além disso, o projeto já utiliza `spring-boot-starter-security`, serve o painel operacional na mesma origem (`src/main/resources/static/`) e precisa manter compatibilidade com o banco H2 (avaliação/dev) e com o banco MySQL 8.4 persistente populado na Sprint 2.

## Decisão
1. **Sessão HTTP Stateful (`HttpSession`):**
   - Adotar autenticação por sessão gerenciada pelo Spring Security 6 (`HttpSessionSecurityContextRepository`), com cookie `HttpOnly` e `SameSite=Lax` (`server.servlet.session.cookie.http-only=true`, `same-site=lax`).
   - Endpoints dedicados em `/api/auth`: `POST /api/auth/login` (persiste o `SecurityContext` explicitamente via `SecurityContextRepository.saveContext`), `GET /api/auth/me` e `POST /api/auth/logout` (`SecurityContextLogoutHandler`).
   - Não introduzir bibliotecas JWT externas nesta fase, evitando exposição de tokens em `localStorage` a XSS e simplificando revogação imediata no logout.
2. **Senhas com `BCrypt` e Migração Defensiva:**
   - Utilizar `BCryptPasswordEncoder` no `DataSeeder` e em `POST /api/users`.
   - Seed idempotente das contas operacionais (`admin@coxinha.com`, `pdv@coxinha.com`, `cozinha@coxinha.com`) com senhas configuráveis via variáveis de ambiente (`APP_ADMIN_PASSWORD`, `APP_PDV_PASSWORD`, `APP_COZINHA_PASSWORD`), preservando IDs 1 e 2 (`cliente@coxinha.com` e `maria@coxinha.com`).
   - Migração defensiva automática no startup para converter eventuais registros legados pré-Sprint 3 (senha em texto plano ou `role` nulo) para hash `BCrypt` e `UserRole`.
   - Cadastros rápidos de clientes no balcão sem senha persistem `password = null` (conta inapta para login até definição de senha, retornando `401` sem erro interno).
3. **RBAC Fail-Closed (`UserRole`):**
   - Perfis explícitos: `ADMIN`, `PDV`, `COZINHA` e `CUSTOMER`.
   - Cardápio (`GET /api/products/**`), assets estáticos e documentação OpenAPI permanecem acessíveis; demais rotas seguem princípio de menor privilégio com `anyRequest().authenticated()`.
   - Proteções adicionais de regra de negócio: apenas `ADMIN` cria usuários com perfil distinto de `CUSTOMER` (anti-escalação) e `CUSTOMER` só cria pedidos para o próprio `userId` (anti-IDOR).
   - Respostas `401` e `403` padronizadas em JSON (`JsonAuthenticationEntryPoint` e `JsonAccessDeniedHandler`), sem popup HTTP Basic no navegador.

## Trade-offs e Evolução Futura
- **CSRF:** mantido `csrf.disable()` apoiado em cookie `SameSite=Lax` e payloads JSON (`Content-Type: application/json`) para preservar ergonomia no Swagger UI, cURL e testes automatizados. **Regra obrigatória:** caso o painel passe a operar em origem cruzada (`SameSite=None` + CORS com credenciais), habilitar `CookieCsrfTokenRepository.withHttpOnlyFalse()` antes de ir a produção.
- **HTTPS:** em deploy público, configurar `server.servlet.session.cookie.secure=true` atrás de TLS/proxy reverso.
