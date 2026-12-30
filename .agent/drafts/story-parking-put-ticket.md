---
type: story
summary: Tornar o ticket inutilizável no cancelamento e no check-out
parent: epic-parking
requirements: [RF-36, RF-12, RF-14]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-208
labels: [parking, api, receptionist]
sprint: 11
---

# Título: Tornar o ticket inutilizável no cancelamento e no check-out

Como rececionista,
Eu quero que o ticket de estacionamento fique inutilizável quando cancelo uma reserva ou faço o check-out,
Para que o lugar fique livre e o ticket antigo não possa ser usado.

## Critérios de aceite

### Cenário AC-1: Cancelar reserva com ticket
  Dado que a reserva tem um ticket de estacionamento ativo
  Quando o rececionista cancela a reserva
  Então o sistema lê o ticket na API
  E atualiza o ticket com os mesmos dados e o estado inativo
  E a reserva fica cancelada

### Cenário AC-2: Check-out com ticket
  Dado que a reserva tem um ticket de estacionamento ativo
  Quando o rececionista faz o check-out
  Então o ticket fica inativo na API com os mesmos dados
  E o check-out fica feito

### Cenário AC-3: Reserva sem ticket
  Dado que a reserva não tem ticket
  Quando o rececionista cancela a reserva ou faz o check-out
  Então o sistema não fala com a API de estacionamento
  E a ação termina como antes

### Cenário AC-4: Falha da API
  Dado que a API de estacionamento falha
  Quando o rececionista cancela a reserva ou faz o check-out
  Então o cancelamento ou o check-out fica feito na mesma
  E o rececionista vê um aviso a dizer que o ticket não ficou inutilizável

### Cenário AC-5: Ticket já inativo
  Dado que o ticket da reserva já está inativo na API
  Quando o rececionista faz o check-out
  Então o check-out fica feito sem erro

### Cenário AC-6: Dados do ticket mantidos
  Dado que o ticket tem lugar, matrícula e datas na API
  Quando o sistema o torna inutilizável
  Então só o estado ativo muda
  E o lugar, a matrícula e as datas ficam iguais

## Critérios de aceite (checklist)

- [ ] AC-1: Cancelar lê o ticket e fá-lo inativo com os mesmos dados
- [ ] AC-2: O check-out faz o ticket ficar inativo
- [ ] AC-3: Reserva sem ticket não chama a API
- [ ] AC-4: Se a API falha, a ação local fica feita e há aviso
- [ ] AC-5: Ticket já inativo não dá erro
- [ ] AC-6: Só o estado ativo muda; lugar, matrícula e datas ficam iguais

## Notas
- Depends on story-parking-base and story-parking-post-ticket. Statement v1.2, section 1. Decision P11 in `.agent/drafts/sprint-10-parking-grill.md` (team decision, not confirmed by the teacher).
- P11: GET first, then PUT with all fields (the API needs all fields on PUT) and Active=false. The local action never stops because of the API.
- The check-out part touches the same flow as story-conta-check-out. Merge order to decide in sprint organisation.
- Cancel is not allowed after check-in (Q-40). Existing rule, unchanged.
- Tests use a fake API (P16).

points_suggested: 3
reference: Registar um cliente (3)
compared: equal
reasoning: Some logic: GET then PUT with all fields and Active=false, hooked into two existing flows (cancel, check-out). No new screen. Failure never stops the local action. Check-out merge order with story-conta-check-out is a small risk.
split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
