---
type: story
summary: Repaginar o aspeto visual da interface
parent: H4Y-11
requirements: [RNF-04, RNF-06]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-187
labels: [gui, 1st-delivery]
sprint: Sprint 7
---

# Título: Repaginar o aspeto visual da interface

Como rececionista,
Eu quero uma interface com um aspeto claro e igual em todos os ecrãs,
Para que eu encontre as ações e perceba as mensagens sem ajuda.

## Critérios de aceite

### Cenário AC-1: Todos os ecrãs têm o mesmo aspeto
  Dado que a aplicação está aberta
  Quando o rececionista abre qualquer ecrã do menu
  Então o ecrã usa o estilo partilhado da aplicação
  E as cores, as letras, os botões e as tabelas são iguais aos dos outros ecrãs

### Cenário AC-2: A mensagem de erro destaca-se
  Dado que o rececionista está num formulário
  Quando grava dados inválidos
  Então a aplicação mostra uma mensagem de erro
  E a mensagem de erro tem um aspeto diferente da mensagem de sucesso

### Cenário AC-3: As funções continuam iguais
  Dado que o novo aspeto está aplicado
  Quando a equipa corre todos os testes da aplicação
  Então todos os testes passam
  E nenhum ecrã perde campos, botões ou funções

## Critérios de aceite (checklist)

- [ ] AC-1: Todos os ecrãs usam o mesmo estilo partilhado.
- [ ] AC-2: A mensagem de erro distingue-se da mensagem de sucesso.
- [ ] AC-3: Todos os testes passam e nenhuma função muda.

## Notas

- Entra na Sprint 7 fora do planning. Ver `docs/sprint-7/scope-change.html` (branch `docs`).
- O novo aspeto aplica-se a todos os ecrãs e a todos os atores (cliente, rececionista, gestor, funcionário do restaurante).
- Só muda o aspeto visual (estilo partilhado). Não muda as regras de negócio (RNF-07).
- Prazo: integrado até 30/11/2026 (congelamento da branch de entrega). Se não estiver pronto, não entra no zip e passa para a Sprint 8.
- Liga-se à tarefa técnica T3 (teste de usabilidade, RNF-04, Q-41).

Created by: lukassperandio. Updated by: lukassperandio. AI use: story-writer, Claude Code (claude-opus-5-5), 2026-11-29; jira-publisher, Claude Code (claude-opus-5-5), 2026-11-29. Reviewed by: pending.
