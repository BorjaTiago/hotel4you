---
type: story
summary: Pedir sugestão ou reclamação ao cliente depois da confirmação da conta no check-out
parent: epic-guest-support
requirements: [RF-27, RF-14]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-217
labels: [check-out, feedback, sprint-09-feedback]
sprint: 11
---

# Título: Pedir sugestão ou reclamação ao cliente depois da confirmação da conta no check-out

## Contexto

O professor pediu (feedback F9) que, no check-out, o hotel peça ao cliente uma sugestão ou uma reclamação. A conta do check-out é a história `story-conta-check-out`. O formulário de feedback vem de `story-cliente-registar-feedback`.

Como rececionista,
Eu quero que, depois de confirmar a conta no check-out, o sistema mostre um segundo diálogo para registar uma sugestão ou uma reclamação,
Para que a opinião do cliente fique guardada na reserva antes de ele sair.

## Critérios de aceite

### Cenário AC-1: Segundo diálogo depois da conta
  Dado que o rececionista confirmou a conta no check-out
  Quando o check-out fica concluído
  Então o sistema mostra o diálogo de sugestão ou reclamação
  E o diálogo usa o mesmo formulário do cliente

### Cenário AC-2: Guardar o feedback
  Dado que o diálogo de feedback está aberto
  Quando o rececionista escolhe o tipo, escreve o texto e guarda
  Então o sistema guarda o feedback ligado à reserva
  E o feedback aparece na lista do gestor

### Cenário AC-3: Saltar o feedback
  Dado que o diálogo de feedback está aberto
  Quando o rececionista salta o diálogo
  Então o check-out continua concluído
  E o sistema não guarda nenhum feedback

### Cenário AC-4: Texto vazio
  Dado que o diálogo de feedback está aberto
  Quando o rececionista tenta guardar sem texto
  Então o sistema recusa a operação
  E mostra uma mensagem a indicar que o texto é obrigatório
  E o check-out continua concluído

### Cenário AC-5: Conta cancelada
  Dado que o rececionista cancelou o diálogo da conta
  Quando o check-out não é concluído
  Então o sistema não mostra o diálogo de feedback
  E a reserva continua com check-in efetuado

## Critérios de aceite (checklist)

- [ ] AC-1: Depois da conta confirmada, o sistema mostra o diálogo de feedback com o formulário do cliente.
- [ ] AC-2: Guardar cria o feedback ligado à reserva.
- [ ] AC-3: Saltar não guarda nada e o check-out continua concluído.
- [ ] AC-4: Texto vazio é recusado e o check-out continua concluído.
- [ ] AC-5: Conta cancelada não mostra o diálogo de feedback.

## Notas

- Candidata S7 de `.agent/drafts/sprint-09-refinement.md` (feedback F9, decisão D4). Decisão da equipa (BorjaTiago, 2026-12-19), não confirmada pelo professor.
- Dependências: `story-conta-check-out` (S5) e `story-cliente-registar-feedback` (S6b). As duas ficam no sprint 10 com o mesmo dono de S2 e S5 (Q-70). Esta história deve ir para um sprint depois delas (regra de dependência), a não ser que a equipa decida outra coisa. Ponto para o refinamento.
- O cartão já está desativado quando o diálogo abre; o rececionista escreve em nome do cliente.

- points_suggested: 3
- reference: Registar um cliente (3)
- compared: equal
- reasoning: Reutiliza o formulário de S6b e a gravação. O trabalho novo é o segundo diálogo no fluxo do check-out, com saltar e texto vazio. Uma camada de GUI e pouca lógica.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
