# ADR-0002 — Estratégia de Persistência (H2 para Dev/DIO e MySQL para Produção)

- **Status:** Aceita
- **Data:** 2026-12-08
- **Autores:** Antigravity (documentação retroativa do código-base) · Aprovação PO: Yure Mark

## Contexto
Para o desafio da DIO, qualquer avaliador precisa clonar o repositório e subir a aplicação imediatamente sem configurar banco externo. Por outro lado, para a operação real da empresa de coxinha (Marco M3), dados de clientes, pedidos e caderneta de pendura não podem se perder ao reiniciar o servidor.

## Decisão
- **Perfil padrão (`application.properties`):** Banco em memória **H2** populado via `DataSeeder` na inicialização, acompanhado de **Swagger UI** para demonstração e testes imediatos.
- **Perfil de produção (`application-mysql.properties`):** Banco relacional **MySQL** (credenciais exclusivamente via variáveis de ambiente / `.env` fora do Git).

## Consequências
- **Positivas:** Zero fricção para execução local e avaliação na DIO; caminho claro para persistência real no Marco M3.
- **Trade-offs / Risco mitigado (R05):** Exige validar migrações/schema e backups no perfil MySQL antes do go-live na empresa real.
