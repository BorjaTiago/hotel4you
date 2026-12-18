---
type: story
summary: Filtrar o histórico de importações por fornecedor
parent: epic-stock-management
requirements: [RF-28]
points: 2
points_suggested: 2
status: published
jira_key: H4Y-203
labels: [stock, xml, json, sprint-09-feedback]
sprint: 09
---

# Título: Filtrar o histórico de importações por fornecedor

## Contexto

O professor pediu (feedback F4) o histórico de importações por fornecedor. Hoje `stock_imports` já guarda o fornecedor e a data, mas `StockImportReportController` não tem filtro por fornecedor. A história existente `story-ver-relatorio-importacao` não cobre este filtro.

Como gestor,
Eu quero filtrar o histórico de importações por fornecedor,
Para que eu veja só as importações de um fornecedor e as consulte mais depressa.

## Critérios de aceite

### Cenário AC-1: Filtrar por um fornecedor
  Dado que existem importações dos fornecedores "Catering" e "ProductHero"
  Quando o gestor escolhe o fornecedor "Catering" na caixa de escolha do ecrã de relatórios de importação
  Então a lista mostra só as importações do fornecedor "Catering"
  E cada importação mostra a data, o fornecedor, o formato, quem carregou o ficheiro e o número de itens

### Cenário AC-2: Caixa de escolha com os fornecedores que têm importações
  Dado que existem importações de dois fornecedores
  Quando o gestor abre o ecrã de relatórios de importação
  Então a caixa de escolha mostra o nome de cada fornecedor que tem importações
  E mostra a opção "Todos", escolhida por defeito
  E a lista mostra as importações de todos os fornecedores

### Cenário AC-3: Voltar a "Todos"
  Dado que o filtro por fornecedor está aplicado
  Quando o gestor escolhe "Todos"
  Então a lista volta a mostrar as importações de todos os fornecedores

### Cenário AC-4: Abrir o relatório de uma importação filtrada
  Dado que o filtro por fornecedor está aplicado
  Quando o gestor escolhe uma importação da lista
  Então o ecrã mostra o relatório dessa importação, como na história "Ver o relatório de importação"

### Cenário AC-5: Filtro com a lista atualizada
  Dado que o filtro por fornecedor está aplicado
  E uma nova importação desse fornecedor foi confirmada
  Quando o gestor atualiza a lista
  Então a nova importação aparece na lista filtrada
  E o filtro continua aplicado

### Cenário AC-6: Sem importações
  Dado que ainda não existe nenhuma importação
  Quando o gestor abre o ecrã de relatórios de importação
  Então a lista fica vazia
  E o ecrã mostra uma mensagem a indicar que não há importações
  E a caixa de escolha mostra só "Todos"

## Critérios de aceite (checklist)

- [ ] AC-1: Escolher um fornecedor na caixa mostra só as importações desse fornecedor.
- [ ] AC-2: A caixa lista só os fornecedores com importações, pelo nome, com "Todos" por defeito.
- [ ] AC-3: Escolher "Todos" volta a mostrar todas as importações.
- [ ] AC-4: Uma importação da lista filtrada abre o seu relatório.
- [ ] AC-5: Atualizar a lista mantém o filtro e inclui as novas importações.
- [ ] AC-6: Sem importações, a lista é vazia com mensagem e a caixa mostra só "Todos".

## Decisões e porquê

- G18, uma ComboBox com "Todos": o pedido é o histórico por fornecedor. Uma lista evita erros de escrita. Até a história de importação (S1a) existir, o filtro usa `supplier_name` como alternativa. Mostra o nome (`Name`) e usa a chave `PartyIdentifier` (G2: dois fornecedores podem ter o mesmo nome).

## Notas

Origem: feedback do professor F4 (`sprint-09-refinement.md`, linha S9). Esta história é só o incremento do filtro.

Decisão G18 (2026-12-12, decisão da equipa, não confirmada pelo professor): o filtro é uma caixa de escolha (ComboBox) com os fornecedores que têm importações. Mostra o nome (`Name`) e usa a chave `PartyIdentifier`. "Todos" é o valor por defeito. Não há texto livre nem filtro por datas.

Dependência: S1a (`PartyIdentifier` vem do formato `Order`, G2). Antes da S1a, o filtro usa `supplier_name`.

`story-ver-relatorio-importacao` (RF-28, aprovada) NÃO cobre o histórico por fornecedor: os seus AC-1 a AC-4 tratam do relatório de uma importação escolhida e do ecrã de relatórios com a lista completa. Esta história cita-a e não a altera. O AC-4 desta história reutiliza o comportamento do AC-4 dessa história.

Refinamento (2026-12-12): a dependência da S1a é suave. A história é construível já com `supplier_name`, por isso passa em "Independente". A S1a (H4Y-195) está no mesmo sprint 09 com outro dono. Esta história usa `supplier_name` e não espera por ela. A troca para `PartyIdentifier` faz-se depois da S1a.

Implementação (2026-12-17, decisão da equipa, utilizador antonioprmartinho, não confirmada pelo professor): a S1a (H4Y-195) já está no main, por isso o filtro usa logo o `PartyIdentifier`. A tabela `stock_imports` não guardava o `PartyIdentifier`, por isso `database/v27-alter-stock-imports-supplier-party.sql` junta a coluna `supplier_party_id` (NULL nas importações antigas). Uma importação sem `PartyIdentifier` usa o nome do fornecedor como chave. A caixa mostra o nome da importação mais recente de cada fornecedor. Quando dois fornecedores têm o mesmo nome, a caixa mostra o `PartyIdentifier` depois do nome, por exemplo "ProductHero (11PT920)" (teste na UI com a base de dados local, 2026-12-17). A coluna "Fornecedor" da lista usa a mesma regra, por isso em "Todos" duas importações de fornecedores com o mesmo nome não ficam iguais (revisão do PR #111, 2026-12-18). O filtro corre no serviço (`StockService.listImports(user, supplierKey)`). Testes com `@Tag("H4Y-203-AC-n")`.

points_suggested: 2
reference: Ver o relatório de importação (3)
compared: smaller
reasoning: Incremento sobre o ecrã e a lista que já existem. Uma caixa de escolha, uma consulta dos fornecedores e um filtro. Regras simples; o AC-4 reutiliza o relatório existente. A dependência da S1a é suave.
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: antonioprmartinho. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer update after grill-me, Claude Code (claude-sonnet-5-5), 2026-12-12; refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12; H4Y-203 implementation note, Claude Code (claude-opus-5-5), 2026-12-17; H4Y-203 party id in the supplier column, Claude Code (claude-opus-5-5), 2026-12-18. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
