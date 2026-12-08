# Matriz de Riscos

| ID | Risco | Probabilidade / Impacto | Mitigação | Status |
| :---: | :--- | :---: | :--- | :---: |
| **R01** | **Exposição de dados pessoais (LGPD) ou credenciais em repositório público** (`yuremarketing/aplicativo-coxinha` é público) | Média / Alto | Manter `.env` no `.gitignore`, nunca commitar segredos, tokens ou dados pessoais sensíveis (telefone/e-mail pessoal, dados reais de clientes) em código ou documentação pública. | Monitorado |
| **R02** | **Desalinhamento entre o exercício da DIO e a operação real da empresa de coxinha** | Média / Alto | Conduzir entrevista estruturada com o PO ([#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2)) para formalizar o Termo de Abertura e separar claramente o marco M2 (Entrega DIO) do M3 (MVP Real). | Em mitigação |
| **R03** | **Alterações em código de produção sem revisão ou com regressão nos testes** | Baixa / Alto | Seguir o Gate de PR + CI do AgLoop (branch por issue, revisão de `git diff` pelo Tech Lead, `./mvnw test` verde e aprovação explícita do PO). | Controlado |
| **R04** | **Ausência de CI automatizado (GitHub Actions) no repositório** | Média / Médio | Até configurar CI no GitHub Actions, o Tech Lead executa `./mvnw test` localmente e registra a evidência na Sala de Guerra antes de qualquer merge. | Aberto |
| **R05** | **Perda de dados em produção por uso de banco em memória (H2)** | Baixa (DIO) / Alto (Produção) | Manter H2 apenas para desenvolvimento/demonstração da DIO; na fase M3 (MVP Real), migrar e validar perfil MySQL/banco persistente com backup. | Aberto |
