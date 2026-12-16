---
type: story
summary: Ver entradas e sugestões/reclamações da reserva num menu lateral
parent: epic-guest-support
requirements: [RF-27, RF-01, RF-19]
points: 5
points_suggested: 5
status: published
jira_key: H4Y-201
labels: [client, feedback, card-login]
sprint: 09
---

# Título: Ver entradas e sugestões/reclamações da reserva num menu lateral

## Contexto

O professor pediu (feedback F8 e F10) que o cliente, depois de entrar com o cartão, tenha um menu lateral e veja as sugestões e reclamações da sua reserva. Hoje `CardLoginController` abre só o ecrã `my-card.fxml`, sem menu lateral. A reclamação já tem ligação à reserva (base de dados v23, H4Y-192), e em `origin/main` existem `FeedbackRepository.findByType`, `FeedbackService.list` (só para funcionários) e as páginas `complaints.fxml` e `suggestions.fxml` (H4Y-193). Falta uma consulta por reserva e um caminho de permissão para o cliente.

Como cliente,
Eu quero, depois de entrar com o meu cartão, ter um menu lateral com "Entradas" e "Sugestões/Reclamações",
Para que eu veja as passagens do meu cartão e as sugestões e reclamações da minha reserva.

## Critérios de aceite

### Cenário AC-1: Menu lateral com duas opções após o login
  Dado que o cliente tem um cartão ativo com número e código de acesso válidos
  Quando o cliente entra com o cartão
  Então o sistema mostra um menu lateral com as opções "Entradas" e "Sugestões/Reclamações"
  E não mostra nenhum menu de funcionário

### Cenário AC-2: Opção Entradas mostra as passagens do cartão
  Dado que o cliente entrou com o cartão
  E o cartão tem passagens registadas
  Quando o cliente escolhe "Entradas"
  Então o sistema mostra a lista de locais e a hora de entrada de cada passagem do seu cartão

### Cenário AC-3: Lista de sugestões e reclamações da própria reserva
  Dado que o cliente entrou com o cartão
  E a reserva desse cartão tem sugestões ou reclamações registadas
  E alguns registos foram criados pela receção e outros pelo próprio cliente
  Quando o cliente escolhe "Sugestões/Reclamações"
  Então o sistema mostra todas as sugestões e reclamações dessa reserva, quem quer que as tenha criado, só para leitura
  E cada linha mostra o tipo, a data e o texto do registo

### Cenário AC-4: Reserva sem sugestões nem reclamações
  Dado que o cliente entrou com o cartão
  E a reserva desse cartão não tem sugestões nem reclamações
  Quando o cliente escolhe "Sugestões/Reclamações"
  Então o sistema mostra uma lista vazia com uma mensagem a indicar que não existem registos

### Cenário AC-5: Cliente não vê dados de outras reservas
  Dado que existem sugestões e reclamações de outras reservas
  Quando o cliente abre "Sugestões/Reclamações"
  Então o sistema não mostra nenhum registo de outra reserva

### Cenário AC-6: Login com cartão inválido
  Dado que o código de acesso está errado ou o cartão não está ativo
  Quando o cliente tenta entrar com o cartão
  Então o sistema recusa a entrada
  E não mostra o menu lateral

## Critérios de aceite (checklist)

- [ ] AC-1: Após o login com cartão, o menu lateral mostra "Entradas" e "Sugestões/Reclamações" e nenhum menu de funcionário
- [ ] AC-2: "Entradas" mostra as passagens do cartão do cliente
- [ ] AC-3: "Sugestões/Reclamações" mostra, só para leitura, todos os registos da reserva do cartão (da receção ou do cliente), com tipo, data e texto
- [ ] AC-4: Reserva sem registos mostra lista vazia com mensagem
- [ ] AC-5: Nenhum registo de outra reserva é visível
- [ ] AC-6: Cartão inválido é recusado e não mostra o menu

## Decisões e porquê

- D4 e G16, menu lateral do cliente: é um pedido do professor. O cliente vê todo o feedback da sua reserva, só em leitura (tipo, data, texto), criado pela receção ou por ele. Criar feedback fica na história S6b, por isso esta história não depende de outra do mesmo sprint. O RF-27 e a Q-65 mudaram para registar esta decisão.

## Notas
- Decisão D4 da equipa (2026-12-12), ver `.agent/drafts/sprint-09-refinement.md`. Esta história é só leitura. Criar sugestão ou reclamação é a história S6b (mais tarde) e fica fora daqui.
- Decisão G16 (2026-12-12): o cliente vê todos os registos da reserva do cartão, criados pela receção ou por ele, só para leitura (tipo, data, texto). O RF-27 já está atualizado e a Q-65 está registada (2026-12-12).
- Hoje a reclamação tem ligação à reserva (base de dados v23, H4Y-192) e Em `origin/main` (H4Y-193) já existem `FeedbackRepository.findByType`, `FeedbackService.list` (só com `VIEW_FEEDBACK`, staff), `FeedbackListController` e as páginas `complaints.fxml` e `suggestions.fxml`. Falta uma consulta por reserva e um caminho de permissão para o cliente com cartão. Reutilizar `FeedbackListController` onde servir (verificado em `origin/main`, 2026-12-12).
- O login com cartão já existe (Q-13, H4Y-133). `Permission` de funcionário não se aplica ao cliente.
- Tipo de cartão `CLIENT`; o cartão `MASTER` não faz parte desta história.
- Dependências (refinamento 2026-12-12): nenhuma história do mesmo sprint. Usa o login com cartão (H4Y-133) e o código de `origin/main` (H4Y-192, H4Y-193). Q-65 enviada ao professor; a equipa decidiu (G16) e o RF-27 está atualizado.

points_suggested: 5
reference: Realizar check-in com cartão magnético (5)
compared: equal
reasoning: Novo menu lateral para o cliente, duas vistas só de leitura, nova consulta por reserva e um caminho de permissão sem `Permission` de funcionário. Reutiliza o login com cartão e o `FeedbackListController`. Lógica, dados e GUI juntos.
split_needed: no

ready: true
dor_failed: []
questions: []

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer update after grill-me, Claude Code (claude-sonnet-5-5), 2026-12-12; refiner, Claude Code (claude-sonnet-5-5), 2026-12-12; estimator, Claude Code (claude-sonnet-5-5), 2026-12-12; jira-publisher rationale section, Claude Code (claude-sonnet-5-5), 2026-12-12; story-writer context and rationale, Claude Code (claude-sonnet-5-5), 2026-12-12. Reviewed by: BorjaTiago (approved, points set by the team, 2026-12-12).
