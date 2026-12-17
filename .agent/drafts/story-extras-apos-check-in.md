---
type: story
summary: Adicionar e remover extras depois do check-in e ver o total na lista de reservas
parent: epic-extra-services-pricing
requirements: [RF-07, RF-09, RF-11]
points: 8
points_suggested: 8
status: published
jira_key: H4Y-200
labels: [reservation, extras, pricing, sprint-09-feedback]
sprint: 09
---

# Título: Adicionar e remover extras depois do check-in e ver o total na lista de reservas

## Contexto

O professor pediu (feedback F5 e F6) que se possa adicionar extras depois do check-in e que o preço apareça no ecrã de reservas. O professor notou que o preço não mudava no ecrã de reservas. Hoje `ReservationExtrasService.checkEditable` e `ReservationExtrasController.canEdit` só deixam alterar extras de reservas no estado RESERVED. O ecrã de reservas não tem coluna de preço e `ReservationSummary` não tem preço.

Como rececionista,
Eu quero adicionar e remover extras de uma reserva com check-in efetuado e ver o total de cada reserva na lista de reservas,
Para que o consumo feito durante a estadia seja cobrado e eu confirme o valor sem abrir os detalhes.

## Critérios de aceite

### Cenário AC-1: Extra adicionado depois do check-in
  Dado que a reserva tem check-in efetuado
  E a reserva tem 3 noites
  E o extra "Bebidas" tem preço definido
  Quando o rececionista adiciona o extra "Bebidas" à reserva
  Então o extra fica na lista de extras da reserva
  E o total da reserva aumenta o preço do extra uma única vez, não por noite

### Cenário AC-2: Extra adicionado antes do check-in mantém o preço por noite
  Dado que a reserva está ativa e ainda sem check-in
  E a reserva tem 3 noites
  Quando o rececionista adiciona um extra com preço definido
  Então o total da reserva aumenta o preço do extra multiplicado pelas 3 noites

### Cenário AC-3: Extra sem preço definido depois do check-in
  Dado que a reserva tem check-in efetuado
  E o extra escolhido não tem preço definido
  Quando o rececionista tenta adicionar o extra
  Então o sistema recusa a operação
  E mostra uma mensagem a indicar que falta o preço
  E o total da reserva não muda

### Cenário AC-4: Reserva cancelada recusa alterações de extras
  Dado que a reserva está cancelada
  Quando o rececionista tenta adicionar ou remover um extra
  Então o sistema recusa a operação
  E mostra a mensagem "Só pode alterar extras de reservas ativas."
  E os botões de adicionar e remover extras estão desativados
  E os extras e o total da reserva não mudam

### Cenário AC-5: Reserva com check-out recusa alterações de extras
  Dado que a reserva tem check-out efetuado
  Quando o rececionista tenta adicionar ou remover um extra
  Então o sistema recusa a operação
  E mostra a mensagem "Só pode alterar extras de reservas ativas."
  E os botões de adicionar e remover extras estão desativados
  E os extras e o total da reserva não mudam

### Cenário AC-6: Total na lista de reservas
  Dado que existem reservas com extras e reservas sem extras
  Quando o rececionista abre a lista de reservas
  Então cada reserva mostra o seu total, com o preço da estadia e dos extras
  E o total mostrado não inclui IVA
  E o total mostrado é o mesmo que o rececionista vê nos detalhes dos extras da reserva

### Cenário AC-7: Total atualizado depois de adicionar um extra
  Dado que o rececionista está na lista de reservas e escolhe uma reserva com check-in efetuado
  Quando adiciona um extra e volta à lista de reservas
  Então o total dessa reserva na lista inclui o novo extra

### Cenário AC-8: Reserva sem preço base
  Dado que o preço base da reserva não está definido
  Quando o rececionista abre a lista de reservas
  Então a reserva indica que falta o preço, em vez de mostrar um total errado

### Cenário AC-9: Remover um extra cobrado uma vez depois do check-in
  Dado que a reserva tem check-in efetuado
  E a reserva tem um extra adicionado depois do check-in
  Quando o rececionista remove esse extra
  Então o extra sai da lista de extras da reserva
  E o total da reserva diminui o preço desse extra

### Cenário AC-10: Remover um extra por noite depois do check-in
  Dado que a reserva tem check-in efetuado
  E a reserva tem 3 noites
  E a reserva tem um extra por noite adicionado antes do check-in
  Quando o rececionista remove esse extra
  Então o extra sai de toda a estadia
  E o total da reserva fica como se o extra nunca tivesse existido

## Critérios de aceite (checklist)

- [ ] AC-1: Depois do check-in, o extra é adicionado e cobrado uma única vez, não por noite.
- [ ] AC-2: Antes do check-in, o extra continua cobrado por noite.
- [ ] AC-3: Extra sem preço depois do check-in é recusado com mensagem e o total não muda.
- [ ] AC-4: Reserva cancelada recusa adicionar e remover extras com a mensagem "Só pode alterar extras de reservas ativas.", com botões desativados.
- [ ] AC-5: Reserva com check-out efetuado recusa adicionar e remover extras com a mesma mensagem, com botões desativados.
- [ ] AC-6: A lista de reservas mostra o total de cada reserva, sem IVA, igual ao dos detalhes dos extras.
- [ ] AC-7: Depois de adicionar um extra, o total na lista inclui o novo extra.
- [ ] AC-8: Reserva sem preço base indica que falta o preço na lista.
- [ ] AC-9: Remover um extra depois do check-in tira o extra e o seu preço do total.
- [ ] AC-10: Remover um extra por noite tira-o de toda a estadia; o total fica como se nunca tivesse existido.

## Decisões e porquê

- D2 e G15, um extra depois do check-in é cobrado uma só vez e qualquer extra pode ser removido: depois do check-in o extra é consumo, não estadia por noite. Remover permite corrigir enganos. O total volta a ser calculado como se o extra não existisse. As reservas fechadas (canceladas ou com check-out) recusam a alteração para não mexer em contas fechadas. Feedback do professor: o preço não mudava no ecrã de reservas.
- G14, só os produtos têm IVA na conta: o feedback do professor fala só do IVA dos produtos. Por isso o total na lista de reservas não leva IVA.

## Notas

Decisões da equipa (2026-12-12, `sprint-09-refinement.md`): D2 (extra depois do check-in cobrado uma única vez, consumo), G14 (o total na lista não leva IVA; só os produtos mostram IVA na conta) e G15 (depois do check-in o rececionista pode adicionar e remover qualquer extra; reserva cancelada ou com check-out recusa com a mensagem fixa). Extras adicionados antes do check-in mantêm a regra atual por noite. Origem: feedback do professor F5 e F6. São decisões da equipa, não confirmadas pelo professor.

Histórias existentes cujos critérios dizem que os extras ficam só de leitura depois do check-in. Não foram editadas aqui; devem mudar quando esta história for aprovada:
- `story-adicionar-extras-quarto-reserva` (RF-07): AC-7 "Extras depois do check-in".
- `story-adicionar-servicos-extra-reserva` (RF-09): AC-5 "Serviços depois do check-in".
- Revisar também `story-calcular-preco-total-reserva` (RF-06, RF-07, RF-09), por causa da regra de cobrança única.

A mensagem atual "Só pode alterar extras de reservas ativas antes do check-in." muda para "Só pode alterar extras de reservas ativas." (G15).

Dependências: nenhuma. Os AC-6 a AC-8 acrescentam o total à lista de reservas; os AC-1 a AC-5, AC-9 e AC-10 mudam a regra de edição dos extras.

Refinamento (2026-12-12): tamanho no limite (10 AC, duas partes: regra de edição e total na lista). Mantida inteira; se a equipa estimar mais de 8, dividir em "edição de extras depois do check-in" (AC-1 a AC-5, AC-9, AC-10) e "total na lista de reservas" (AC-6 a AC-8). Esta história muda o AC-7 de `story-adicionar-extras-quarto-reserva` e o AC-5 de `story-adicionar-servicos-extra-reserva`; ficheiros não editados aqui.

points_suggested: 8
reference: Adicionar vista especial, bebidas ou lavandaria à reserva (5)
compared: larger
reasoning: Muda a regra de cobrança (única vez contra por noite), a remoção de extras e a lista de reservas com total. Toca em lógica, dados e GUI e em duas histórias existentes. 10 AC e risco de regressão no cálculo do total.
split_needed: no (no limite; se a equipa subir para 13, cortar em edição de extras AC-1 a AC-5, AC-9, AC-10 e total na lista AC-6 a AC-8)

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer update after grill-me, Claude Code (claude-sonnet-5-5), 2026-12-12; refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
