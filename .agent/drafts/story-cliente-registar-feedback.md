---
type: story
summary: Cliente regista sugestões e reclamações da reserva do seu cartão
parent: epic-guest-support
requirements: [RF-27, RF-01]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-216
labels: [client, feedback, sprint-09-feedback]
sprint: 10
---

# Título: Cliente regista sugestões e reclamações da reserva do seu cartão

## Contexto

O professor pediu (feedback F8 e F10) que o cliente registe sugestões e reclamações. Hoje a permissão `REGISTER_FEEDBACK` é só da receção e do gestor. A tabela de feedback só liga uma reserva a uma reclamação (v23). H4Y-201 já dá ao cliente o menu lateral com a lista de feedback da reserva do cartão, só de leitura.

Como cliente com sessão iniciada com o cartão,
Eu quero criar uma sugestão ou uma reclamação ligada à minha reserva,
Para que o hotel saiba a minha opinião durante a estadia.

## Critérios de aceite

### Cenário AC-1: Criar uma reclamação
  Dado que o cliente iniciou sessão com o cartão
  Quando o cliente escolhe o tipo "Reclamação", escreve um texto e guarda
  Então o sistema guarda a reclamação ligada à reserva do cartão
  E a reclamação aparece na lista do cliente

### Cenário AC-2: Criar uma sugestão
  Dado que o cliente iniciou sessão com o cartão
  Quando o cliente escolhe o tipo "Sugestão", escreve um texto e guarda
  Então o sistema guarda a sugestão ligada à reserva do cartão
  E a sugestão aparece na lista do cliente

### Cenário AC-3: Texto vazio
  Dado que o cliente abriu o formulário
  Quando o cliente tenta guardar sem texto, ou só com espaços
  Então o sistema recusa a operação
  E mostra uma mensagem a indicar que o texto é obrigatório
  E não guarda nada

### Cenário AC-4: Só o próprio feedback
  Dado que a reserva do cartão tem feedback criado pelo cliente e pela receção
  Quando o cliente abre a lista
  Então o cliente vê o feedback dessa reserva
  E não vê o feedback de outras reservas

### Cenário AC-5: O gestor recebe o feedback
  Dado que o cliente guardou uma sugestão ou uma reclamação
  Quando o gestor abre a lista de sugestões e reclamações
  Então o feedback do cliente aparece ligado à reserva

### Cenário AC-6: Cartão desativado
  Dado que a reserva tem check-out efetuado e o cartão está desativado
  Quando o cliente tenta iniciar sessão com o cartão
  Então o sistema recusa o acesso
  E o cliente não consegue criar feedback

## Critérios de aceite (checklist)

- [ ] AC-1: O cliente cria uma reclamação ligada à reserva do cartão e vê-a na lista.
- [ ] AC-2: O cliente cria uma sugestão ligada à reserva do cartão e vê-a na lista.
- [ ] AC-3: Texto vazio ou só com espaços é recusado com mensagem e nada é guardado.
- [ ] AC-4: O cliente vê só o feedback da reserva do seu cartão.
- [ ] AC-5: O gestor vê o feedback do cliente ligado à reserva.
- [ ] AC-6: Um cartão desativado não inicia sessão nem cria feedback.

## Notas

- Candidata S6b de `.agent/drafts/sprint-09-refinement.md` (feedback F8 e F10). Decisões D4 e Q-65 (a sugestão também liga à reserva; muda a regra do v23, "reserva só numa reclamação"). Decisão da equipa (BorjaTiago, 2026-12-19), não confirmada pelo professor.
- Dependência: H4Y-201 (`story-cliente-menu-lateral-feedback`), o menu lateral e a lista. Já está feito no código principal.
- Os tipos de feedback são os que já existem no sistema (sugestão e reclamação).
- O mesmo formulário é reutilizado em `story-feedback-apos-check-out`.

- points_suggested: 5
- reference: Menu lateral do cliente, H4Y-201 (5)
- compared: equal
- reasoning: Nova permissão do cliente, formulário, validação e guardar. Muda a regra do v23 (sugestão liga à reserva), por isso toca nos dados e nos docs. A lista e o menu já existem.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
