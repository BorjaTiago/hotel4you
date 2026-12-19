---
type: story
summary: Cobrar na reserva o consumo de produtos do stock usados num quarto
parent: epic-stock-management
requirements: [RF-29, RF-15, RF-06]
points: 8
points_suggested: 8
status: published
jira_key: H4Y-213
labels: [stock, billing, sprint-09-feedback]
sprint: 10
---

# Título: Cobrar na reserva o consumo de produtos do stock usados num quarto

## Contexto

O professor pediu (feedback F2) que o consumo de produtos fique na conta do cliente. Hoje o movimento de stock "uso" só baixa o saldo. A tabela `stock_movements` não tem ligação a uma reserva, por isso o consumo nunca chega à conta.

Como rececionista,
Eu quero registar o uso de um produto do stock para um quarto com check-in efetuado,
Para que o consumo seja cobrado na reserva desse quarto.

## Critérios de aceite

### Cenário AC-1: Uso de produto cobrado na reserva
  Dado que o quarto tem uma reserva com check-in efetuado
  E o produto tem preço unitário e IVA guardados
  E o produto tem stock suficiente
  Quando o rececionista regista o uso de 2 unidades do produto para esse quarto
  Então o saldo do produto baixa 2 unidades
  E a reserva do quarto fica com uma linha de consumo com a quantidade, o preço unitário, a percentagem de IVA e o valor do IVA
  E o total da reserva aumenta o valor das 2 unidades mais o IVA

### Cenário AC-2: Preço sem margem
  Dado que o produto foi comprado a um preço unitário e a uma percentagem de IVA
  Quando o rececionista regista o uso do produto para um quarto com check-in efetuado
  Então o preço cobrado é o preço unitário de compra mais o IVA do produto
  E o sistema não soma nenhuma margem

### Cenário AC-3: Quarto sem reserva com check-in
  Dado que o quarto não tem nenhuma reserva com check-in efetuado
  Quando o rececionista tenta registar o uso de um produto para esse quarto
  Então o sistema recusa a operação
  E mostra uma mensagem a indicar que o quarto não tem uma reserva com check-in
  E o saldo do produto não muda

### Cenário AC-4: Produto sem preço ou IVA
  Dado que o produto não tem preço unitário ou percentagem de IVA guardados
  Quando o rececionista tenta registar o uso do produto para um quarto
  Então o sistema recusa a operação
  E mostra uma mensagem a indicar que falta o preço ou o IVA do produto
  E o saldo do produto e o total da reserva não mudam

### Cenário AC-5: Stock insuficiente
  Dado que o produto tem 1 unidade em stock
  Quando o rececionista tenta registar o uso de 2 unidades para um quarto
  Então o sistema recusa a operação
  E o saldo do produto e o total da reserva não mudam

### Cenário AC-6: Uso sem quarto continua sem cobrança
  Dado que o rececionista regista um uso de stock que não é para um quarto
  Quando o sistema guarda o movimento
  Então o saldo baixa como hoje
  E nenhuma reserva é cobrada

## Critérios de aceite (checklist)

- [ ] AC-1: O uso para um quarto com check-in baixa o stock e acrescenta uma linha de consumo com IVA ao total da reserva.
- [ ] AC-2: O preço cobrado é o preço unitário de compra mais o IVA, sem margem.
- [ ] AC-3: Quarto sem reserva com check-in recusa o uso e o saldo não muda.
- [ ] AC-4: Produto sem preço ou IVA recusa o uso, com mensagem.
- [ ] AC-5: Stock insuficiente recusa o uso e nada muda.
- [ ] AC-6: Um uso sem quarto baixa o saldo e não cobra nenhuma reserva.

## Notas

- Candidata S2 de `.agent/drafts/sprint-09-refinement.md` (feedback F2, decisão G13). Decisão da equipa (BorjaTiago, 2026-12-19), não confirmada pelo professor.
- Dependência: H4Y-197 (`story-guardar-preco-iva-encomenda`), que guarda o preço unitário e o IVA no item. Mesmo dono da importação (Q-70 e Q-66).
- Facto do código: `stock_movements` não tem ligação a uma reserva. A ligação do consumo à reserva exige mudança de dados; o desenho fica para as sub-tarefas e para `docs/database` e `docs/uml` no mesmo PR (AGENTS.md regra 11).
- O ator desta história (rececionista) segue RF-15 e RF-29 ("pessoal do hotel ou gestores"). A equipa confirma no refinamento se o gestor também usa o ecrã.
- Só os produtos mostram IVA na conta (G14). Esta história guarda a percentagem e o valor do IVA para a história `story-conta-check-out`.

- points_suggested: 8
- reference: Extras após check-in, H4Y-200 (8)
- compared: equal
- reasoning: Muda dados (ligação do movimento à reserva, migração, docs/database e docs/uml), linha de consumo com IVA, 6 cenários e recusas. Depende de H4Y-197. Perto do limite de 8.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
