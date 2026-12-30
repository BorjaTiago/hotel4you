---
type: story
summary: Guardar o preço, o IVA e os dados da encomenda na importação
parent: epic-stock-management
requirements: [RF-28, RF-29]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-197
labels: [stock, import, price, vat]
sprint: 10
---

# Título: Guardar o preço, o IVA e os dados da encomenda na importação

## Contexto

O professor pediu (feedback F1) que o valor e o IVA de cada item do fornecedor entrem no sistema. Hoje `StockItem` e `stock_movements` não têm preço, IVA nem dados da encomenda. Esta é a parte 3 da divisão da importação: guardar o preço por unidade, o IVA e o local, o número e a data da encomenda, no item e no movimento. Os valores guardam-se como vêm no ficheiro. A verificação fica na história seguinte.

Como gestor,
Eu quero que a importação guarde o preço por unidade, o IVA e os dados da encomenda de cada item,
Para que o stock entre com o custo real de cada item e o hotel conheça o IVA pago.

## Critérios de aceite

### Cenário AC-1: Preço por unidade e IVA guardados
  Dado que o ficheiro "ProductHero.xml" tem a linha 1 com 50 Box, contagem informativa de 500 Unit e preço de 2,51 por Box
  Quando o gestor carrega o ficheiro
  Então o preço por unidade guardado é 0,2510
  E o IVA guardado é 23% com local "PT"

### Cenário AC-2: Local do IVA guardado e mostrado
  Dado que o ficheiro "Catering.json" tem IVA de 20% com local "FR"
  Quando o gestor carrega o ficheiro
  Então o sistema guarda e mostra o local "FR"
  E a linha 1 de 10000 Unit a 0,25 guarda o preço por unidade 0,2500

### Cenário AC-3: Preço do item segue a importação mais recente
  Dado que o item tem preço por unidade 0,2400 e IVA 20% de uma importação anterior
  Quando o gestor carrega um ficheiro com preço por unidade 0,2510 e IVA 23% para esse item
  Então o item passa a ter preço 0,2510 e IVA 23%
  E o movimento antigo mantém 0,2400 e 20%
  E o novo movimento guarda 0,2510 e 23%

### Cenário AC-4: Número e data da encomenda guardados
  Dado que o ficheiro "ProductHero.xml" tem número "OC56974" e data 2026-10-05
  Quando o gestor carrega o ficheiro
  Então a importação guarda o número "OC56974" e a data 2026-10-05
  E a data de cada movimento de stock é o momento do carregamento

### Cenário AC-5: Mesmo item duas vezes guarda o preço da última linha
  Dado que um ficheiro tem duas linhas do mesmo item, a primeira com 100 unidades a 0,2400 e a segunda com 50 unidades a 0,2510
  Quando o gestor carrega o ficheiro
  Então o item fica com o preço 0,2510 e o IVA da última linha
  E cada movimento guarda o seu próprio preço

## Critérios de aceite (checklist)

- [ ] AC-1: Preço por unidade 0,2510 e IVA 23% PT são guardados
- [ ] AC-2: Local do IVA "FR" é guardado e mostrado
- [ ] AC-3: Item guarda o preço e IVA mais recentes e cada movimento guarda os seus
- [ ] AC-4: Número e data da encomenda são guardados e o movimento usa a data do carregamento
- [ ] AC-5: Mesmo item duas vezes guarda o preço da última linha e um preço por movimento

## Decisões e porquê

- G6, preço por unidade = preço da linha ÷ unidades, sempre o mais recente: o consumo (S2) cobra por unidade. Os preços acompanham a inflação, por isso a importação nova atualiza o preço do item. Cada movimento guarda o seu preço para não perder o histórico.
- G7, aceita-se qualquer `TaxPercent`: o valor aceite é o que vem no ficheiro (20% FR no Catering, 23% PT no ProductHero). O local do IVA é guardado e mostrado. Uma tabela por país não está no enunciado.
- G11, `OrderDate` é só informativo: o movimento de stock acontece quando a mercadoria é carregada, por isso a data do movimento é a do carregamento.
- G20, o mesmo item repetido no ficheiro: as quantidades somam e o item fica com o preço da última linha, pela mesma regra do mais recente. Cada movimento guarda o seu preço.

## Notas

- Decisões da equipa G6, G7, G11 e G20 de `.agent/drafts/sprint-09-refinement.md` (utilizador BorjaTiago, 2026-12-12). Q-59 está respondida (2026-12-12), em `questions.md`. Não confirmada pelo professor: Q-10.
- Parte 3 da divisão de `story-importar-encomenda-preco-iva`.
- Depende de: `story-importar-encomenda-preco-iva` (leitura, item e vínculo) e `story-unidade-stock-importacao` (a unidade define o preço por unidade). Sprint 10, com o mesmo dono (Q-66), depois da `story-unidade-stock-importacao`.
- Esta história guarda os valores do ficheiro como estão. A verificação do IVA fica na `story-verificar-iva-importacao`, que depende desta.
- Documentos a mudar no mesmo PR (AGENTS.md, regra 11): `docs/database/` (preço e IVA no item e no movimento, número e data da encomenda), `docs/uml/`, `docs/stock-file-format.md`.
- Ator: "gestor" (ver nota da história `story-importar-encomenda-preco-iva`).

points_suggested: 5
reference: Realizar check-in com cartão magnético (5)
compared: equal
reasoning: Dados novos no item, no movimento e na importação (migração e mapeamento), com conversão de preço por caixa. Regra do preço mais recente e da última linha. Pouca GUI (mostrar o local).
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
