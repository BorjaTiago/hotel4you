---
type: story
summary: Apagar o ticket ao apagar a reserva
parent: epic-parking
requirements: [RF-35, RF-22]
points: 2
points_suggested: 2
status: published
jira_key: H4Y-209
labels: [parking, api, manager]
sprint: 11
---

# Título: Apagar o ticket ao apagar a reserva

Como gestor,
Eu quero que o ticket de estacionamento seja apagado quando apago uma reserva,
Para que o lugar fique livre e não fiquem tickets de reservas que já não existem.

## Critérios de aceite

### Cenário AC-1: Apagar reserva com ticket
  Dado que a reserva tem um ticket de estacionamento e ainda não tem check-in
  Quando o gestor apaga a reserva
  Então o sistema apaga o ticket na API
  E a reserva é apagada

### Cenário AC-2: Apagar reserva sem ticket
  Dado que a reserva não tem ticket
  Quando o gestor apaga a reserva
  Então o sistema não fala com a API de estacionamento
  E a reserva é apagada como antes

### Cenário AC-3: Falha da API
  Dado que a API de estacionamento falha ao apagar o ticket
  Quando o gestor apaga a reserva
  Então a reserva é apagada na mesma
  E o gestor vê um aviso a dizer que o ticket não foi apagado

### Cenário AC-4: Reserva com check-in não é apagada
  Dado que a reserva já tem check-in
  Quando o gestor tenta apagar a reserva
  Então o sistema recusa
  E o ticket não é apagado

### Cenário AC-5: Utilizador sem permissão
  Dado que o utilizador não é gestor
  Quando o utilizador tenta apagar a reserva
  Então o sistema recusa
  E o ticket não é apagado

## Critérios de aceite (checklist)

- [ ] AC-1: Apagar a reserva apaga o ticket na API
- [ ] AC-2: Reserva sem ticket não chama a API
- [ ] AC-3: Se a API falha, a reserva é apagada e há aviso
- [ ] AC-4: Reserva com check-in não é apagada e o ticket fica
- [ ] AC-5: Quem não é gestor não apaga e o ticket fica

## Notas
- Depends on story-parking-base and story-parking-post-ticket. Statement v1.2, section 1. Decision P11 in `.agent/drafts/sprint-10-parking-grill.md` (team decision, not confirmed by the teacher).
- Delete stays only for the manager and only before check-in (RF-22, Q-05). The API call uses the ticket ID saved in the reservation (RF-38).
- Tests use a fake API (P16).

points_suggested: 2
reference: H4Y-203 filter (2)
compared: equal
reasoning: One DELETE call added to the existing delete flow. The permission and check-in rules already exist. One simple failure rule (warn, delete anyway).
split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
