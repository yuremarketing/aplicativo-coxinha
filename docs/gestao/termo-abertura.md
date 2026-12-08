# Termo de Abertura e Visão de Produto — `aplicativo-coxinha`

- **Projeto:** `aplicativo-coxinha`
- **Product Owner (PO):** Yure Mark (`@yuremarketing`)
- **Issue de Origem:** [#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2) (entrevista formal com o PO)
- **Artefato de Referência:** [`docs/gestao/artefatos/estudo-mercado-catalogo-salgados.pdf`](artefatos/estudo-mercado-catalogo-salgados.pdf) (*Estudo de Mercado, Benchmark Operacional e Catálogo de Salgados para Delivery: Congelados, Fritos na Hora e Variedades Orientais*)

---

## 1. Problema Real
Atualmente, a operação real da empresa de coxinha do PO recebe pedidos por **telefone** (com anotação manual) e **WhatsApp**, o que gera:
- Falta de padronização no catálogo (sabores, gramaturas, combos de meio cento/cento e congelados);
- Risco de erros manuais em anotações de pedidos, entregas e cobranças;
- Ausência de controle estruturado para modalidades reais de pagamento — incluindo **caderneta de pendura** (fiado/crédito local);
- Dificuldade para escalar a operação para novos canais sem perder margem ou controle operacional.

## 2. Público-Alvo e Visão de Evolução do Negócio
O produto nasce para resolver a operação atual e sustentar quatro fases de crescimento real:

1. **Fase 1 — Operação Atual (Encomendas de Centos / Festas):** Clientes que encomendam centos e meio centos para festas, reuniões e eventos.
2. **Fase 2 — Loja Física + Delivery Híbrido:** Modelo híbrido descrito no Estudo de Mercado — produção centralizada de **salgados congelados em lote** para alimentar simultaneamente o **delivery/balcão frito na hora** e a venda de **pacotes congelados** (25/50 un.) para preparo doméstico.
3. **Fase 3 — Distribuição B2B (Supermercados):** Fornecimento de salgados congelados para supermercados e varejo (com exigências futuras de rotulagem nutricional completa, lote/validade e rastreabilidade da cadeia do frio).
4. **Fase 4 — Franquias:** Escala regional/nacional com produção centralizada e logística própria, inspirada em benchmarks do estudo (*Loucos por Coxinha*, *Casa do Salgado*, *Delícias da Empada*).

## 3. Diretrizes de Catálogo e Pagamentos
Com base na entrevista com o PO e no [Estudo de Mercado](artefatos/estudo-mercado-catalogo-salgados.pdf):

- **Cardápio enxuto brasileiro (6–8 sabores de alto giro):**
  - *Clássicos fritos:* Coxinha (destaque frango com requeijão), bolinha de queijo, quibe, risoles;
  - *Complementos de combo:* Enroladinho de salsicha, croquete;
  - *Assados e doces:* Esfiha, trouxinha, churros e brigadeiro.
- **Linha Diferencial ("Sabores do Oriente" — mesma linha de congelamento/fritura):**
  - *Korokke* (Japão), *Samosa / Sambousek* (Índia / Oriente Médio), *Falafel*, *Rolinho Primavera / Charutos crocantes* e *Guotie*.
- **Arquitetura de Combos:**
  - Combo Individual (10–12 un.), Meio Cento Misto (50 un.), Cento Misto (100 un.), Box Sabores do Oriente (12 un.), Pacotes Congelados para Casa (25/50 un.) e Complementos/Encomendas.
- **Meios de Pagamento:**
  - `PIX`
  - `CREDIT_CARD` (operando com mocks nesta etapa)
  - `CASH` (dinheiro)
  - `CADERNETA_PENDURA` (crédito local / fiado — evolução planejada para o padrão **Strategy** + validação de limite na **Chain of Responsibility**).

## 4. Critérios de Sucesso
- **Curto Prazo (Marco M2 — Desafio DIO):** Retomar o projeto que estava parado e transformá-lo em uma entrega exemplar para o desafio da DIO *"Design Patterns com Java: Dos Clássicos (GoF) ao Spring Framework"*, submetendo o código pré-existente a uma **revisão rigorosa na Sprint DEV** (auditoria técnica, validação ao vivo dos endpoints, testes automatizados e diferenciais de portfólio aprovados pelo PO).
- **Médio e Longo Prazo (Marco M3+ — Empresa Real):** Colocar o aplicativo para rodar de verdade na empresa de coxinha do PO, substituindo o controle manual de telefone/WhatsApp e sustentando a evolução para loja física, distribuição de congelados para supermercados e franquias.

## 5. Aprovação
- **Aprovado pelo PO:** Yure Mark (`@yuremarketing`) em 2026-12-08.
