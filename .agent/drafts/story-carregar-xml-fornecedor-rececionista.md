---
type: story
summary: Carregar um ficheiro XML ou JSON de fornecedor como pessoal do hotel
parent: epic-stock-management
requirements: [RF-28]
points: 3
points_suggested: 3
status: draft
jira_key:
labels: [stock, xml, json, final-delivery]
sprint:
---

# Título: Carregar um ficheiro XML ou JSON de fornecedor como pessoal do hotel

Como rececionista,
Eu quero carregar o ficheiro XML ou JSON de uma entrega de fornecedor,
Para que o material recebido entre no stock sem esperar pelo gestor.

## Critérios de aceite

### Cenário AC-1: XML válido
  Dado que o ficheiro XML segue o formato definido pela equipa e lista só itens conhecidos
  Quando o rececionista carrega o ficheiro
  Então o sistema regista a entrada de cada item no stock com a quantidade e a data

### Cenário AC-2: Item que não está no catálogo
  Dado que o ficheiro lista itens conhecidos e um item que não está no catálogo
  Quando o rececionista carrega o ficheiro e confirma
  Então o sistema importa todos os itens
  E cria o item em falta no catálogo com a unidade do ficheiro (Q-10, Q-38)

### Cenário AC-3: Ficheiro inválido
  Dado que o ficheiro não é XML válido nem JSON válido
  Quando o rececionista carrega o ficheiro
  Então o sistema recusa o ficheiro
  E o stock não muda

### Cenário AC-4: JSON válido
  Dado que o ficheiro JSON segue as mesmas regras do ficheiro XML (Q-59) e lista só itens conhecidos
  Quando o rececionista carrega o ficheiro
  Então o sistema regista a entrada de cada item no stock com a quantidade e a data, como num ficheiro XML

### Cenário AC-5: Fluxo completo
  Dado que o rececionista está autenticado e escolhe no ecrã um ficheiro XML ou JSON com itens conhecidos e um item que não está no catálogo
  Quando lê o ficheiro e confirma a importação
  Então o serviço lê e valida o ficheiro, o stock dos itens conhecidos aumenta, o item em falta é criado, o relatório fica guardado e o ecrã mostra quantos itens foram aceites e que não há itens rejeitados

### Cenário AC-6: Pré-visualização e cancelamento
  Dado que o rececionista leu um ficheiro válido
  Quando o ecrã mostra a pré-visualização dos itens e das quantidades
  Então nada é guardado antes da confirmação
  E se o rececionista cancela, o stock não muda (UC-15)

## Critérios de aceite (checklist)

- [ ] AC-1: Um XML válido com itens conhecidos regista a entrada de cada item no stock com quantidade e data.
- [ ] AC-2: Um item que não está no catálogo é criado com a unidade do ficheiro e todos os itens são importados.
- [ ] AC-3: Um ficheiro que não é XML válido nem JSON válido é recusado e o stock não muda.
- [ ] AC-4: Um JSON válido com itens conhecidos regista a entrada de cada item no stock, como um XML.
- [ ] AC-5: O fluxo completo importa o ficheiro, cria o item em falta, guarda o relatório e mostra os itens aceites e que não há rejeitados.
- [ ] AC-6: O ecrã mostra a pré-visualização; nada é guardado antes de confirmar e cancelar não muda o stock.

## Notas
RF-28: "staff ou o gestor carrega o ficheiro". Mesma regra da história do gestor, outro ator: um item que não está no catálogo é criado, não rejeitado (Q-10, Q-38, decisão do PR #20), e há pré-visualização com confirmar ou cancelar (UC-15). Q-17. Entrega final (Q-06).
Dependências (auditoria 2026-10-16): uma forte, story-carregar-xml-fornecedor-gestor (reutiliza os leitores XML e JSON; os 3 pontos supõem essa reutilização; sprint 11 antes do sprint 12). Itens e ficheiros: dados de teste (foundation T4), sem depender das histórias do catálogo.
JSON (H4Y-84): a atualização do enunciado de 2026-11-06 (secção 2, "New stock entries") pede também ficheiros JSON, para fornecedores que não exportam XML. O ficheiro JSON segue os mesmos pressupostos e regras do ficheiro XML. Os nomes dos campos JSON ainda não são conhecidos (Q-59, aberta). A equipa volta a estimar esta história: por isso o estado voltou a draft e precisa de nova aprovação.

points_suggested: 3
reference: Importar ficheiro XML de stock de um fornecedor (8)
compared: smaller
reasoning: Reutiliza a leitura e as regras da história do gestor (que leva o custo do XML). Aqui só muda o ator e o acesso ao ecrã. Se for feita antes da do gestor, passa a 8.
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: antonioprmartinho. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-10-16; refiner, Claude Code (claude-sonnet-5-5), 2026-10-16; estimator, Claude Code (claude-sonnet-5-5), 2026-10-16; Dependências note by backlog-prioritizer, Claude Code (claude-opus-5-5), 2026-10-16; checklist by story-writer, Claude Code (claude-sonnet-5-5), 2026-10-16; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; Jira sync with Q-10, Q-38 and UC-15 (H4Y-125 to H4Y-129) by Claude Code (claude-opus-5-5), 2026-11-29. Reviewed by: pending.
