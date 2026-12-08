# Matriz de Riscos

| ID | Risco | Probabilidade / Impacto | Mitigação | Status |
| :---: | :--- | :---: | :--- | :---: |
| **R01** | **Exposição de dados pessoais (LGPD) ou credenciais em repositório público** (`yuremarketing/aplicativo-coxinha` é público) | Média / Alto | Manter `.env` no `.gitignore`, nunca commitar segredos, tokens ou dados pessoais sensíveis (telefone/e-mail pessoal, dados reais de clientes) em código ou documentação pública. | Monitorado |
| **R02** | **Desalinhamento entre o exercício da DIO e a operação real da empresa de coxinha** | Média / Alto | Entrevista estruturada concluída com o PO ([#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2)), `termo-abertura.md` aprovado e marcos M2 (Entrega DIO) e M3/M4 (Empresa Real) separados no roadmap. | Mitigado |
| **R03** | **Alterações em código de produção sem revisão ou com regressão nos testes** | Baixa / Alto | Seguir o Gate de PR + CI do AgLoop (branch por issue, revisão de `git diff` pelo Tech Lead, `./mvnw test` verde e aprovação explícita do PO). | Controlado |
| **R04** | **Ausência de CI automatizado (GitHub Actions) no repositório** | Média / Médio | Pipeline `.github/workflows/ci.yml` criado no PR [#5](https://github.com/yuremarketing/aplicativo-coxinha/pull/5) executando `./mvnw --batch-mode test` automaticamente em PRs e pushes na `main`. | Mitigado |
| **R05** | **Perda de dados em produção por uso de banco em memória (H2)** | Baixa (DIO) / Alto (Produção) | Ambiente MySQL 8.4 persistente entregue no PR [#12](https://github.com/yuremarketing/aplicativo-coxinha/pull/12) (`docker-compose.yml` com volume `coxinha_mysql_data`, `.env.example` e `application-mysql.properties` com `com.mysql.cj.jdbc.Driver`); H2 mantido apenas para dev/testes. | Mitigado |
