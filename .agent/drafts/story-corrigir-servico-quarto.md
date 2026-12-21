---
type: story
summary: Corrigir a cobrança do pedido de serviço de quarto
parent: epic-extra-services-pricing
requirements: [RF-15, RF-07, RF-09]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-214
labels: [room-service, pricing, sprint-09-feedback]
sprint: 10
---

# Título: Corrigir a cobrança do pedido de serviço de quarto

## Contexto

O professor pediu (feedback F7) que o pedido de serviço de quarto funcione na demonstração. No código, `JdbcReservationExtrasRepository.includedOnly` filtra `used_at IS NULL` (cerca da linha 85), por isso um serviço pedido depois do check-in nunca chega ao preço. Bebidas e Lavandaria estão no catálogo como `ROOM_EXTRA` e não como `PAID_SERVICE`. Um preço nulo no catálogo perde a cobrança em silêncio.

Como rececionista,
Eu quero que um serviço de quarto pedido depois do check-in entre no total da reserva,
Para que o hotel cobre o serviço e o cliente veja o valor certo.

## Critérios de aceite

### Cenário AC-1: Serviço de quarto cobrado uma vez
  Dado que a reserva tem check-in efetuado
  E a reserva tem 3 noites
  E o serviço "Bebidas" tem preço definido no catálogo
  Quando o rececionista regista o serviço de quarto "Bebidas" para a reserva
  Então o total da reserva aumenta o preço do serviço uma única vez, não por noite
  E o serviço aparece na lista de extras da reserva

### Cenário AC-2: Serviço de lavandaria cobrado
  Dado que a reserva tem check-in efetuado
  E o serviço "Lavandaria" tem preço definido no catálogo
  Quando o rececionista regista o serviço de quarto "Lavandaria"
  Então o total da reserva aumenta o preço do serviço uma única vez

### Cenário AC-3: Serviço sem preço no catálogo
  Dado que a reserva tem check-in efetuado
  E o serviço escolhido não tem preço definido no catálogo
  Quando o rececionista tenta registar o serviço de quarto
  Então o sistema recusa a operação
  E mostra uma mensagem a indicar que falta o preço do serviço
  E o total da reserva não muda

### Cenário AC-4: Reserva sem check-in
  Dado que a reserva não tem check-in efetuado
  Quando o rececionista tenta registar um serviço de quarto
  Então o sistema recusa a operação
  E o total da reserva não muda

### Cenário AC-5: Total igual em todos os ecrãs
  Dado que o rececionista registou um serviço de quarto numa reserva com check-in
  Quando abre a lista de reservas e os extras da reserva
  Então os dois ecrãs mostram o mesmo total, com o serviço incluído

## Critérios de aceite (checklist)

- [ ] AC-1: O serviço de quarto depois do check-in entra no total uma única vez, não por noite.
- [ ] AC-2: A lavandaria também é cobrada uma única vez.
- [ ] AC-3: Serviço sem preço no catálogo é recusado com mensagem e o total não muda.
- [ ] AC-4: Reserva sem check-in recusa o serviço de quarto.
- [ ] AC-5: A lista de reservas e os extras mostram o mesmo total.

## Notas

- Candidata S3 de `.agent/drafts/sprint-09-refinement.md` (feedback F7). Decisão D2: o serviço de quarto depois do check-in é cobrado uma só vez. Decisão da equipa (BorjaTiago, 2026-12-19), não confirmada pelo professor.
- Ponto aberto O3: confirmar com o professor o que falhou na demonstração. Os AC partem do que se lê no código (filtro `used_at IS NULL`, tipos `ROOM_EXTRA`, preço nulo sem erro). Se o professor disser outra coisa, esta história muda.
- Relação com H4Y-200 (`story-extras-apos-check-in`): a cobrança única depois do check-in já é a regra dessa história. Esta história corrige o pedido de serviço de quarto, que não chega ao preço.
- Sem dependências. Candidata ao sprint 10.

- points_suggested: 3
- reference: Filtrar importações por fornecedor, H4Y-203 (2)
- compared: larger
- reasoning: Correção de cobrança no repositório e no cálculo do total, com validação de preço nulo e dois ecrãs. Sem dados novos. Risco pequeno: ponto aberto O3 (o que falhou na demonstração).
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
