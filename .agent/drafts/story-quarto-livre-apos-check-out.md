---
type: story
summary: Libertar o quarto para novas reservas depois do check-out
parent: epic-check-in-out
requirements: [RF-14, RF-05, RF-11]
points: 2
points_suggested: 2
status: published
jira_key: H4Y-212
labels: [bug, check-out, reservation]
sprint: 10
---

# Título: Libertar o quarto para novas reservas depois do check-out

## Contexto

Defeito reportado: "Após checkout quarto não está disponível". Em `JdbcReservationRepository` (cerca da linha 100) a verificação de sobreposição usa `status <> 'cancelled'`. Uma reserva com check-out efetuado continua a bloquear o quarto até à data de fim, por isso o quarto não aparece livre nem aceita uma reserva nova.

Como rececionista,
Eu quero que o quarto fique livre logo depois do check-out,
Para que eu possa dar o quarto a outro cliente no mesmo dia.

## Critérios de aceite

### Cenário AC-1: Quarto livre na pesquisa depois do check-out
  Dado que uma reserva do quarto 201 tem check-out efetuado antes da data de fim
  Quando o rececionista procura quartos livres para as datas que sobram
  Então o quarto 201 aparece como livre

### Cenário AC-2: Nova reserva depois do check-out
  Dado que uma reserva do quarto 201 tem check-out efetuado antes da data de fim
  Quando o rececionista cria uma reserva para o quarto 201 nas datas que sobram
  Então o sistema cria a reserva

### Cenário AC-3: Reserva com check-in continua a bloquear
  Dado que uma reserva do quarto 201 tem check-in efetuado
  Quando o rececionista tenta criar outra reserva para o quarto 201 nas mesmas datas
  Então o sistema recusa a operação
  E o quarto não aparece como livre

### Cenário AC-4: Reserva ativa continua a bloquear
  Dado que uma reserva do quarto 201 está ativa e sem check-in
  Quando o rececionista procura quartos livres para as mesmas datas
  Então o quarto 201 não aparece como livre

### Cenário AC-5: Datas e preço da reserva fechada não mudam
  Dado que uma reserva tem check-out efetuado
  Quando o quarto é libertado para novas reservas
  Então a reserva fechada mantém as suas datas e o seu preço
  E continua na lista de reservas e no histórico

## Critérios de aceite (checklist)

- [ ] AC-1: Depois do check-out, o quarto aparece livre na pesquisa para as datas que sobram.
- [ ] AC-2: Depois do check-out, o sistema aceita uma nova reserva para esse quarto.
- [ ] AC-3: Uma reserva com check-in continua a bloquear o quarto.
- [ ] AC-4: Uma reserva ativa sem check-in continua a bloquear o quarto.
- [ ] AC-5: A reserva fechada mantém datas e preço.

## Notas

- Q-68 (respondida): decisão da equipa (BorjaTiago, 2026-12-19), não confirmada pelo professor. Uma reserva com check-out efetuado já não bloqueia o quarto, na criação de reservas e na pesquisa de quartos livres. As datas e o preço da reserva não mudam.
- Facto do código: a única verificação de sobreposição encontrada com `grep` em `src/main` está em `JdbcReservationRepository` linha 100. Confirmar se a pesquisa de quartos livres usa a mesma consulta. Se houver outra, a correção cobre as duas.
- Teste de regressão obrigatório (AGENTS.md regra 12): primeiro os testes, depois o código.
- Sem dependências.

- points_suggested: 2
- reference: Copiar dados do cartão, H4Y-194 (2)
- compared: equal
- reasoning: Correção de uma consulta de sobreposição numa só camada, com testes de regressão para os 5 cenários. Falta confirmar se a pesquisa usa a mesma consulta.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
