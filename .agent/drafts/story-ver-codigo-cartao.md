---
type: story
summary: Gestor vê o código de acesso e o número de cada cartão na lista de cartões
parent: epic-magnetic-card-access
requirements: [RF-16, RF-01, RNF-02]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-218
labels: [manager, card, security-risk]
sprint: 10
---

# Título: Gestor vê o código de acesso e o número de cada cartão na lista de cartões

## Contexto

Pedido do utilizador (2026-12-19): "Ao consultar o cartão ser possível ver o código e não apenas o número". A lista de todos os cartões (H4Y-202) mostra só o número. O código de acesso é guardado só como hash (`access_code_hash` em `JdbcCardRepository`) e o login compara com o hash. Por isso o código não se pode mostrar.

Como gestor,
Eu quero ver o código de acesso junto do número de cada cartão na lista de cartões,
Para que eu possa dar ao cliente o número e o código de um cartão sem emitir outro.

## Critérios de aceite

### Cenário AC-1: Número e código na lista
  Dado que existem cartões com código de acesso guardado
  Quando o gestor abre a lista de cartões
  Então cada linha mostra o número e o código de acesso do cartão

### Cenário AC-2: Cartão novo mostra o código
  Dado que a receção fez um check-in e o sistema emitiu um cartão novo
  Quando o gestor abre a lista de cartões
  Então a linha do cartão novo mostra o número e o código que o cliente recebeu

### Cenário AC-3: Cartão antigo sem código legível
  Dado que existe um cartão emitido antes desta mudança, com o código guardado só como hash
  Quando o gestor abre a lista de cartões
  Então a linha desse cartão mostra "—" no lugar do código
  E o cartão continua a funcionar no login com o código que o cliente já tem

### Cenário AC-4: Login com o código novo
  Dado que existe um cartão com código legível guardado
  Quando o cliente inicia sessão com o número e o código corretos
  Então o sistema aceita o login
  E com um código errado o sistema recusa com a mesma mensagem de sempre

### Cenário AC-5: Utilizador sem permissão
  Dado que o utilizador não é gestor
  Quando o utilizador tenta abrir a lista de cartões
  Então o sistema recusa o acesso
  E não mostra nenhum código

## Critérios de aceite (checklist)

- [ ] AC-1: A lista de cartões mostra o número e o código de cada cartão.
- [ ] AC-2: Um cartão novo mostra o código que o cliente recebeu.
- [ ] AC-3: Um cartão antigo só com hash mostra "—" e continua a funcionar no login.
- [ ] AC-4: O login aceita o código certo e recusa o errado com a mesma mensagem.
- [ ] AC-5: Quem não é gestor não vê a lista nem nenhum código.

## Notas

- Q-67 (respondida): decisão da equipa (BorjaTiago, 2026-12-19), não confirmada pelo professor. A equipa aceita o risco: o código fica legível na base de dados, e fica contra o espírito do RNF-02 (dados críticos cifrados). O risco é só para o código do cartão, não para as palavras-passe dos utilizadores.
- Âmbito técnico (para as sub-tarefas, sem desenho aqui): uma nova migração (próxima livre: `v28`, depois de `database/v27-alter-stock-imports-supplier-party.sql`) acrescenta uma coluna com o código legível; o login passa a usar essa coluna; cartões antigos só com hash mostram "—" até haver um cartão ou um código novo (escolha da equipa, ver AC-3). Atualizar `docs/database` e `docs/uml` no mesmo PR (AGENTS.md regra 11). A nova migração é uma emenda: não se edita um ficheiro já aplicado.
- Ponto para o refinamento: a equipa decide se a lista mostra o código também dos cartões mestres. Por defeito, sim, na mesma lista.
- Dependência: H4Y-202 (`story-gestor-consultar-cartoes`), já feita. Q-63 (cópia dos dados do cartão) tem o mesmo risco aceite.

- points_suggested: 5
- reference: Lista de todos os cartões, H4Y-202 (5)
- compared: equal
- reasoning: Migração v28 com coluna nova, mudança no login, na emissão do cartão e na lista, mais docs/database e docs/uml. Cartões antigos mostram "—". Dados, lógica e GUI juntos, com risco de segurança já aceite.
- split_needed: no

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19; estimator, Claude Code (claude-sonnet-5-5), 2026-12-19; jira publish by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
