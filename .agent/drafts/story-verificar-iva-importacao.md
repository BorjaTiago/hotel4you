---
type: story
summary: Verificar o IVA da encomenda e mostrar avisos antes de importar
parent: epic-stock-management
requirements: [RF-28, RF-29]
points: 8
points_suggested: 8
status: published
jira_key: H4Y-198
labels: [stock, xml, json, vat, warnings]
sprint: 11
---

# Título: Verificar o IVA da encomenda e mostrar avisos antes de importar

## Contexto

O professor pediu (feedback F1) que o sistema verifique se os valores do IVA do ficheiro do fornecedor estão corretos e que deixe notificado o que não bate certo. Hoje a importação não tem preço, IVA nem verificação, e o relatório de importação não tem avisos. No ficheiro de exemplo "ProductHero.xml" a linha 2 tem um IVA de 160,51, mas 698,00 × 23% dá 160,54. Esta é a parte 4 da divisão, a última: verificação em 3 passos, diálogo de avisos e aviso de encomenda repetida.

Como gestor,
Eu quero que o sistema verifique os valores e o IVA do ficheiro do fornecedor e me mostre as diferenças antes de importar,
Para que eu decida se importo ou descarto uma encomenda com valores que não batem certo.

## Critérios de aceite

### Cenário AC-1: Ficheiro sem diferenças importa sem diálogo
  Dado que todas as linhas de "Catering.json" cumprem os 3 passos da verificação
  Quando o gestor carrega o ficheiro
  Então o sistema importa sem mostrar o diálogo de avisos
  E a importação não fica marcada "com avisos"

### Cenário AC-2: Arredondamento ao cêntimo, metade para cima
  Dado que a linha 1 de "ProductHero.xml" tem início 125,50 e IVA 23%
  Quando o gestor carrega o ficheiro
  Então o IVA esperado é 28,87 (28,865 arredondado para cima)
  E a linha 1 não gera aviso

### Cenário AC-3: IVA diferente do esperado gera aviso
  Dado que a linha 2 de "ProductHero.xml" tem início 698,00, IVA 23% e valor do IVA 160,51
  E o total da linha 2 é 858,54
  Quando o utilizador carrega o ficheiro
  Então o sistema mostra um diálogo com dois avisos para a linha 2
  E o aviso do passo 2 indica o valor do ficheiro 160,51 e o valor esperado 160,54
  E o aviso do passo 3 indica o valor do ficheiro 858,54 e o valor esperado 858,51 (698,00 + 160,51)
  E o diálogo oferece "Importar tudo" e "Descartar"

### Cenário AC-4: Quantidade vezes preço diferente do início
  Dado que uma linha tem 10000 Unit a 0,25 e início 2400,00
  Quando o gestor carrega o ficheiro
  Então o aviso do passo 1 indica o valor do ficheiro 2400,00 e o valor esperado 2500,00

### Cenário AC-5: Início mais IVA diferente do total da linha
  Dado que uma linha tem início 212,00, IVA 42,40 e total da linha 254,00
  Quando o gestor carrega o ficheiro
  Então o aviso do passo 3 indica o valor do ficheiro 254,00 e o valor esperado 254,40

### Cenário AC-6: Importar tudo guarda os valores do ficheiro e os avisos
  Dado que o diálogo mostra um ou mais avisos
  Quando o gestor escolhe "Importar tudo"
  Então o sistema guarda os valores do ficheiro como estão, sem os corrigir
  E guarda os avisos com a importação
  E os avisos aparecem no relatório da importação
  E o histórico de importações marca essa importação "com avisos"

### Cenário AC-7: Descartar não guarda nada
  Dado que o diálogo mostra um ou mais avisos
  Quando o gestor escolhe "Descartar"
  Então o sistema não importa nenhuma linha
  E o stock e o histórico não mudam

### Cenário AC-8: Encomenda repetida gera aviso no mesmo diálogo
  Dado que o fornecedor "11PT920" já tem uma importação com o número de encomenda "OC56974"
  Quando o utilizador carrega outra vez um ficheiro com esse fornecedor e esse número
  Então o diálogo mostra um aviso de encomenda repetida
  E o gestor pode escolher "Importar tudo" ou "Descartar"

### Cenário AC-9: Encomenda descartada não conta como repetida
  Dado que um ficheiro com fornecedor "11PT920" e número "OC56974" foi descartado
  Quando o utilizador carrega outra vez o mesmo ficheiro
  Então o diálogo não mostra aviso de encomenda repetida

### Cenário AC-10: Erro de estrutura não chega ao diálogo
  Dado que o ficheiro tem uma linha sem a percentagem de IVA
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro todo sem mostrar o diálogo de avisos
  E mostra a mensagem "Campo em falta na linha 2: TaxPercent."
  E o stock não muda

## Critérios de aceite (checklist)

- [ ] AC-1: Ficheiro sem diferenças importa sem diálogo e sem marca "com avisos"
- [ ] AC-2: IVA é arredondado ao cêntimo, metade para cima (28,865 dá 28,87)
- [ ] AC-3: Linha 2 gera dois avisos: IVA 160,51 contra 160,54 e total 858,54 contra 858,51
- [ ] AC-4: Passo 1 (quantidade x preço) gera aviso com valor do ficheiro e esperado
- [ ] AC-5: Passo 3 (início + IVA) gera aviso com valor do ficheiro e esperado
- [ ] AC-6: "Importar tudo" guarda valores do ficheiro, avisos e marca "com avisos"
- [ ] AC-7: "Descartar" não muda stock nem histórico
- [ ] AC-8: Fornecedor e número de encomenda repetidos geram aviso, e o gestor pode importar
- [ ] AC-9: Encomenda descartada não conta como repetida
- [ ] AC-10: Erro de estrutura recusa o ficheiro sem diálogo

## Decisões e porquê

- G8 e G19, verificação em 3 passos ao cêntimo, metade para cima, com o passo 3 a usar o IVA do ficheiro: o feedback do professor pede verificar se os valores do IVA da importação estão corretos. O ficheiro arredonda metade para cima (1499,50 × 23% = 344,885 dá 344,89). O passo 3 verifica se o ficheiro é coerente consigo mesmo. Exemplo: ProductHero linha 2 (160,51 contra 160,54; 858,54 contra 858,51).
- G9, aviso com "Importar tudo" ou "Descartar", guardando os valores do ficheiro: o pedido é "deixar notificado" e não bloquear a entrega. O utilizador decide. O histórico marca a importação "com avisos" para o gestor ver depois.
- G10 e G21, uma encomenda repetida avisa mas deixa importar, e só conta importações guardadas: evita duplicar stock por engano sem impedir uma reentrega real. Uma importação descartada não fica na base de dados.
- G12, um erro de estrutura recusa o ficheiro e não chega ao diálogo: sem os dados obrigatórios não há valores para verificar.
- G22, o gestor e o rececionista importam: o RF-28 diz "staff ou o gestor", com a mesma permissão `IMPORT_STOCK` de hoje. Os avisos guardados aparecem no relatório da importação.

## Notas

- Decisões da equipa G8, G9, G10, G19, G21 e G22 de `.agent/drafts/sprint-09-refinement.md` (utilizador BorjaTiago, 2026-12-12). Q-59 está respondida (2026-12-12). Não confirmada pelo professor: Q-10.
- Depende de `story-importar-encomenda-preco-iva` (leitura) e `story-guardar-preco-iva-encomenda` (guarda do preço, IVA e número da encomenda). Sprint 11, com o mesmo dono (Q-66).
- Ator: "gestor", por regra de um ator por história (`story-format.md`). O rececionista tem a mesma permissão `IMPORT_STOCK` (G22) e fica coberto pela `story-rececionista-importar-encomenda`.
- Mensagem de aviso, no estilo de `StockService`: "Linha 2: IVA do ficheiro 160,51, esperado 160,54." (passo 1: quantidade x preço, passo 2: IVA, passo 3: total).
- Documentos a mudar no mesmo PR (AGENTS.md, regra 11): `docs/stock-file-format.md` (verificação e avisos), `docs/database/` (avisos guardados com a importação, marca "com avisos"), `docs/uml/` (verificação e avisos).
- Histórias existentes cujos AC usam o formato antigo, sem edição aqui: `story-carregar-xml-fornecedor-gestor`, `story-carregar-xml-fornecedor-rececionista`, `story-ver-relatorio-importacao`.
- Sem pontos em aberto. G19 fecha o passo 3, G21 fecha o aviso repetido e G22 fecha onde se veem os avisos.

points_suggested: 8
reference: Importar ficheiro XML de stock de um fornecedor / story-carregar-xml-fornecedor-gestor (8)
compared: equal
reasoning: Três passos de verificação com arredondamento, diálogo novo com duas ações, avisos guardados e mostrados no relatório e no histórico, e aviso de encomenda repetida. Dez AC em lógica, dados e GUI. Está no limite de 8.
split_needed: no

ready: true
dor_failed: []
questions: [Q-59 respondida em 2026-12-12, não bloqueia]

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer update after grill-me round 2, Claude Code (claude-sonnet-5-5), 2026-12-12; refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
