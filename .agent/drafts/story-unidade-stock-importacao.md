---
type: story
summary: Guardar o stock em unidades ou quilogramas na importação
parent: epic-stock-management
requirements: [RF-28, RF-29]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-196
labels: [stock, import, unit]
sprint: 10
---

# Título: Guardar o stock em unidades ou quilogramas na importação

## Contexto

Esta história vem do feedback F1 do professor (importação com valor e IVA). O preço por unidade só faz sentido se cada item tiver uma unidade certa. Hoje a unidade do item é um texto livre ("unidade", "frasco", "kg"), e o formato Order traz linhas em Unit, Box e Kilogram. Esta é a parte 2 da divisão da importação: unidade de stock, migração das unidades antigas e conflitos de unidade.

Como gestor,
Eu quero que cada item de stock tenha uma unidade (unidade ou quilograma) e que a importação a respeite,
Para que o stock não misture quantidades em unidades com quantidades em quilogramas.

## Critérios de aceite

### Cenário AC-1: Linha em quilogramas entra em quilogramas
  Dado que o item "Farinha" existe em quilogramas
  E o ficheiro tem uma linha desse item com UOM Kilogram e quantidade 25
  Quando o gestor carrega o ficheiro
  Então o stock do item aumenta 25 quilogramas

### Cenário AC-2: Unidades antigas convertidas
  Dado que existem itens com as unidades antigas "unidade", "frasco", "kg" e uma unidade desconhecida
  Quando o sistema é atualizado para esta versão
  Então "unidade" e "frasco" passam a unidade
  E "kg" passa a quilograma
  E a unidade desconhecida passa a unidade

### Cenário AC-3: Item conhecido com unidade diferente recusa o ficheiro
  Dado que o item "Toalha de banho 400g cinza" existe em unidades
  E a linha 2 do ficheiro traz a quantidade em quilogramas para esse item
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "A unidade da linha 2 não é a unidade do item Toalha de banho 400g cinza."
  E o stock não muda

### Cenário AC-4: Mesmo item com outra unidade no mesmo ficheiro
  Dado que um item novo aparece numa linha em unidades
  E aparece de novo noutra linha do mesmo ficheiro em quilogramas
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "O item aparece com unidades diferentes no ficheiro."
  E o stock não muda

## Critérios de aceite (checklist)

- [ ] AC-1: Linha em Kilogram aumenta o stock em quilogramas
- [ ] AC-2: Unidades antigas são convertidas na atualização
- [ ] AC-3: Item conhecido com unidade diferente recusa o ficheiro todo com mensagem
- [ ] AC-4: Mesmo item com outra unidade no ficheiro recusa o ficheiro todo com mensagem

## Decisões e porquê

- G4, a caixa (Box) é convertida em unidades e o quilograma entra em kg: o stock conta unidades e quilogramas. O ficheiro já traz o total em Unit (ProductHero linha 1: 50 Box dão 500 un).
- G5, enum `StockUnit {UNIT, KILOGRAM}`: a Box nunca é guardada porque é sempre convertida. Um enum torna o Java mais simples. A migração converte as unidades em texto livre antigas ("unidade" e "frasco" em UNIT, "kg" em KILOGRAM, desconhecida em UNIT).
- G12, um item conhecido com outra unidade recusa o ficheiro todo: mantém a regra atual (uma linha má recusa tudo e o stock não muda).
- G20, o mesmo item com unidades diferentes no mesmo ficheiro é erro de estrutura. Um item novo toma a unidade da sua primeira linha.

## Notas

- Decisões da equipa G4, G5, G12 e G20 de `.agent/drafts/sprint-09-refinement.md` (utilizador BorjaTiago, 2026-12-12). Q-59 está respondida (2026-12-12), em `questions.md`. Não confirmada pelo professor: Q-10.
- Parte 2 da divisão de `story-importar-encomenda-preco-iva`.
- Depende de: `story-importar-encomenda-preco-iva` (leitura do formato `Order`, item e vínculo). Sprint 10, com o mesmo dono da parte 1 (Q-66).
- Um item novo toma a unidade da sua primeira linha (G20).
- Documentos a mudar no mesmo PR (AGENTS.md, regra 11): `docs/database/` (unidade do item), `docs/uml/` (unidade de stock), `docs/stock-file-format.md`.
- Ator: "gestor" (ver nota da história `story-importar-encomenda-preco-iva`).

points_suggested: 3
reference: Registar um cliente (3)
compared: equal
reasoning: Quatro AC com regras simples de unidade e uma migração de dados. Sem GUI nova. Toca na base de dados e no serviço, por isso fica acima de 2.
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
