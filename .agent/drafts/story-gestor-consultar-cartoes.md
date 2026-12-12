---
type: story
summary: Consultar todos os cartões
parent: epic-magnetic-card-access
requirements: [RF-16, RF-20, RF-23]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-202
labels: [manager, card]
sprint: 09
---

# Título: Consultar todos os cartões

## Contexto

O professor pediu (feedback F3) que o gestor veja os cartões de toda a gente. Hoje só existe a lista de cartões mestres (`MasterCardController`) e a lista de locais de um cartão (`CardPlaces`). `CardRepository` não tem `findAll`. No domínio, `CardType` tem `CLIENT` e `MASTER`, e `MagneticCard` tem `isActive()` e `isBlocked()` (`blockedAt`).

Como gestor,
Eu quero ver a lista de todos os cartões, de clientes e mestres,
Para que eu saiba o número, o tipo, o dono, o quarto e o estado de cada cartão.

## Critérios de aceite

### Cenário AC-1: Lista de todos os cartões
  Dado que existem cartões de cliente e cartões mestres
  Quando o gestor abre a lista de cartões
  Então o sistema mostra todos os cartões
  E cada linha mostra o número, o tipo (cliente ou mestre), a reserva e o cliente (ou o gestor), o quarto e o estado

### Cenário AC-2: Estado do cartão
  Dado que existem um cartão ativo, um bloqueado e um desativado
  Quando o gestor abre a lista de cartões
  Então cada cartão mostra o seu estado: "Ativo", "Bloqueado" ou "Desativado"
  E o cartão de cliente depois do check-out aparece como "Desativado"

### Cenário AC-3: Cartão mestre sem reserva nem quarto
  Dado que existe um cartão mestre de um gestor
  Quando o gestor abre a lista de cartões
  Então a linha desse cartão mostra o gestor como dono
  E os campos de reserva e quarto aparecem vazios

### Cenário AC-4: Não existem cartões
  Dado que não existe nenhum cartão
  Quando o gestor abre a lista de cartões
  Então o sistema mostra uma lista vazia com uma mensagem a indicar que não existem cartões

### Cenário AC-5: Utilizador sem permissão
  Dado que o utilizador não é gestor
  Quando o utilizador tenta abrir a lista de cartões
  Então o sistema recusa o acesso
  E não mostra nenhum cartão

### Cenário AC-6: Filtrar por tipo de cartão
  Dado que existem cartões de cliente e cartões mestres
  Quando o gestor escolhe o filtro de tipo "Cliente"
  Então a lista mostra só os cartões de cliente
  E com o tipo "Mestre" mostra só os cartões mestres
  E com o tipo "Todos" mostra todos os cartões

### Cenário AC-7: Ver os locais de um cartão com duplo clique
  Dado que o gestor vê a lista de cartões
  Quando o gestor faz duplo clique num cartão
  Então o sistema abre os locais desse cartão, no ecrã de locais de cartão que já existe

## Critérios de aceite (checklist)

- [ ] AC-1: A lista mostra todos os cartões com número, tipo, reserva/cliente ou gestor, quarto e estado
- [ ] AC-2: O estado aparece como "Ativo", "Bloqueado" ou "Desativado"
- [ ] AC-3: Cartão mestre mostra o gestor e deixa reserva e quarto vazios
- [ ] AC-4: Sem cartões, a lista é vazia com mensagem
- [ ] AC-5: Quem não é gestor não acede à lista
- [ ] AC-6: O filtro por tipo (Cliente, Mestre, Todos) mostra os cartões desse tipo
- [ ] AC-7: Duplo clique num cartão abre os locais desse cartão (ecrã existente)

## Decisões e porquê

- G17, três estados "Ativo", "Bloqueado" e "Desativado" sem coluna nova: o domínio já tem `isActive()` e `blockedAt`. "Desativado" é o cartão de cliente depois do check-out. O filtro por tipo e o duplo clique reutilizam o ecrã `CardPlaces` que já existe. É um pedido do professor: ver os cartões de toda a gente.

## Notas
- Candidata S8 do sprint 09 (`.agent/drafts/sprint-09-refinement.md`, feedback F3). Sem dependências.
- Hoje só existe a lista de cartões mestres e a lista de locais de um cartão; não há lista de todos os cartões. Código existente: `CardType` tem `CLIENT` e `MASTER`; `MagneticCard` tem `isActive()` e `isBlocked()` (`blockedAt`). Estados confirmados (G17, 2026-12-12): "Ativo" = `isActive()`; "Bloqueado" = `blockedAt` preenchido; "Desativado" = cartão de cliente depois do check-out (RF-16, Q-30). Decisão da equipa, não confirmada pelo professor.
- Só o gestor acede (permissão `MANAGE_CARDS`, só do gestor).
- O duplo clique (AC-7) reutiliza o ecrã `CardPlaces` existente (RF-20).

points_suggested: 5
reference: Consultar os locais de um cartão (3)
compared: larger
reasoning: Nova lista de todos os cartões com dados de reserva, cliente e quarto, estado derivado (Ativo, Bloqueado, Desativado), filtro por tipo e navegação para o ecrã existente. Cartão mestre sem reserva é caso especial. Mais partes que a lista de locais.
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer update after grill-me, Claude Code (claude-sonnet-5-5), 2026-12-12; refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
