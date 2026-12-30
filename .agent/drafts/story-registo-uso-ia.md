---
type: story
summary: Registo central do uso de IA com quem, quando, porquê, o que foi feito e modelo
parent: epic-engineering-quality
requirements: [RNF-25, RNF-09, RNF-10]
points: 3
points_suggested: 3
status: published
jira_key: H4Y-220
labels: [process, docs, ai-use]
sprint: 11
---

# Título: Registo central do uso de IA com quem, quando, porquê, o que foi feito e modelo

## Contexto

Hoje a referência ao uso de IA é uma linha no fim de cada documento. Quase todos os testes são feitos com IA, com TDD, e essa linha não mostra isso. O utilizador pediu: quem, quando, porquê, o que foi feito, modelo; e não só nos documentos. A regra 8 de `AGENTS.md` mantém a proibição de mencionar IA dentro do código-fonte.

Como membro da equipa (Team Leader),
Eu quero um registo central onde cada uso de IA fica com quem, quando, porquê, o que foi feito e o modelo,
Para que a equipa mostre ao professor, num só sítio, como usa a IA em documentos, diagramas, testes e código.

## Critérios de aceite

### Cenário AC-1: Registo central existe
  Dado que a equipa usa IA num trabalho
  Quando o membro abre o registo `docs/ai-usage.md`
  Então o registo tem uma linha por uso com quem (conta do GitHub), quando (data), porquê, o que foi feito, modelo (ferramenta e modelo) e artefacto (chave da história, PR e ficheiros)

### Cenário AC-2: Cobre testes e código
  Dado que um membro usou IA para escrever testes ou código
  Quando o membro regista o uso
  Então o registo tem uma linha com o artefacto de testes ou de código
  E o código-fonte não leva nenhuma menção a IA

### Cenário AC-3: Rodapé curto nos documentos
  Dado que um documento é criado ou editado depois desta mudança
  Quando o membro escreve o rodapé
  Então o rodapé tem "Created by", "Updated by" e "Reviewed by" e uma ligação para `docs/ai-usage.md`
  E os rodapés antigos não são reescritos

### Cenário AC-4: Regras e políticas atualizadas
  Dado que a regra 8 de `AGENTS.md` descreve o rodapé antigo
  Quando esta história fica concluída
  Então `AGENTS.md` (regra 8), `story-format.md`, `definition-of-done.md` e `diagrams.md` descrevem o registo central e o rodapé curto

### Cenário AC-5: Falta uma linha no registo
  Dado que um PR traz trabalho feito com IA
  Quando o Team Leader valida a história contra a definição de pronto
  Então a história não passa se o uso de IA não tiver linha no registo

## Critérios de aceite (checklist)

- [ ] AC-1: `docs/ai-usage.md` tem uma linha por uso com quem, quando, porquê, o que foi feito, modelo e artefacto.
- [ ] AC-2: O registo cobre testes e código, e o código-fonte continua sem menção a IA.
- [ ] AC-3: O rodapé novo é curto e liga ao registo; os rodapés antigos não mudam.
- [ ] AC-4: `AGENTS.md` regra 8, `story-format.md`, `definition-of-done.md` e `diagrams.md` descrevem o novo processo.
- [ ] AC-5: A definição de pronto recusa uma história com uso de IA sem linha no registo.

## Notas

- Q-69 (aberta): o professor aceita o registo central como a referência de IA do código de conduta (RNF-25)? A equipa avança como proposta. Se o professor recusar, volta ao rodapé em cada documento. Pergunta para o professor.
- Pedido do utilizador (BorjaTiago, 2026-12-19): "Quem, quando, por que, o que foi feito, modelo. E não somente docs em si, porque hoje 100% dos testes basicamente fazemos com AI, então usamos muito com TDD, então era ver algo de demonstrar que estamos usando". Decisão da equipa, não confirmada pelo professor.
- Ficheiros a mudar nesta história: `docs/ai-usage.md` (novo), `AGENTS.md`, `.agent/policies/story-format.md`, `.agent/policies/definition-of-done.md`, `.agent/policies/diagrams.md`.
- Sem código. Sem passo de testes (história só de documentos).
- A referência continua só nos documentos. Nenhuma menção a IA no código-fonte nem nas mensagens de commit (regras 8 e 10 de `AGENTS.md`).
- Não substitui as linhas de IA já escritas; apenas os documentos novos ou editados usam o rodapé curto.

- points_suggested: 3
- reference: Registar um cliente (3)
- compared: equal
- reasoning: Só documentos, sem código e sem testes. Um ficheiro novo e quatro ficheiros de regras a mudar, com redação cuidada. Esforço médio, risco baixo. Q-69 aberta pode mudar o desenho.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
