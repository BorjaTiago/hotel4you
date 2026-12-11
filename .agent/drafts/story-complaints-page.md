---
type: story
summary: Ver as reclamações numa página própria
parent: H4Y-105
requirements: [RF-27]
points:
points_suggested:
status: draft
jira_key: H4Y-193
labels: [guest-support]
sprint: 8
---

# Título: Ver as reclamações numa página própria

Como gestor,
Eu quero ver as reclamações numa página própria, separada das sugestões,
Para que eu trate cada reclamação com os dados da reserva.

## Critérios de aceite

### Cenário AC-1: Página de reclamações
  Dado que a receção registou reclamações e sugestões
  Quando o gestor abrir "Ver reclamações"
  Então vê só as reclamações, as mais recentes primeiro
  E cada linha mostra o texto, a data e hora, o cliente e a reserva (quarto, datas e estado)

### Cenário AC-2: Reclamação sem cliente ou sem reserva
  Dado que uma reclamação não tem cliente ou não tem reserva
  Quando o gestor abrir "Ver reclamações"
  Então a linha mostra "Sem cliente" ou "Sem reserva"

### Cenário AC-3: Página de sugestões
  Dado que a receção registou reclamações e sugestões
  Quando o gestor abrir "Ver sugestões"
  Então vê só as sugestões, as mais recentes primeiro, com o texto, a data e hora e o cliente

### Cenário AC-4: Página vazia
  Dado que ainda não existem reclamações (ou sugestões)
  Quando o gestor abrir a página
  Então vê uma mensagem: "Ainda não existem reclamações registadas." (ou "sugestões")

### Cenário AC-5: Utilizador sem permissão
  Dado que o utilizador autenticado é rececionista ou funcionário do restaurante
  Quando abrir o menu
  Então não vê "Ver reclamações" nem "Ver sugestões"
  E o sistema recusa a lista se a pedir

## Critérios de aceite (checklist)

- [ ] AC-1: "Ver reclamações" mostra só reclamações, as mais recentes primeiro, com texto, data e hora, cliente e reserva.
- [ ] AC-2: Sem cliente mostra "Sem cliente"; sem reserva mostra "Sem reserva".
- [ ] AC-3: "Ver sugestões" mostra só sugestões, com texto, data e hora e cliente.
- [ ] AC-4: Uma página sem registos mostra a mensagem de lista vazia do seu tipo.
- [ ] AC-5: Só o gestor vê os dois botões e recebe as listas.

## Notas
Origem: feedback do cliente na review da Sprint 7. Sprint 8 Planning, item 6. RF-27, Q-18.
Decisões da equipa (jmbcruz, 2026-12-09): duas páginas, "Ver sugestões" e "Ver reclamações", com o mesmo ecrã filtrado por tipo; só o gestor (`VIEW_FEEDBACK`). A lista do gestor de H4Y-131 (PR #93) foi integrada no ramo `feat/H4Y-111-sugestao-reclamacao` depois do merge desse ramo, por isso não chegou ao `main`. Esta história junta esse trabalho e substitui a lista única por estas duas páginas.
Depende de H4Y-192 (reclamação ligada à reserva) e de H4Y-131.

Created by: jmbcruz. Updated by: jmbcruz. AI use: story-writer, acceptance-criteria, Claude Code (claude-opus-5-5), 2026-12-09. Reviewed by: pending.
