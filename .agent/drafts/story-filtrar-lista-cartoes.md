---
type: story
summary: Gestor filtra, pesquisa e ordena a lista de cartões
parent: epic-magnetic-card-access
requirements: [RF-16, RF-20, RF-23, RNF-04]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-219
labels: [manager, card]
sprint: 11
---

# Título: Gestor filtra, pesquisa e ordena a lista de cartões

## Contexto

Pedido do utilizador (2026-12-19): "adicionar filtro no ecrã de cartões, pois ficam as informações muito confusas". A lista de todos os cartões (H4Y-202) só tem o filtro por tipo (Cliente, Mestre, Todos). Com muitos cartões, incluindo os de reservas já terminadas, a lista fica confusa.

Como gestor,
Eu quero filtrar por estado, pesquisar por texto, esconder cartões de reservas terminadas e ordenar as colunas da lista de cartões,
Para que eu encontre depressa o cartão que procuro.

## Critérios de aceite

### Cenário AC-1: Filtrar por estado
  Dado que existem cartões ativos, bloqueados e desativados
  Quando o gestor escolhe o filtro de estado "Bloqueado"
  Então a lista mostra só os cartões bloqueados
  E com "Ativo" mostra só os ativos, com "Desativado" só os desativados e com "Todos" mostra todos

### Cenário AC-2: Pesquisar por texto
  Dado que existem vários cartões com donos e quartos diferentes
  Quando o gestor escreve um texto no campo de pesquisa
  Então a lista mostra só os cartões cujo número, nome do dono ou número do quarto contém esse texto
  E a pesquisa não distingue maiúsculas de minúsculas

### Cenário AC-3: Pesquisa sem resultados
  Dado que nenhum cartão contém o texto pesquisado
  Quando o gestor escreve esse texto no campo de pesquisa
  Então o sistema mostra uma lista vazia com uma mensagem a indicar que nenhum cartão corresponde
  E ao apagar o texto a lista volta a mostrar os cartões

### Cenário AC-4: Só reservas ativas
  Dado que existem cartões de clientes com reservas ativas e com reservas em check-out ou canceladas
  Quando o gestor abre a lista de cartões
  Então a caixa "Só reservas ativas" aparece marcada
  E a lista esconde os cartões de clientes de reservas em check-out ou canceladas

### Cenário AC-5: Mostrar também as reservas terminadas
  Dado que a caixa "Só reservas ativas" está marcada
  Quando o gestor desmarca a caixa
  Então a lista mostra também os cartões de clientes de reservas em check-out ou canceladas

### Cenário AC-6: Cartões mestres sempre visíveis
  Dado que existem cartões mestres
  Quando a caixa "Só reservas ativas" está marcada
  Então os cartões mestres continuam na lista

### Cenário AC-7: Combinar filtros
  Dado que o gestor escolhe o tipo, o estado, o texto e a caixa "Só reservas ativas"
  Quando o gestor aplica os quatro filtros
  Então a lista mostra só os cartões que cumprem todos os filtros ao mesmo tempo

### Cenário AC-8: Ordenar por coluna
  Dado que o gestor vê a lista de cartões
  Quando o gestor clica no cabeçalho de uma coluna
  Então a lista fica ordenada por essa coluna
  E um segundo clique no mesmo cabeçalho inverte a ordem

### Cenário AC-9: Utilizador sem permissão
  Dado que o utilizador não é gestor
  Quando o utilizador tenta abrir a lista de cartões
  Então o sistema recusa o acesso
  E não mostra nenhum cartão

## Critérios de aceite (checklist)

- [ ] AC-1: O filtro de estado (Ativo, Bloqueado, Desativado, Todos) mostra os cartões desse estado.
- [ ] AC-2: A pesquisa por texto procura no número do cartão, no nome do dono e no número do quarto, sem distinguir maiúsculas.
- [ ] AC-3: Sem resultados, a lista é vazia com mensagem; ao apagar o texto a lista volta.
- [ ] AC-4: "Só reservas ativas" começa marcada e esconde cartões de clientes de reservas em check-out ou canceladas.
- [ ] AC-5: Desmarcar a caixa mostra também esses cartões.
- [ ] AC-6: Os cartões mestres aparecem sempre.
- [ ] AC-7: Os quatro filtros combinam-se, incluindo o filtro de tipo que já existe.
- [ ] AC-8: Clicar no cabeçalho de uma coluna ordena a lista; um segundo clique inverte.
- [ ] AC-9: Quem não é gestor não acede à lista.

## Notas

- Os estados "Ativo", "Bloqueado" e "Desativado" vêm de G17 (`.agent/drafts/sprint-09-refinement.md`), já usados em H4Y-202. Sem estado novo.
- Os filtros são da equipa, a partir do pedido do utilizador. Não vêm do professor e não são requisito novo.
- Mesmo ecrã que `story-ver-codigo-cartao` (nova coluna do código), mesmo dono: Lukas Sperandio. Fazer uma depois da outra, ou no mesmo ecrã sem conflito. A pesquisa por texto não procura no código de acesso.
- Sem pergunta nova para o professor.
- Sem dependências além de H4Y-202, já feita.

- points_suggested: 3
- reference: Filtro por fornecedor, H4Y-203 (2); lista de todos os cartões, H4Y-202 (5)
- compared: larger than H4Y-203, smaller than H4Y-202
- reasoning: Quatro controlos no mesmo ecrã (estado, texto, caixa de reservas ativas, ordenação), todos sobre a lista que já existe. A caixa precisa do estado da reserva, por isso é maior que o filtro de H4Y-203. Sem dados novos nem migração.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
