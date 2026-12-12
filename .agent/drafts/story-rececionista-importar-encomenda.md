---
type: story
summary: Importar a encomenda do fornecedor no formato Order como rececionista
parent: epic-stock-management
requirements: [RF-28, RF-24]
points:
points_suggested: 3
status: ready
jira_key:
labels: [stock, xml, import]
sprint:
---

# Título: Importar a encomenda do fornecedor no formato Order como rececionista

Como rececionista,
Eu quero carregar o ficheiro de encomenda do fornecedor no formato Order,
Para que o material recebido entre no stock sem esperar pelo gestor.

## Critérios de aceite

### Cenário AC-1: Rececionista abre o ecrã de importação
  Dado que o rececionista está autenticado
  Quando abre o menu de stock
  Então o sistema mostra o ecrã de importação da encomenda, o mesmo do gestor

### Cenário AC-2: Ficheiro Order válido
  Dado que o ficheiro "ProductHero.xml" tem a linha 1 com 50 Box, contagem informativa de 500 Unit e preço de 2,51 por Box
  Quando o rececionista carrega o ficheiro
  Então o stock do item "Toalha de banho 400g cinza" aumenta 500 unidades

### Cenário AC-3: Erro de estrutura recusa o ficheiro todo
  Dado que a linha 2 do ficheiro não tem o preço por unidade
  E as outras linhas são válidas
  Quando o rececionista carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "Campo em falta na linha 2: PricePerUnit."
  E o stock não muda

### Cenário AC-4: Funcionário do restaurante sem acesso
  Dado que o utilizador autenticado é funcionário do restaurante
  Quando abre o menu de stock
  Então o sistema não mostra o ecrã de importação da encomenda
  E o stock não pode ser alterado por ficheiro

## Critérios de aceite (checklist)

- [ ] AC-1: O rececionista abre o mesmo ecrã de importação do gestor
- [ ] AC-2: Um ficheiro Order válido aumenta o stock, 50 Box entram como 500 unidades
- [ ] AC-3: Campo em falta recusa o ficheiro todo com mensagem e o stock não muda
- [ ] AC-4: Funcionário do restaurante não tem acesso à importação

## Notas

- Depende de `story-importar-encomenda-preco-iva` (parte 1). Mesmo dono e mesmo sprint 09 (Q-66), por isso a ordem dentro do sprint é a mesma pessoa a fazer as duas. Reutiliza o ecrã, os leitores e as regras. Só prova o caminho do rececionista.
- Decisão G22 de `.agent/drafts/sprint-09-refinement.md`: gestor e rececionista importam com a permissão `IMPORT_STOCK`, no mesmo ecrã.
- RF-28: "staff ou o gestor carrega o ficheiro". RF-24: entrada de stock.
- As outras recusas (formato antigo, quantidade inválida, moeda, Box sem Unit) valem igual e estão testadas na parte 1. Não se repetem aqui.
- Esta história substitui, para o formato Order, a `story-carregar-xml-fornecedor-rececionista` (formato antigo, sem edição aqui).

points_suggested: 3
reference: Carregar um ficheiro XML ou JSON de fornecedor como pessoal do hotel (3)
compared: equal
reasoning: Reutiliza a leitura e as regras da parte 1. Só muda o ator e o acesso ao ecrã, com 4 AC.
split_needed: no

ready: true
dor_failed: []
questions: [Q-66 respondida, não bloqueia]

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: pending.
