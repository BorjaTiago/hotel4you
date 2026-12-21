---
type: story
summary: Consultar todos os tickets de estacionamento
parent: epic-parking
requirements: [RF-37]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-211
labels: [parking, api, receptionist, manager]
sprint: 10
---

# Título: Consultar todos os tickets de estacionamento

Como rececionista,
Eu quero ver todos os tickets de estacionamento num ecrã "Estacionamento",
Para que eu saiba que lugares estão ocupados e por quem.

## Critérios de aceite

### Cenário AC-1: Lista de todos os tickets
  Dado que existem tickets de estacionamento na API
  Quando o rececionista abre o ecrã "Estacionamento"
  Então o ecrã mostra todos os tickets
  E cada linha mostra o lugar, a matrícula, as datas e se está ativo

### Cenário AC-2: Filtrar só os ativos
  Dado que existem tickets ativos e inativos
  Quando o rececionista marca o filtro "só ativos"
  Então a lista mostra só os tickets ativos
  E sem o filtro mostra todos

### Cenário AC-3: Não existem tickets
  Dado que a API não tem tickets
  Quando o rececionista abre o ecrã "Estacionamento"
  Então o ecrã mostra uma lista vazia com uma mensagem a indicar que não há tickets

### Cenário AC-4: Falha da API
  Dado que a API de estacionamento falha
  Quando o rececionista abre o ecrã "Estacionamento"
  Então o ecrã mostra uma mensagem a dizer que os tickets não estão disponíveis agora
  E o resto da aplicação continua a funcionar

### Cenário AC-5: Utilizador sem permissão
  Dado que o utilizador é funcionário do restaurante ou cliente
  Quando o utilizador tenta abrir o ecrã "Estacionamento"
  Então o sistema recusa o acesso
  E não mostra nenhum ticket

### Cenário AC-6: O gestor também acede
  Dado que o utilizador é gestor
  Quando o gestor abre o ecrã "Estacionamento"
  Então o ecrã mostra os mesmos tickets e o mesmo filtro

## Critérios de aceite (checklist)

- [ ] AC-1: O ecrã mostra todos os tickets com lugar, matrícula, datas e estado
- [ ] AC-2: O filtro "só ativos" mostra só os tickets ativos
- [ ] AC-3: Sem tickets, a lista é vazia com mensagem
- [ ] AC-4: Falha da API dá mensagem e a aplicação continua a funcionar
- [ ] AC-5: Funcionário do restaurante e cliente não acedem
- [ ] AC-6: O gestor acede ao mesmo ecrã

## Notas
- Depends on story-parking-base. Statement v1.2, section 1 ("gestores e funcionários consultam todos os tickets"). Decision P14 in `.agent/drafts/sprint-10-parking-grill.md` (team decision, not confirmed by the teacher).
- P14: new permission VIEW_PARKING for manager and receptionist. Restaurant staff has no access.
- Actor: two actors use the screen (receptionist and manager). The story uses the receptionist, and AC-6 covers the manager. Refiner: decide to keep one story or split by actor (story-format rule: one actor per story).
- Plate and dates are read from the API on demand. They are not stored (RF-38, P6).
- Tests use a fake API (P16).

points_suggested: 3
reference: H4Y-203 filter (2)
compared: larger
reasoning: One list screen with an active filter, plus a new permission VIEW_PARKING for two roles. A bit more than a plain filter, but less than the card list (5) because no local data is joined. Actor split (receptionist and manager) is open for the refiner.
split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
