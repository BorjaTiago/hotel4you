---
type: story
summary: Carregar um ficheiro XML ou JSON de fornecedor
parent: epic-stock-management
requirements: [RF-28]
points: 8
points_suggested: 8
status: draft
jira_key:
labels: [stock, xml, json, final-delivery]
sprint:
---

# Título: Carregar um ficheiro XML ou JSON de fornecedor

Como gestor,
Eu quero carregar o ficheiro XML ou JSON de uma entrega de fornecedor,
Para que o material da entrega entre no stock.

## Critérios de aceite

### Cenário AC-1: XML válido
  Dado que o ficheiro XML segue o formato definido pela equipa e lista só itens conhecidos
  Quando o gestor carrega o ficheiro
  Então o sistema regista a entrada de cada item no stock com a quantidade e a data
  E mostra que a importação terminou

### Cenário AC-2: Item que não está no catálogo
  Dado que o ficheiro lista itens conhecidos e um item que não está no catálogo
  Quando o gestor carrega o ficheiro e confirma
  Então o sistema importa todos os itens
  E cria o item em falta no catálogo com a unidade do ficheiro (Q-10, Q-38)

### Cenário AC-3: Ficheiro inválido
  Dado que o ficheiro não é XML válido nem JSON válido, ou não segue o formato
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro
  E o stock não muda

### Cenário AC-4: Perfil sem permissão
  Dado que o utilizador é um funcionário do restaurante
  Quando tenta carregar um ficheiro XML ou JSON
  Então o sistema recusa a operação

### Cenário AC-5: JSON válido
  Dado que o ficheiro JSON segue as mesmas regras do ficheiro XML (Q-59) e lista só itens conhecidos
  Quando o gestor carrega o ficheiro
  Então o sistema regista a entrada de cada item no stock com a quantidade e a data, como num ficheiro XML
  E mostra que a importação terminou

### Cenário AC-6: Formato desconhecido
  Dado que o nome do ficheiro não termina em .xml nem em .json
  Quando o gestor carrega o ficheiro
  Então o sistema recusa o ficheiro
  E o stock não muda

### Cenário AC-7: Fluxo completo
  Dado que o gestor está autenticado e escolhe no ecrã um ficheiro XML ou JSON com itens conhecidos e um item que não está no catálogo
  Quando lê o ficheiro e confirma a importação
  Então o serviço lê e valida o ficheiro, o stock dos itens conhecidos aumenta, o item em falta é criado, o relatório fica guardado e o ecrã mostra quantos itens foram aceites e que não há itens rejeitados

### Cenário AC-8: Pré-visualização e cancelamento
  Dado que o gestor leu um ficheiro válido
  Quando o ecrã mostra a pré-visualização dos itens e das quantidades
  Então nada é guardado antes da confirmação
  E se o gestor cancela, o stock não muda (UC-15)

## Critérios de aceite (checklist)

- [ ] AC-1: Um XML válido com itens conhecidos regista a entrada de cada item no stock e mostra que a importação terminou.
- [ ] AC-2: Um item que não está no catálogo é criado com a unidade do ficheiro e todos os itens são importados.
- [ ] AC-3: Um ficheiro XML ou JSON inválido, ou fora do formato, é recusado e o stock não muda.
- [ ] AC-4: O funcionário do restaurante não consegue carregar ficheiros XML nem JSON.
- [ ] AC-5: Um JSON válido com itens conhecidos regista a entrada de cada item no stock, como um XML.
- [ ] AC-6: Um ficheiro que não termina em .xml nem em .json é recusado e o stock não muda.
- [ ] AC-7: O fluxo completo importa o ficheiro, cria o item em falta, guarda o relatório e mostra os itens aceites e que não há rejeitados.
- [ ] AC-8: O ecrã mostra a pré-visualização; nada é guardado antes de confirmar e cancelar não muda o stock.

## Notas
O fornecedor não faz login (Q-17). Um ficheiro válido importa todos os itens; um item que não está no catálogo é criado, não rejeitado (Q-10, Q-38, decisão do PR #20). Um item do catálogo (mesmo nome, sem distinguir maiúsculas) mantém a sua unidade. Um item inválido recusa o ficheiro inteiro. Pré-visualização com confirmar ou cancelar (UC-15, feedback do professor de 2026-10-30, Jira H4Y-8). A equipa define o formato XML (o exemplo do enunciado não está no texto): o formato fica documentado nesta história/entrega, sem história própria. O relatório: ver história "Ver o relatório de importação". Entrega final (Q-06). Dependências (auditoria 2026-10-16): nenhuma forte. Construir e testar sozinha: itens de catálogo de teste e ficheiros XML de teste válido, com item desconhecido e inválido (foundation T4). Esta história é dona dos leitores (`StockFileReader`, com `XmlStockFileReader` e `JsonStockFileReader`, ver `docs/uml/class-diagram.md`) e guarda a importação (`stock_imports`, com `file_format`); story-carregar-xml-fornecedor-rececionista reutiliza-os.
JSON (H4Y-84): a atualização do enunciado de 2026-11-06 (secção 2, "New stock entries") pede também ficheiros JSON, para fornecedores que não exportam XML. O ficheiro JSON segue os mesmos pressupostos e regras do ficheiro XML. Os nomes dos campos JSON ainda não são conhecidos (Q-59, aberta). A equipa volta a estimar esta história: por isso o estado voltou a draft e precisa de nova aprovação.

points_suggested: 8
reference: Importar ficheiro XML de stock de um fornecedor (8)
compared: equal
reasoning: Define o formato XML, valida o ficheiro, trata itens conhecidos e desconhecidos e grava vários movimentos. Seletor de ficheiro na GUI. Pouco desconhecido: o formato é decisão da equipa.
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: antonioprmartinho. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-10-16; refiner, Claude Code (claude-sonnet-5-5), 2026-10-16; estimator, Claude Code (claude-sonnet-5-5), 2026-10-16; Dependências note by backlog-prioritizer, Claude Code (claude-opus-5-5), 2026-10-16; checklist by story-writer, Claude Code (claude-sonnet-5-5), 2026-10-16; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; Jira sync with Q-10, Q-38 and UC-15 (H4Y-125 to H4Y-129) by Claude Code (claude-opus-5-5), 2026-11-29. Reviewed by: pending.
