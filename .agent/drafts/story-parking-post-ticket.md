---
type: story
summary: Pedir lugar de estacionamento ao criar a reserva
parent: epic-parking
requirements: [RF-31, RF-33, RF-38]
points: 8
points_suggested: 8
status: published
jira_key: H4Y-207
labels: [parking, api, receptionist, billing]
sprint: 10
---

# Título: Pedir lugar de estacionamento ao criar a reserva

Como rececionista,
Eu quero criar o ticket de estacionamento quando crio a reserva, ou mais tarde na lista de reservas,
Para que o cliente tenha o seu lugar, o QR code e o preço do estacionamento na conta.

## Critérios de aceite

### Cenário AC-1: Reserva criada com lugar
  Dado que o rececionista escolheu um lugar livre e uma matrícula válida
  Quando o rececionista cria a reserva
  Então a reserva é criada
  E o sistema cria o ticket na API para as datas da reserva
  E a reserva guarda só o ID do ticket

### Cenário AC-2: Diálogo com o lugar e o QR code
  Dado que a reserva foi criada com um ticket
  Quando o ticket é aceite pela API
  Então um diálogo mostra o lugar, o ID do ticket e o QR code

### Cenário AC-3: Falha da API ao criar
  Dado que a API de estacionamento falha ao criar o ticket
  Quando o rececionista cria a reserva com lugar
  Então a reserva é criada na mesma
  E o rececionista vê uma mensagem a dizer que o lugar falhou e que deve tentar mais tarde
  E a reserva fica sem ticket

### Cenário AC-4: Ticket sem ID não é válido
  Dado que a API responde sem devolver o ID do ticket
  Quando o rececionista cria a reserva com lugar
  Então o sistema trata o ticket como falhado
  E a reserva fica sem ticket e o rececionista vê a mensagem de falha

### Cenário AC-5: Pedir o lugar mais tarde
  Dado que existe uma reserva em estado "Reservada" ou "Check-in efetuado" sem ticket
  Quando o rececionista usa o botão "Pedir lugar de estacionamento" na lista de reservas e escolhe a matrícula e o lugar
  Então o sistema cria o ticket para toda a estadia da reserva
  E mostra o diálogo com o lugar, o ID e o QR code

### Cenário AC-6: Botão só para reservas sem ticket
  Dado que uma reserva já tem ticket, ou está cancelada ou com check-out feito
  Quando o rececionista vê a lista de reservas
  Então a reserva não tem o botão "Pedir lugar de estacionamento"

### Cenário AC-7: Preço por noite no total e na conta
  Dado que a reserva tem lugar de estacionamento para 3 noites
  Quando o sistema calcula o total da reserva e a conta do check-out
  Então a conta mostra a linha "Estacionamento: 3 noites × preço" sem IVA
  E o total inclui o estacionamento

### Cenário AC-8: Reserva sem lugar não paga estacionamento
  Dado que a reserva não tem ticket
  Quando o sistema calcula o total e a conta
  Então não há linha de estacionamento

## Critérios de aceite (checklist)

- [ ] AC-1: A reserva é criada com o ticket e guarda só o ID
- [ ] AC-2: O diálogo mostra o lugar, o ID do ticket e o QR code
- [ ] AC-3: Se a API falha, a reserva é criada e há mensagem para tentar mais tarde
- [ ] AC-4: Resposta sem ID de ticket conta como falha
- [ ] AC-5: O botão "Pedir lugar de estacionamento" cria o ticket para toda a estadia
- [ ] AC-6: O botão só aparece em reservas ativas sem ticket
- [ ] AC-7: Total e conta mostram "Estacionamento: N noites × preço" sem IVA
- [ ] AC-8: Reserva sem ticket não tem linha de estacionamento

## Notas
- Depends on story-parking-base and story-parking-get-lugares. Statement v1.2, section 1. Decisions P8, P9, P10, P12, P15 in `.agent/drafts/sprint-10-parking-grill.md` (team decision, not confirmed by the teacher).
- P8: the reservation is ALWAYS created. The external API never stops the reservation flow.
- P10: a spot asked later covers the whole reservation, and the charge is the whole stay. Open fact: the API may refuse a StartDate in the past (Q-72). If it refuses, the user sees the failure message (AC-3 rule).
- P12: the QR format is unknown (Q-72). If it comes as text, an image needs a new library (ZXing): ask before adding a dependency (RNF-11, `docs/libraries.md`).
- P15: no VAT on parking (G14). The bill line joins story-conta-check-out. The charge appears only when the reservation has a ticket. AC-7 needs that story for the bill part; ask the refiner if the bill part must be a sub-task there.
- P6: the plate is not stored.

points_suggested: 8
reference: H4Y-200 extras after check-in (8)
compared: equal
reasoning: Many parts: ticket POST on create and later by button, dialog with QR code, ID storage, bill and total charge, failure paths. Unknowns: QR format (maybe a new library) and past StartDate (Q-72). First write call to the external API.
split_needed: no (a cut is possible if the team wants it: the bill and total line AC-7 and AC-8 as a separate story or sub-task)

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
