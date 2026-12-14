---
type: story
summary: Importar a encomenda do fornecedor e dar entrada no stock
parent: epic-stock-management
requirements: [RF-28, RF-29]
points: 8
points_suggested: 8
status: published
jira_key: H4Y-195
labels: [stock, xml, json, import]
sprint: 09
---

# Título: Importar a encomenda do fornecedor e dar entrada no stock

## Contexto

O professor pediu (feedback F1) que o ficheiro do fornecedor traga o valor e o IVA de cada item e que o sistema os use e os verifique. O professor deu dois ficheiros de exemplo, "Catering.json" e "ProductHero.xml", no formato Order. Hoje o código lê só um formato mais simples (raiz "delivery"), sem preço nem IVA: `StockItem`, `stock_movements`, os leitores e `docs/stock-file-format.md` não têm esses dados. Esta é a parte 1 da divisão: ler o formato Order e dar entrada no stock. O preço e o IVA ficam nas histórias seguintes.

Como gestor,
Eu quero carregar o ficheiro XML ou JSON de encomenda do fornecedor,
Para que o stock de cada item aumente com as quantidades recebidas, sem criar itens repetidos.

## Critérios de aceite

### Cenário AC-1: Caixas convertidas em unidades
  Dado que o ficheiro "ProductHero.xml" tem a linha 1 com 50 Box, contagem informativa de 500 Unit e preço de 2,51 por Box
  Quando o gestor carrega o ficheiro
  Então o stock do item "Toalha de banho 400g cinza" aumenta 500 unidades

### Cenário AC-2: Ficheiro JSON aceite com qualquer percentagem de IVA
  Dado que o ficheiro "Catering.json" tem IVA de 20% com local "FR"
  Quando o gestor carrega o ficheiro
  Então o sistema aceita a percentagem de 20%
  E a linha 1 de 10000 Unit entra no stock com 10000 unidades

### Cenário AC-3: Item novo encontrado pelo nome no primeiro vínculo
  Dado que o fornecedor "964070328" nunca foi importado
  E o ficheiro "Catering.json" tem as linhas 2 e 3 com a descrição "Pão Campagne Francês" e os códigos "13576129" e "659985100"
  Quando o gestor carrega o ficheiro
  Então o sistema cria um só item "Pão Campagne Francês"
  E guarda os dois códigos como vínculo desse fornecedor ao item
  E o stock do item aumenta 200 unidades

### Cenário AC-4: Item conhecido encontrado pelo fornecedor e código
  Dado que o fornecedor "11PT920" e o código "PZ-1989" já estão ligados a um item
  Quando o gestor carrega um ficheiro com esse fornecedor e esse código, com outra descrição
  Então o sistema usa o item já ligado
  E não cria um item novo

### Cenário AC-5: Mesmo produto de dois fornecedores é um só item
  Dado que o item "Pão Campagne Francês" existe por outro fornecedor
  Quando o gestor carrega um ficheiro de um fornecedor novo com a descrição "pão campagne francês"
  Então o sistema liga o novo fornecedor e o novo código ao item existente
  E o item mantém um só stock

### Cenário AC-6: Mesmo item duas vezes no ficheiro soma as quantidades
  Dado que um ficheiro tem duas linhas do mesmo item, a primeira com 100 unidades e a segunda com 50 unidades
  Quando o gestor carrega o ficheiro
  Então o stock do item aumenta 150 unidades

### Cenário AC-7: Formato antigo recusado
  Dado que o ficheiro tem a raiz "delivery" do formato antigo
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro
  E mostra a mensagem "Formato do ficheiro não suportado. Use o formato Order (Header, SupplierParty, Line)."
  E o stock não muda

### Cenário AC-8: Campo obrigatório em falta recusa o ficheiro todo
  Dado que a linha 2 do ficheiro não tem o preço por unidade
  E as outras linhas são válidas
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "Campo em falta na linha 2: PricePerUnit."
  E o stock não muda

### Cenário AC-9: Quantidade inválida recusa o ficheiro todo
  Dado que a linha 3 tem quantidade 0
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "A quantidade da linha 3 tem de ser maior que zero."
  E o stock não muda

### Cenário AC-10: Número mal formado recusa o ficheiro todo
  Dado que a linha 3 tem a quantidade "abc"
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "A quantidade da linha 3 não é um número válido."
  E o stock não muda

### Cenário AC-11: Caixa sem contagem em unidades recusa o ficheiro
  Dado que a linha 1 tem UOM "Box" e não tem contagem informativa em "Unit"
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "A linha 1 tem unidade Box sem contagem em Unit."
  E o stock não muda

### Cenário AC-12: Moeda diferente de EUR recusa o ficheiro
  Dado que a linha 2 tem a moeda "USD"
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo
  E mostra a mensagem "A moeda da linha 2 tem de ser EUR."
  E o stock não muda

## Critérios de aceite (checklist)

- [ ] AC-1: 50 Box entram como 500 unidades
- [ ] AC-2: JSON com IVA 20% e local FR é aceite e a linha entra no stock
- [ ] AC-3: Mesmo nome com dois códigos dá um só item e dois vínculos
- [ ] AC-4: Fornecedor e código já ligados usam o item existente
- [ ] AC-5: Mesmo produto de dois fornecedores é um só item e um só stock
- [ ] AC-6: Mesmo item duas vezes no ficheiro soma as quantidades
- [ ] AC-7: Formato antigo é recusado com mensagem e o stock não muda
- [ ] AC-8: Campo obrigatório em falta recusa o ficheiro todo com mensagem
- [ ] AC-9: Quantidade 0 recusa o ficheiro todo com mensagem
- [ ] AC-10: Número mal formado recusa o ficheiro todo com mensagem
- [ ] AC-11: Box sem contagem em Unit recusa o ficheiro todo com mensagem
- [ ] AC-12: Moeda diferente de EUR recusa o ficheiro todo com mensagem

## Decisões e porquê

- G1, o formato Order substitui o antigo: há um só caminho no código. O formato antigo não traz preço nem IVA. Os ficheiros de exemplo do professor (Catering.json, ProductHero.xml) usam Order.
- G2, `PartyIdentifier` é a chave do fornecedor: dois fornecedores podem ter o mesmo nome. A morada e o país não são usados por nenhum requisito, por isso não se guardam.
- G3, o item é encontrado por fornecedor + código e, se o par for novo, pelo nome: no Catering.json as linhas 2 e 3 têm o mesmo nome e códigos diferentes. O mesmo produto de fornecedores diferentes é o mesmo item e soma no mesmo stock (decisão do Tiago).
- G4, a caixa (Box) é convertida em unidades com o Count em Unit: o stock conta unidades (50 Box dão 500 un na linha 1 do ProductHero). O ficheiro já traz o total em Unit.
- G5, a unidade de stock é o enum `StockUnit {UNIT, KILOGRAM}`: a caixa (Box) nunca é guardada, porque é sempre convertida. O enum simplifica o Java.
- G7, aceita-se qualquer `TaxPercent`: o valor aceite é o que vem no ficheiro (20% FR no Catering, 23% PT no ProductHero). Uma tabela de taxas por país não está no enunciado.
- G12, um erro de estrutura recusa o ficheiro todo: sem preço, IVA ou quantidade válida não há dados para guardar. Mantém a regra atual (uma linha má recusa tudo e o stock não muda). A moeda diferente de EUR é recusada porque o hotel cobra em euros e não há câmbio no enunciado.
- G20, o mesmo item repetido no ficheiro: as quantidades somam. Fica o preço da última linha, pela mesma regra do preço mais recente.
- G22, o gestor e o rececionista importam: o RF-28 diz "staff ou o gestor". É a mesma permissão `IMPORT_STOCK` de hoje. A história do rececionista é separada porque o formato de história pede um ator.
- Q-66, a cadeia do import tem um só dono em vários sprints: a regra da equipa proíbe esperar por outra pessoa. Com o mesmo dono, ninguém espera.

## Notas

- Decisões da equipa G1 a G5, G7, G12, G20 e G22 de `.agent/drafts/sprint-09-refinement.md` (utilizador BorjaTiago, 2026-12-12). Q-59 (formato JSON) está respondida (2026-12-12), em `questions.md`. Não confirmada pelo professor: Q-10 (formato do ficheiro, resposta da equipa).
- Dividida pelo refiner (2026-12-12). Este ficheiro é a parte 1. As outras partes:
  - `story-unidade-stock-importacao`: unidade de stock (UNIT e KILOGRAM), migração das unidades antigas, conflitos de unidade. Depende desta.
  - `story-guardar-preco-iva-encomenda`: preço por unidade, IVA e local, número e data da encomenda, no item e no movimento. Depende das duas anteriores.
  - `story-verificar-iva-importacao`: verificação do IVA e avisos. Depende de `story-guardar-preco-iva-encomenda`.
- Dependências: esta história não depende de nenhuma outra e entra no sprint 09. As histórias seguintes têm o mesmo dono (Q-66): sprint 10 `story-unidade-stock-importacao`, `story-rececionista-importar-encomenda` e `story-guardar-preco-iva-encomenda`; sprint 11 `story-verificar-iva-importacao`.
- Esta parte só lê linhas com UOM Unit e Box. A linha em Kilogram fica na `story-unidade-stock-importacao` (G4).
- Ator: "gestor", por regra de um ator por história. O rececionista tem a mesma permissão `IMPORT_STOCK` (G22) e fica coberto pela `story-rececionista-importar-encomenda`.
- Documentos a mudar no mesmo PR (AGENTS.md, regra 11): `docs/stock-file-format.md` (novo formato `Order`), `docs/database/` (vínculo fornecedor-item), `docs/uml/` (leitores, linha do ficheiro).
- Histórias existentes cujos AC usam o formato antigo, sem edição aqui: `story-carregar-xml-fornecedor-gestor`, `story-carregar-xml-fornecedor-rececionista`, `story-ver-relatorio-importacao`.
- Endereço e país do fornecedor não são guardados (G2). Só o nome é mostrado.
- Mensagens de erro seguem o estilo de `StockService` ("Campo em falta no item N: campo.").

points_suggested: 8
reference: Importar ficheiro XML de stock de um fornecedor / story-carregar-xml-fornecedor-gestor (8)
compared: equal
reasoning: Dois leitores novos (XML e JSON), vínculo fornecedor-item novo na base de dados e 12 AC com recusa atómica. Mais regras que a referência, mas a divisão já retirou unidade, preço e IVA. Risco no encontro de item pelo nome.
split_needed: no

ready: true
dor_failed: []
questions: [Q-59 respondida em 2026-12-12, não bloqueia]

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer update after grill-me round 2, Claude Code (claude-sonnet-5-5), 2026-12-12; refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
