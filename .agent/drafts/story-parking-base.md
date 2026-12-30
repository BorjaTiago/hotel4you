---
type: story
summary: Ligar o sistema à API de estacionamento
parent: epic-parking
requirements: [RF-31, RF-38]
points: 8
points_suggested: 8
status: published
jira_key: H4Y-205
labels: [parking, api, manager]
sprint: 10
---

# Título: Ligar o sistema à API de estacionamento

Como gestor,
Eu quero que o estacionamento exista como extra com preço por noite e que o sistema fale com a API de estacionamento do hotel,
Para que as reservas possam ter um lugar de estacionamento.

## Critérios de aceite

### Cenário AC-1: Extra "Lugar de estacionamento" no catálogo
  Dado que o catálogo de extras não tem o extra de estacionamento
  Quando o sistema arranca com a nova versão
  Então o catálogo mostra o extra "Lugar de estacionamento" com preço por noite
  E o gestor altera o preço no ecrã de preços de extras que já existe

### Cenário AC-2: Ligação à API com credencial válida
  Dado que a credencial da API está na configuração local
  Quando o sistema pede dados à API de estacionamento
  Então o pedido leva a credencial
  E o resultado é lido e devolvido ao sistema

### Cenário AC-3: Credencial em falta
  Dado que a credencial da API não está na configuração
  Quando o sistema tenta falar com a API
  Então o sistema devolve um erro de estacionamento com uma mensagem clara
  E a mensagem não contém a credencial

### Cenário AC-4: Falha da API
  Dado que a API não responde, demora demasiado ou devolve um erro (por exemplo 401)
  Quando o sistema pede dados à API
  Então o sistema devolve sempre o mesmo tipo de erro de estacionamento
  E a mensagem e o registo não contêm a credencial nem dados pessoais

### Cenário AC-5: Só o ID do ticket fica na base de dados
  Dado que existe uma reserva
  Quando a reserva guarda o ID do ticket de estacionamento
  Então só o ID do ticket (GUID) fica guardado na reserva
  E a matrícula, as datas e o cliente do ticket não ficam guardados localmente

### Cenário AC-6: Identificador do cliente enviado à API
  Dado que um ticket é montado para um cliente
  Quando o sistema prepara os dados para a API
  Então o identificador do cliente enviado é o número interno do cliente, em texto
  E o nome e o documento do cliente não são enviados

## Critérios de aceite (checklist)

- [ ] AC-1: O extra "Lugar de estacionamento" existe com preço por noite que o gestor altera
- [ ] AC-2: Com credencial válida, o pedido à API leva a credencial e o resultado é lido
- [ ] AC-3: Sem credencial, o erro é claro e não mostra a credencial
- [ ] AC-4: Qualquer falha da API dá o mesmo erro, sem credencial nem dados pessoais
- [ ] AC-5: Só o ID do ticket (GUID) fica guardado na reserva
- [ ] AC-6: O cliente vai à API só como número interno em texto, sem nome nem documento

## Notas
- Base of the epic. All other parking stories depend on it (P17). Statement v1.2, section 1. Decisions P1, P2, P5, P7, P16 in `.agent/drafts/sprint-10-parking-grill.md` (team decision, not confirmed by the teacher).
- P1: the credential stays out of git (local config or environment variable). Never in commits or logs.
- P16 (technical scope for sub-tasks, no design here): an interface for the API and one HTTP implementation with `java.net.http` and the Jackson already in `pom.xml`. No new dependency. One exception type for all API failures. Service tests use a fake API. JSON parse tests use recorded responses with no credential and no personal data. No proxy or SQL-string tests.
- P7: one new migration with the nullable ticket ID column on reservations. The last applied is v27. v28 is planned (story-ver-codigo-cartao, and S2 of sprint 10). Take the next free number; merge order can shift it. New migration, never edit an applied file. Update `docs/database` and `docs/uml` in the same PR (AGENTS.md rule 11).
- P2: price edit reuses the existing extra-price screen. No new table.
- Open: Q-72 (teacher): auth scheme of the API is not documented. The first real call decides the header. Tests tag: `@Tag("H4Y-NN-AC-n")`.

points_suggested: 8
reference: Importar ficheiro XML de stock de um fornecedor (8)
compared: equal
reasoning: Many parts: first REST client, credential config, one error type for all failures, migration, extra seed and price reuse. New technology for the team adds risk. Q-72 (auth header) is open. Smaller than a full feature, but not a 5.
split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
