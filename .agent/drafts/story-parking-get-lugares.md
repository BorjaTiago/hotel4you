---
type: story
summary: Consultar lugares de estacionamento livres
parent: epic-parking
requirements: [RF-32]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-206
labels: [parking, api, receptionist]
sprint: 10
---

# Título: Consultar lugares de estacionamento livres

Como rececionista,
Eu quero ver os lugares de estacionamento livres para as datas da reserva no ecrã de criar reserva,
Para que eu escolha um lugar que ninguém mais tenha nessas datas.

## Critérios de aceite

### Cenário AC-1: Lista de lugares livres
  Dado que o rececionista está no ecrã de criar reserva com datas escolhidas
  Quando o rececionista marca "Quero lugar de estacionamento"
  Então o ecrã mostra o campo da matrícula
  E mostra a lista dos lugares livres para essas datas

### Cenário AC-2: Lugar ocupado por ticket ativo com datas em sobreposição
  Dado que existe um ticket ativo para o lugar 5 que se sobrepõe às datas da reserva
  Quando o ecrã mostra os lugares livres
  Então o lugar 5 não aparece na lista

### Cenário AC-3: Ticket inativo ou sem sobreposição não ocupa o lugar
  Dado que existe um ticket inativo para o lugar 3
  E existe um ticket ativo para o lugar 4 com datas que terminam antes do início da reserva
  Quando o ecrã mostra os lugares livres
  Então os lugares 3 e 4 aparecem na lista

### Cenário AC-4: Reserva que começa hoje
  Dado que a reserva começa hoje
  E a ocupação atual da garagem mostra o lugar 2 ocupado
  Quando o ecrã mostra os lugares livres
  Então o lugar 2 não aparece na lista

### Cenário AC-5: Garagem cheia
  Dado que todos os 10 lugares estão ocupados nas datas da reserva
  Quando o ecrã mostra os lugares livres
  Então a lista está vazia
  E o ecrã mostra uma mensagem a indicar que não há lugares livres

### Cenário AC-6: Falha da API
  Dado que a API de estacionamento falha
  Quando o rececionista marca "Quero lugar de estacionamento"
  Então o ecrã mostra uma mensagem a indicar que os lugares não estão disponíveis agora
  E o resto do ecrã de criar reserva continua a funcionar

### Cenário AC-7: Matrícula inválida
  Dado que o rececionista marcou "Quero lugar de estacionamento"
  Quando o campo da matrícula está vazio ou tem mais de 15 caracteres
  Então o ecrã recusa a matrícula com uma mensagem
  E uma matrícula com espaços nas pontas é aceite sem esses espaços e em maiúsculas

## Critérios de aceite (checklist)

- [ ] AC-1: Ao marcar o estacionamento, o ecrã mostra a matrícula e a lista de lugares livres
- [ ] AC-2: Lugar com ticket ativo em sobreposição de datas não aparece
- [ ] AC-3: Ticket inativo ou sem sobreposição não ocupa o lugar
- [ ] AC-4: Se a reserva começa hoje, a ocupação atual também conta
- [ ] AC-5: Sem lugares livres, a lista é vazia com mensagem
- [ ] AC-6: Falha da API dá mensagem e o ecrã continua a funcionar
- [ ] AC-7: A matrícula é obrigatória, sem espaços nas pontas, em maiúsculas, com 15 caracteres no máximo

## Notas
- Depends on story-parking-base. Statement v1.2, section 1. Decisions P3, P4, P6 (field only) in `.agent/drafts/sprint-10-parking-grill.md` (team decision, not confirmed by the teacher).
- P4: spots come from `GET api/park`. A taken spot is an active ticket from `GET api/ticket` that overlaps the dates. The API has 10 spots on floor -1.
- P6: plate is not stored. Foreign plates are accepted, so no national format check. Creating the ticket is in story-parking-post-ticket.
- Q-72 (open): the response format of `api/park` is not documented. Read it at the first real call.
- Tests use a fake API, never the real one (P16).

points_suggested: 5
reference: H4Y-202 card list (5)
compared: equal
reasoning: Logic (date overlap, active ticket, today rule), two API reads and GUI with plate validation. The API response format is unknown (Q-72). No storage, and the client from base is reused.
split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
