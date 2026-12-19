---
type: story
summary: Mostrar a conta da reserva num diálogo no check-out e confirmar
parent: epic-check-in-out
requirements: [RF-14, RF-07, RF-29]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-215
labels: [check-out, billing, sprint-09-feedback]
sprint: 10
---

# Título: Mostrar a conta da reserva num diálogo no check-out e confirmar

## Contexto

O professor pediu (feedback F2 e F9) uma conta no check-out. Hoje o check-out (`ReservationsController`, linhas 300 a 312) não mostra nenhum diálogo. O pedido mostra estadia, extras, consumo e produtos com IVA, e um total.

Como rececionista,
Eu quero ver a conta da reserva num diálogo antes de fechar o check-out e confirmar,
Para que eu e o cliente vejamos o que se paga antes de fechar a estadia.

## Critérios de aceite

### Cenário AC-1: Diálogo com a conta
  Dado que a reserva tem check-in efetuado
  E a reserva tem estadia, extras, serviços de quarto e produtos consumidos
  Quando o rececionista inicia o check-out
  Então o sistema mostra um diálogo com a conta
  E a conta mostra o valor da estadia, os extras, os serviços de quarto, os produtos e o total

### Cenário AC-2: IVA só nos produtos
  Dado que a conta tem produtos consumidos
  Quando o diálogo mostra a conta
  Então cada produto mostra a percentagem de IVA e o valor do IVA
  E a estadia e os extras não mostram IVA

### Cenário AC-3: Confirmar fecha o check-out
  Dado que o diálogo da conta está aberto
  Quando o rececionista confirma
  Então a reserva passa para check-out efetuado
  E o cartão do cliente deixa de funcionar
  E o sistema não pede pagamento nem guarda nenhum estado de pago

### Cenário AC-4: Cancelar mantém a reserva
  Dado que o diálogo da conta está aberto
  Quando o rececionista cancela
  Então a reserva continua com check-in efetuado
  E o cartão do cliente continua ativo

### Cenário AC-5: Reserva sem consumo
  Dado que a reserva tem check-in efetuado
  E a reserva não tem extras nem produtos
  Quando o rececionista inicia o check-out
  Então o diálogo mostra só o valor da estadia e o total

### Cenário AC-6: Reserva sem check-in
  Dado que a reserva não tem check-in efetuado
  Quando o rececionista tenta fazer o check-out
  Então o sistema recusa a operação
  E não mostra a conta

### Cenário AC-7: Total igual ao da lista de reservas
  Dado que a reserva tem estadia, extras e produtos
  Quando o diálogo mostra a conta
  Então o total do diálogo é a soma da estadia, dos extras e dos produtos com IVA

## Critérios de aceite (checklist)

- [ ] AC-1: O check-out abre um diálogo com estadia, extras, serviços de quarto, produtos e total.
- [ ] AC-2: Só os produtos mostram percentagem e valor do IVA.
- [ ] AC-3: Confirmar fecha o check-out, sem pagamento nem estado de pago.
- [ ] AC-4: Cancelar mantém a reserva com check-in efetuado.
- [ ] AC-5: Reserva sem extras nem produtos mostra só a estadia e o total.
- [ ] AC-6: Reserva sem check-in recusa o check-out.
- [ ] AC-7: O total do diálogo soma estadia, extras e produtos com IVA.

## Notas

- Candidata S5 de `.agent/drafts/sprint-09-refinement.md` (feedback F2 e F9). Decisões D3 (só confirmação, sem tabela de pagamento nem estado "pago") e G14 (só os produtos mostram IVA). Decisão da equipa (BorjaTiago, 2026-12-19), não confirmada pelo professor.
- Dependência: `story-consumo-produtos-reserva` (S2). Mesmo dono (Q-70, exceção da Q-66). H4Y-200 (S4) está no sprint 9 e dá os extras.
- O cartão deixa de funcionar no check-out (Q-30).
- O segundo diálogo de feedback fica em `story-feedback-apos-check-out`.

- points_suggested: 5
- reference: Lista de todos os cartões, H4Y-202 (5)
- compared: equal
- reasoning: Novo diálogo com cálculo da conta (estadia, extras, serviços, produtos com IVA), confirmar e cancelar, 7 cenários. Lógica e GUI juntas, sem dados novos. Depende dos dados de S2.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
