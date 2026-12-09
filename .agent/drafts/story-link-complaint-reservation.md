---
type: story
summary: Associar uma reclamação aos dados da reserva
parent: H4Y-105
requirements: [RF-27]
points:
points_suggested:
status: draft
jira_key: H4Y-192
labels: [guest-support]
sprint: 8
---

# Título: Associar uma reclamação aos dados da reserva

Como rececionista,
Eu quero ligar uma reclamação a uma reserva do cliente,
Para que o gestor saiba de que estadia é a reclamação.

## Critérios de aceite

### Cenário AC-1: Reclamação ligada a uma reserva
  Dado que o rececionista tem sessão iniciada
  E escolheu um cliente com reservas
  Quando registar uma reclamação e escolher uma reserva desse cliente
  Então a reclamação fica guardada com a reserva
  E a confirmação mostra o quarto e as datas da reserva

### Cenário AC-2: Reserva opcional
  Dado que o rececionista tem sessão iniciada
  Quando registar uma reclamação sem escolher uma reserva
  Então a reclamação fica guardada sem reserva

### Cenário AC-3: Todas as reservas do cliente
  Dado que o rececionista escolheu um cliente
  Quando abrir a lista de reservas
  Então vê todas as reservas desse cliente, também as canceladas

### Cenário AC-4: Sugestão sem reserva
  Dado que o rececionista tem sessão iniciada
  Quando tentar ligar uma sugestão a uma reserva
  Então o sistema recusa o registo
  E mostra uma mensagem: só uma reclamação fica ligada a uma reserva

### Cenário AC-5: Reserva de outro cliente
  Dado que o rececionista tem sessão iniciada
  Quando tentar ligar a reclamação a uma reserva sem cliente ou de outro cliente
  Então o sistema recusa o registo
  E não guarda nada

### Cenário AC-6: Reserva apagada
  Dado que uma reclamação está ligada a uma reserva
  Quando o gestor apagar essa reserva antes do check-in
  Então a reclamação fica guardada
  E perde só a ligação à reserva

## Critérios de aceite (checklist)

- [ ] AC-1: A reclamação com uma reserva do cliente fica guardada com a reserva, e a confirmação mostra o quarto e as datas.
- [ ] AC-2: A reclamação sem reserva fica guardada sem reserva.
- [ ] AC-3: A lista mostra todas as reservas do cliente escolhido, também as canceladas.
- [ ] AC-4: Uma sugestão com reserva é recusada com uma mensagem.
- [ ] AC-5: Uma reserva sem cliente ou de outro cliente é recusada e nada fica guardado.
- [ ] AC-6: Apagar a reserva mantém a reclamação e limpa só a ligação.

## Notas
Origem: feedback do cliente na review da Sprint 7. Sprint 8 Planning, item 5. RF-27, Q-18.
Decisões da equipa (jmbcruz, 2026-12-09): só a reclamação tem reserva; a reserva é opcional; a lista usa todas as reservas do cliente; apagar a reserva limpa a ligação: a FK fica `NO ACTION` e o backend limpa `feedback.reservation_id` na mesma transação (regra Q-36). Script SQL: `database/v23-alter-feedback-reservation.sql`. Testar o script na base de dados de produção antes do merge.
Depende de H4Y-111 (registar sugestão ou reclamação). H4Y-193 depende desta história.

Created by: jmbcruz. Updated by: jmbcruz. AI use: story-writer, acceptance-criteria, Claude Code (claude-opus-5-5), 2026-12-09. Reviewed by: pending.
