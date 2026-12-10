---
type: story
summary: Subtrair do stock os produtos colocados no quarto
parent: epic-stock-management
requirements: [RF-08, RF-29]
points:
points_suggested: 3
status: draft
jira_key: H4Y-190
labels: [stock, rooms, final-delivery]
sprint: sprint-08
---

# Título: Subtrair do stock os produtos colocados no quarto

Como gestor,
Eu quero que o stock baixe quando coloco produtos num quarto e suba quando os retiro,
Para que o stock mostre só o material que ainda está no armazém.

## Critérios de aceite

### Cenário AC-1: Item novo no quarto
  Dado que o item "toalhas" tem stock 20 e o quarto 201 não tem toalhas
  Quando o gestor coloca 2 toalhas no quarto 201
  Então o quarto 201 fica com 2 toalhas
  E fica guardado um movimento "uso" de 2 toalhas, com a data e o gestor
  E o stock de "toalhas" passa a 18

### Cenário AC-2: Mais unidades no quarto
  Dado que o quarto 201 tem 2 toalhas e o stock de "toalhas" é 18
  Quando o gestor muda a quantidade para 5
  Então fica guardado um movimento "uso" de 3 toalhas (a diferença)
  E o stock de "toalhas" passa a 15

### Cenário AC-3: Menos unidades no quarto
  Dado que o quarto 201 tem 5 toalhas e o stock de "toalhas" é 15
  Quando o gestor muda a quantidade para 2
  Então fica guardado um movimento "entrada" de 3 toalhas
  E o stock de "toalhas" passa a 18

### Cenário AC-4: Item retirado do quarto
  Dado que o quarto 201 tem 2 toalhas e o stock de "toalhas" é 18
  Quando o gestor retira as toalhas do quarto
  Então fica guardado um movimento "entrada" de 2 toalhas
  E o stock de "toalhas" passa a 20

### Cenário AC-5: Stock insuficiente
  Dado que o item "sofá" tem stock 1 e o quarto 201 não tem sofás
  Quando o gestor coloca 2 sofás no quarto 201
  Então o sistema recusa com a mensagem "A quantidade é maior que o stock do item."
  E o quarto 201 continua sem sofás
  E o stock de "sofá" continua 1 e não fica guardado nenhum movimento

### Cenário AC-6: Mesma quantidade
  Dado que o quarto 201 tem 2 toalhas
  Quando o gestor grava outra vez 2 toalhas
  Então não fica guardado nenhum movimento e o stock não muda

### Cenário AC-7: Tudo ou nada
  Dado que o gestor muda os itens de um quarto
  Quando a base de dados falha a meio da gravação
  Então nem o item do quarto nem o movimento de stock ficam guardados

### Cenário AC-8: Stock visível na escolha do item
  Dado que o item "toalhas" tem stock 18
  Quando o gestor abre a lista de itens na secção "Itens do quarto"
  Então a lista mostra "toalhas (18)"
  E depois de guardar ou remover um item do quarto, a lista mostra o stock novo

### Cenário AC-9: Escolher um item do quarto na tabela
  Dado que o quarto 201 tem 2 toalhas
  Quando o gestor clica na linha "toalhas" da tabela dos itens do quarto
  Então o campo "Item" mostra "toalhas" e o campo "Quantidade" mostra 2

## Critérios de aceite (checklist)

- [ ] AC-1: Um item novo no quarto cria um "uso" com a quantidade e baixa o stock.
- [ ] AC-2: Mais unidades no quarto criam um "uso" com a diferença.
- [ ] AC-3: Menos unidades no quarto criam uma "entrada" com a diferença.
- [ ] AC-4: Retirar o item do quarto cria uma "entrada" com a quantidade que estava no quarto.
- [ ] AC-5: Sem stock suficiente, o sistema recusa e nada muda.
- [ ] AC-6: A mesma quantidade não cria movimento.
- [ ] AC-7: O item do quarto e o movimento são gravados na mesma transação.
- [ ] AC-8: A lista de itens do quarto mostra "nome (stock)" e atualiza depois de guardar ou remover.
- [ ] AC-9: Clicar num item da tabela preenche os campos "Item" e "Quantidade".

## Notas
Origem: feedback do cliente na review da sprint 7 (sprint 8 planning, item 3). Muda a decisão da Q-58: agora o stock muda com os itens do quarto. Decisão da equipa (lukassperandio, 2026-12-06), não confirmada pelo professor: subtrair só a diferença; devolver ao stock quando a quantidade baixa ou o item sai; sem mudança de tabelas (reutiliza os movimentos "uso" e "entrada" de `stock_movements`, H4Y-90 e H4Y-106), por isso sem script SQL novo; os itens que já estão nos quartos não são subtraídos. Efeito conhecido: retirar um item antigo (colocado antes desta story) devolve unidades que nunca saíram do stock. Depende de H4Y-91 (itens do quarto) e H4Y-106 (uso de stock). Só o gestor configura os itens do quarto (H4Y-91-AC-5). AC-8: pedido de lukassperandio (2026-12-06), para não ter de abrir o ecrã de stock. AC-9: pedido de lukassperandio (2026-12-06).

points_suggested: 3
reference: Registar uso de stock (3)
compared: equal
reasoning: Reutiliza os movimentos de uso e entrada. Uma transação nova no repositório dos quartos e testes da diferença de quantidade.
split_needed: no

ready: true
dor_failed: []
questions: [Q-58]

Created by: lukassperandio. Updated by: lukassperandio. AI use: story-writer, acceptance-criteria, Claude Code (claude-opus-5-5), 2026-12-06; AC-8 and AC-9 by Claude Code (claude-opus-5-5), 2026-12-06. Reviewed by: pending.
