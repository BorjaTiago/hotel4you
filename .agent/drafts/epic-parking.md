---
type: epic
summary: Estacionamento do hotel com a API parking4hotel
parent:
requirements: [RF-31, RF-32, RF-33, RF-34, RF-35, RF-36, RF-37, RF-38]
points:
points_suggested:
status: published
jira_key: H4Y-204
labels: [parking, api, statement-v1.2]
sprint: 10
---

# Épica: Estacionamento

## Objetivo
O cliente pode ter um lugar de estacionamento na garagem (piso -1, 10 lugares) quando a reserva é criada. O lugar é gerido pela API externa `parking4hotel`.

## Entrega
Enunciado v1.2 (18/12/2026), secção 1 "Novos requisitos". Sprint 10, cadeia de histórias dependentes (Q-71).

## Âmbito
- Ligação do sistema à API, extra "Lugar de estacionamento" com preço por noite.
- Lugares livres para as datas da reserva (GET api/park, GET api/ticket).
- Criar o ticket (POST api/ticket) na criação da reserva, QR code, pedido tardio, preço na conta.
- Tornar o ticket inutilizável no cancelamento e no check-out (PUT api/ticket/{id}).
- Apagar o ticket quando a reserva é apagada (DELETE api/ticket/{id}).
- O cliente vê o seu ticket (GET api/ticket/{id}).
- Gestor e rececionista veem todos os tickets (GET api/ticket).
- Só o ID do ticket (GUID) fica guardado localmente.

## Fora do âmbito
- Guardar matrícula, datas ou dados do cliente na base de dados local.
- Autenticação e formato da resposta da API: dependem da resposta do professor (Q-72).

## Atores
- Gestor, rececionista, cliente.

## Valor
O hotel vende o estacionamento como extra e o cliente sabe qual é o seu lugar, sem guardar dados fora da API.

## Ligações ao enunciado
Enunciado v1.2, secção 1. RF-31 a RF-38. Q-71, Q-72. Decisões P1 a P17 em `.agent/drafts/sprint-10-parking-grill.md`.

## Histórias candidatas
- Ligar o sistema à API de estacionamento (ator: gestor; RF-31, RF-38)
- Consultar lugares de estacionamento livres (ator: rececionista; RF-32)
- Pedir lugar de estacionamento ao criar a reserva (ator: rececionista; RF-31, RF-33, RF-38)
- Tornar o ticket inutilizável no cancelamento e no check-out (ator: rececionista; RF-36)
- Apagar o ticket ao apagar a reserva (ator: gestor; RF-35)
- Ver o meu ticket de estacionamento (ator: cliente; RF-34)
- Consultar todos os tickets de estacionamento (ator: rececionista; RF-37)

## Perguntas em aberto
- Q-72 (para o professor): autenticação da API, formato da resposta do POST (ID e QR), StartDate no passado.
- Biblioteca para gerar a imagem do QR (ZXing): perguntar antes de acrescentar (RNF-11, P12).

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-19. Reviewed by: pending.
