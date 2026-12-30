---
type: story
summary: Ver o meu ticket de estacionamento
parent: epic-parking
requirements: [RF-34]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-210
labels: [parking, api, client]
sprint: 11
---

# Título: Ver o meu ticket de estacionamento

Como cliente,
Eu quero ver o meu ticket de estacionamento no meu perfil,
Para que eu saiba o meu lugar, as datas e tenha o QR code.

## Critérios de aceite

### Cenário AC-1: Ver o ticket
  Dado que o cliente entrou com o cartão e a sua reserva tem um ticket de estacionamento
  Quando o cliente abre "Estacionamento" no menu lateral
  Então o ecrã mostra o lugar, as datas e o QR code do ticket

### Cenário AC-2: Sem ticket
  Dado que a reserva do cliente não tem ticket
  Quando o cliente abre "Estacionamento"
  Então o ecrã mostra "Sem lugar de estacionamento."
  E o sistema não fala com a API

### Cenário AC-3: Só o ticket da própria reserva
  Dado que existem tickets de outras reservas
  Quando o cliente abre "Estacionamento"
  Então o ecrã mostra só o ticket da reserva do cartão do cliente

### Cenário AC-4: Falha da API
  Dado que a API de estacionamento falha
  Quando o cliente abre "Estacionamento"
  Então o ecrã mostra uma mensagem a dizer que o ticket não está disponível agora
  E o resto do menu do cliente continua a funcionar

### Cenário AC-5: Ticket já inutilizável
  Dado que o ticket da reserva está inativo
  Quando o cliente abre "Estacionamento"
  Então o ecrã mostra o lugar e as datas com a indicação de que o ticket já não é válido
  E não mostra o QR code como utilizável

## Critérios de aceite (checklist)

- [ ] AC-1: O cliente vê o lugar, as datas e o QR code do seu ticket
- [ ] AC-2: Sem ticket, o ecrã mostra "Sem lugar de estacionamento."
- [ ] AC-3: O cliente vê só o ticket da sua reserva
- [ ] AC-4: Falha da API dá mensagem e o menu continua a funcionar
- [ ] AC-5: Ticket inativo mostra que já não é válido

## Notas
- Depends on story-parking-base and story-parking-post-ticket. Also needs the client side menu (H4Y-201). Statement v1.2, section 1. Decision P13 in `.agent/drafts/sprint-10-parking-grill.md` (team decision, not confirmed by the teacher).
- The statement says "o cliente vê o seu ticket no perfil". The client logs in with the card (Q-13), so the ticket is the one of the card reservation. The ticket ID comes from the reservation (RF-38).
- AC-5 is our reading: it is not in the statement. Ask the PO to keep or remove it.
- QR image depends on P12 and Q-72.

points_suggested: 3
reference: H4Y-201 client sidebar (5)
compared: smaller
reasoning: One read of one ticket and one screen in the client menu that H4Y-201 already built. States: ticket, none, failure, inactive. QR display is shared with post-ticket. Depends on H4Y-201 and post-ticket.
split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
