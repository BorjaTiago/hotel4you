---
type: story
summary: Ver o relatório de importação
parent: epic-stock-management
requirements: [RF-28]
points: 3
points_suggested: 3
status: approved
jira_key:
labels: [stock, xml, json, final-delivery]
sprint:
---

# Título: Ver o relatório de importação

Como gestor,
Eu quero ver o relatório de uma importação de um ficheiro XML ou JSON,
Para que eu saiba que itens entraram, com que quantidades, quem carregou o ficheiro e quando.

## Critérios de aceite

### Cenário AC-1: Relatório com item novo no catálogo
  Dado que uma importação teve 3 itens do catálogo e 1 item que não estava no catálogo
  Quando o gestor abre o relatório dessa importação
  Então o relatório lista os 4 itens importados com as quantidades
  E mostra que não há itens rejeitados (o item em falta foi criado, Q-10, Q-38)

### Cenário AC-2: Relatório sem rejeitados
  Dado que uma importação importou todos os itens
  Quando o gestor abre o relatório
  Então o relatório mostra os itens importados
  E mostra que não há itens rejeitados

### Cenário AC-3: Importação inexistente
  Dado que não existe a importação pedida
  Quando o gestor tenta abrir o relatório
  Então o sistema indica que a importação não existe

### Cenário AC-4: Fluxo completo
  Dado que o gestor carregou e confirmou um ficheiro com itens do catálogo e um item que não estava no catálogo
  Quando abre o ecrã de relatórios pelo menu principal e escolhe essa importação
  Então o ecrã lê o relatório guardado na base de dados e mostra o fornecedor, a data e hora, o formato, quem carregou o ficheiro e os itens importados com as quantidades
  E indica que não há itens rejeitados

## Critérios de aceite (checklist)

- [ ] AC-1: O relatório lista todos os itens importados, também o item que foi criado no catálogo, e mostra que não há rejeitados.
- [ ] AC-2: Sem rejeitados, o relatório mostra os itens importados e indica que não há itens rejeitados.
- [ ] AC-3: Para uma importação inexistente, o sistema indica que a importação não existe.
- [ ] AC-4: O ecrã de relatórios, aberto pelo menu, mostra o relatório guardado da importação escolhida.

## Notas
Q-10 e Q-38 (decisão do PR #20): um ficheiro válido importa todos os itens e um item em falta é criado, por isso o relatório não tem itens rejeitados. O rececionista também vê os relatórios (permissão IMPORT_STOCK). O relatório é o mesmo para um ficheiro XML e para um ficheiro JSON (atualização do enunciado de 2026-11-06, H4Y-84, Q-59); os critérios não mudam. Dependências (auditoria 2026-10-16): nenhuma forte. Construir e testar sozinha: importações de teste próprias, com e sem itens novos no catálogo (foundation T4, tabela `stock_imports` do esquema H4Y-10). Entrega final (Q-06).

points_suggested: 3
reference: Registar um cliente (3)
compared: equal
reasoning: Guarda o resultado de cada importação (itens e rejeitados) e mostra num ecrã. Exige tabelas novas de importação. Lógica de leitura simples.
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: antonioprmartinho. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-10-16; refiner, Claude Code (claude-sonnet-5-5), 2026-10-16; estimator, Claude Code (claude-sonnet-5-5), 2026-10-16; Dependências note by backlog-prioritizer, Claude Code (claude-opus-5-5), 2026-10-16; checklist by story-writer, Claude Code (claude-sonnet-5-5), 2026-10-16; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; Jira sync with Q-10, Q-38 and UC-15 (H4Y-125 to H4Y-129) by Claude Code (claude-opus-5-5), 2026-11-29. Reviewed by: pending.
