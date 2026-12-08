# Mapa de Dados Pessoais e Diretrizes LGPD

> Repositório `yuremarketing/aplicativo-coxinha` é **público**. Nenhum dado pessoal real de clientes, funcionários ou do PO deve ser commitado no Git.

| Entidade / Fluxo | Dados Coletados (Produção Real — M3+) | Finalidade | Cuidados no Repositório e em Produção |
| :--- | :--- | :--- | :--- |
| **Cliente (`User`)** | Nome, telefone/WhatsApp, e-mail, endereço de entrega | Identificação do pedido, contato e entrega | Em dev/DIO (`DataSeeder`), usar **apenas dados fictícios/anônimos**. Em produção, restringir acesso e proteger banco com credenciais fora do Git. |
| **Pedido (`Order`)** | Itens, valor, forma de pagamento, histórico de pedidos | Execução do preparo, entrega e faturamento | Nunca registrar dados sensíveis de cartão (usar mocks na DIO e gateway tokenizado em produção). |
| **Caderneta de Pendura (futuro)** | Limite de crédito, saldo devedor e histórico de quitação | Controle de crédito local para clientes recorrentes | Acesso restrito ao operador/PO; trilha de auditoria e backup seguro no banco MySQL. |
| **Governança / PO** | Nome público e handle GitHub (`Yure Mark`, `@yuremarketing`) | Identificação da autoridade do projeto | Não expor telefone pessoal ou e-mail privado em arquivos públicos do repositório. |
