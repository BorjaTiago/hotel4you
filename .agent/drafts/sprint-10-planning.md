---
type: planning
sprint: 10
team_leader: Tiago Borja (BorjaTiago), Q-64
duration: 2 weeks (dates to confirm)
status: draft
---

# Sprint 10 planning

## Goal

The hotel imports the new supplier file with price and VAT, charges the products a guest uses, and shows the bill at check-out. The room is free again after check-out. The client can write feedback. The manager sees the code of each card and filters the card list.

## Decisions (user BorjaTiago, 2026-12-19, not confirmed by the teacher)

- The sprint takes 2 weeks. The team pulls more stories than in sprint 9.
- The card code is kept readable (Q-67). The team accepts the risk.
- A reservation with check-out does not block the room (Q-68).
- The AI-use reference moves to a central log with who, when, why, what was done and model. It covers tests and code too, but the reference stays in docs only (Q-69, open for the teacher).
- The Q-66 exception is extended (Q-70): H4Y-198 moves from sprint 11 to sprint 10. The check-out chain (S2 then S5) has one owner.
- Dependencies between owners use a fixed order (see below).

## Stories

`points` stay empty until the team confirms. Values are `points_suggested`.

| Owner | Story | Jira | Points (suggested) | Depends on |
|-------|-------|------|--------------------|------------|
| Tiago Borja | story-unidade-stock-importacao | H4Y-196 | 3 | H4Y-195 (done) |
| Tiago Borja | story-rececionista-importar-encomenda | H4Y-199 | 3 | H4Y-195 (done) |
| Tiago Borja | story-guardar-preco-iva-encomenda | H4Y-197 | 5 | H4Y-196 |
| Tiago Borja | story-verificar-iva-importacao | H4Y-198 | 8 | H4Y-197 |
| Pedro Costa | story-consumo-produtos-reserva (S2) | H4Y-213 | 8 | H4Y-197 |
| Pedro Costa | story-conta-check-out (S5) | H4Y-215 | 5 | S2 |
| José Cruz | story-cliente-registar-feedback (S6b) | H4Y-216 | 5 | H4Y-201 (done) |
| José Cruz | story-feedback-apos-check-out (S7) | H4Y-217 | 3 | S5, S6b |
| Lukas Sperandio | story-ver-codigo-cartao | H4Y-218 | 5 | H4Y-202 (done) |
| Lukas Sperandio | story-quarto-livre-apos-check-out | H4Y-212 | 2 | none |
| Lukas Sperandio | story-filtrar-lista-cartoes | H4Y-219 | 3 | same screen as story-ver-codigo-cartao (do one after the other) |
| Antonio Martinho | story-corrigir-servico-quarto (S3) | H4Y-214 | 3 | none (O3 open) |
| Antonio Martinho | story-registo-uso-ia | H4Y-220 | 3 | none (Q-69 open) |

### Parking (epic H4Y-204, statement v1.2, Q-71)

Owners are decided in the sprint organisation. Decisions P1 to P17 in `sprint-10-parking-grill.md`.

| Owner | Story | Jira | Points (suggested) | Depends on |
|-------|-------|------|--------------------|------------|
| to decide | story-parking-base | H4Y-205 | 8 | none |
| to decide | story-parking-get-lugares (GET api/park, api/ticket) | H4Y-206 | 5 | H4Y-205 |
| to decide | story-parking-post-ticket (POST) | H4Y-207 | 8 | H4Y-205, H4Y-206 |
| to decide | story-parking-put-ticket (PUT) | H4Y-208 | 3 | H4Y-205, H4Y-207 |
| to decide | story-parking-delete-ticket (DELETE) | H4Y-209 | 2 | H4Y-205, H4Y-207 |
| to decide | story-parking-get-ticket-cliente (GET ticket/{id}) | H4Y-210 | 3 | H4Y-205, H4Y-207, H4Y-201 |
| to decide | story-parking-get-tickets-funcionarios (GET api/ticket) | H4Y-211 | 3 | H4Y-205 |

Total suggested: 88 points (56 without parking, 32 parking). Per owner without parking: Tiago 19, Pedro 13, José 8, Lukas 10, Antonio 6.

## Fixed order for dependencies between owners

1. Week 1: Tiago does H4Y-196 and then H4Y-197 first. H4Y-199 and H4Y-198 come after.
2. Pedro starts S2 with the tests and the migration (link from stock movement to reservation). He uses the H4Y-197 price and VAT after its merge.
3. José does S6b first. S7 is his last task. If S5 is not merged in time, S7 moves to sprint 11.

## Risks

- S2 waits on H4Y-197. A late merge of H4Y-197 delays S2, S5 and S7.
- O3 (room service): the team does not know what failed in the demo. Ask the teacher in the next class.
- Q-69: the teacher may not accept the central AI log.
- Migration numbers: S2 and story-ver-codigo-cartao both add a migration (next free is v28). The second PR to merge takes the next number.
- story-quarto-livre-apos-check-out: check that the free-room search uses the same rule as the overlap check in `JdbcReservationRepository`.

## Out of sprint

- None. Parking is now in the sprint (Q-71).

## Next steps

1. `refiner` checks the new drafts against the Definition of Ready.
2. The team sets `points` and `status: approved`.
3. `jira-publisher` (mode `publish`) creates the new stories. Mode `sync-board` sets sprint 10, points and owners, also on H4Y-196 to H4Y-199.

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: sprint-planner (main session), Claude Code (claude-opus-5-5), 2026-12-19; parking and Jira keys by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
