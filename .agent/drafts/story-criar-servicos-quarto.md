---
type: story
summary: Criar novos serviços para colocar no quarto
parent: epic-guest-support
requirements: [RF-09, RF-15]
points:
points_suggested:
status: draft
jira_key: H4Y-191
labels: [guest-support, services]
sprint: 8
---

# Criar novos serviços para colocar no quarto

Como gestor, quero criar serviços de quarto com nome e preço por pedido para que a receção os possa registar durante uma estadia.

## Critérios de aceitação

### AC-1 — Criar um serviço

Dado que o gestor tem sessão iniciada, quando cria um serviço com nome único e preço válido em **Preços extra**, então o serviço fica guardado com o preço por pedido.

### AC-2 — Recusar dados inválidos

Dado que o gestor está a criar um serviço, quando indica um nome vazio, demasiado longo ou já usado no catálogo, ou um preço inválido, então o sistema recusa a criação e mantém o catálogo.

### AC-3 — Restringir a criação ao gestor

Dado que o utilizador tem sessão iniciada sem o papel de gestor, quando tenta criar um serviço de quarto, então o sistema recusa a ação e não guarda o serviço.

### AC-4 — Registar um pedido

Dado que o gestor criou um serviço de quarto, quando o rececionista regista um pedido desse serviço para um quarto com check-in, então o sistema guarda o pedido com o preço em vigor. Um quarto sem check-in não aceita pedidos.

## Notas

A comida, a bebida e a lavandaria continuam disponíveis (Q-33). O serviço criado fica no ecrã **Serviço de quarto** e tem preço por pedido.

Created by: pedrocostaisep. Updated by: pedrocostaisep. Reviewed by: pending.
