---
type: story
summary: Copiar os dados do cartão criado e colá-los no login com cartão
parent: epic-magnetic-card-access
requirements: [RF-01, RF-16]
points:
points_suggested: 3
status: approved
jira_key: H4Y-194
labels: [access-control, final-delivery]
sprint:
---

# Título: Copiar os dados do cartão criado e colá-los no login com cartão

Como rececionista,
Eu quero copiar o número e o código do cartão novo e colá-los no ecrã "Entrar com cartão",
Para que eu entre com o cartão sem escrever os dados à mão.

## Critérios de aceite

### Cenário AC-1: Copiar os dados do cartão novo
  Dado que o diálogo mostra o número e o código de um cartão novo
  Quando o rececionista carrega em "Copiar"
  Então a área de transferência fica com o número e o código do cartão
  E o diálogo continua aberto
  E o botão passa a mostrar "Copiado"

### Cenário AC-2: Colar os dados no login com cartão
  Dado que a área de transferência tem o número e o código de um cartão, com espaços à volta
  Quando o rececionista carrega em "Colar dados copiados" no ecrã "Entrar com cartão"
  Então o sistema preenche o campo do número e o campo do código
  E ignora os espaços à volta dos dados

### Cenário AC-3: Dados copiados que não são de um cartão
  Dado que a área de transferência está vazia ou não tem dados de um cartão
  Quando o rececionista carrega em "Colar dados copiados"
  Então o sistema mostra a mensagem "Os dados copiados não são de um cartão."
  E os campos do número e do código ficam como estavam

## Critérios de aceite (checklist)

- [ ] AC-1: Em "Copiar", o número e o código do cartão novo vão para a área de transferência, o diálogo continua aberto e o botão mostra "Copiado".
- [ ] AC-2: Em "Colar dados copiados", o ecrã "Entrar com cartão" preenche o número e o código, sem os espaços à volta.
- [ ] AC-3: Com a área de transferência vazia ou sem dados de cartão, o ecrã mostra "Os dados copiados não são de um cartão." e os campos não mudam.

## Notas
Jira (H4Y-194). Q-63 (decisão da equipa, 2026-12-07, não confirmada pelo professor): "copiar os dados do cartão criado" quer dizer copiar o número e o código do cartão novo a partir do diálogo que os mostra, e depois entrar com esses dados no ecrã "Entrar com cartão".
O botão "Copiar" existe nos diálogos que mostram um cartão novo: o check-in (rececionista) e o novo cartão mestre (gestor). O ator da história é o rececionista; o diálogo do cartão mestre usa o mesmo comportamento e a mesma regra. Se a equipa quiser uma história própria para o gestor, divide-se.
O requisito de origem é RF-16 (cartão no check-in) e RF-01 (entrada no sistema). Não há requisito do enunciado que peça a cópia; a decisão está só em Q-63.

points_suggested: 3
reference: Emitir o cartão magnético no check-in (3)
compared: equal
reasoning: Dois botões e uma leitura da área de transferência, com uma validação simples. Sem regras de negócio novas.
split_needed: no

ready: true
dor_failed: []
questions: [Q-63]

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-10. Reviewed by: pending.
