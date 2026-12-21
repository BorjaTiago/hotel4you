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

Points: the team accepted `points_suggested` as `points` (user BorjaTiago, 2026-12-19). Capacity cut to about 60 points (user BorjaTiago, 2026-12-19).

| Owner | Story | Jira | Points | Depends on |
|-------|-------|------|--------|------------|
| Tiago Borja | story-parking-base | H4Y-205 | 8 | none (first task of week 1) |
| Tiago Borja | story-unidade-stock-importacao | H4Y-196 | 3 | H4Y-195 (done) |
| Tiago Borja | story-guardar-preco-iva-encomenda | H4Y-197 | 5 | H4Y-196 |
| Tiago Borja | story-rececionista-importar-encomenda | H4Y-199 | 3 | H4Y-195 (done) |
| Pedro Costa | story-consumo-produtos-reserva (S2) | H4Y-213 | 8 | H4Y-197 |
| Pedro Costa | story-conta-check-out (S5) | H4Y-215 | 5 | H4Y-213 |
| Antonio Martinho | story-corrigir-servico-quarto (S3) | H4Y-214 | 3 | none (O3 open) |
| Antonio Martinho | story-parking-get-lugares | H4Y-206 | 5 | H4Y-205 |
| Antonio Martinho | story-parking-post-ticket | H4Y-207 | 8 | H4Y-205, H4Y-206 |
| José Cruz | story-cliente-registar-feedback (S6b) | H4Y-216 | 5 | H4Y-201 (done) |
| José Cruz | story-parking-get-tickets-funcionarios | H4Y-211 | 3 | H4Y-205 |
| Lukas Sperandio | story-ver-codigo-cartao | H4Y-218 | 5 | H4Y-202 (done) |
| Lukas Sperandio | story-quarto-livre-apos-check-out | H4Y-212 | 2 | none |

Total: 63 points. Per owner: Tiago 19, Antonio 16, Pedro 13, José 8, Lukas 7.

### Moved to sprint 11 (points set, no owner yet)

| Story | Jira | Points | Reason |
|-------|------|--------|--------|
| story-verificar-iva-importacao | H4Y-198 | 8 | capacity; needs H4Y-197 |
| story-feedback-apos-check-out (S7) | H4Y-217 | 3 | capacity; needs H4Y-215 and H4Y-216 |
| story-parking-get-ticket-cliente | H4Y-210 | 3 | capacity; needs H4Y-207 |
| story-filtrar-lista-cartoes | H4Y-219 | 3 | capacity |
| story-registo-uso-ia | H4Y-220 | 3 | capacity; Q-69 open |
| story-parking-put-ticket | H4Y-208 | 3 | capacity; needs H4Y-207 |
| story-parking-delete-ticket | H4Y-209 | 2 | capacity; needs H4Y-207 |

## Fixed order for dependencies between owners

1. Week 1: Tiago does the parking base H4Y-205 first, then H4Y-196 and H4Y-197. H4Y-199 comes after.
2. Antonio does H4Y-214 while H4Y-205 is open, then H4Y-206 and H4Y-207 on top of the base. José does H4Y-216 first, then H4Y-211 after H4Y-205.
3. Pedro starts S2 (H4Y-213) with the tests and the migration. He uses the H4Y-197 price and VAT after its merge. S5 (H4Y-215) comes last.

## Risks

- S2 waits on H4Y-197. A late merge of H4Y-197 delays S2, S5 and S7.
- O3 (room service): the team does not know what failed in the demo. Ask the teacher in the next class.
- Q-69: the teacher may not accept the central AI log.
- Migration numbers: H4Y-213, H4Y-218 and H4Y-205 each add a migration (next free is v28). Each PR takes the next free number at merge.
- H4Y-205 blocks H4Y-206, H4Y-207 and H4Y-211. A late base delays three owners.
- Q-72 (API auth, POST response, QR format) is open. The first real call answers part of it.
- story-quarto-livre-apos-check-out: check that the free-room search uses the same rule as the overlap check in `JdbcReservationRepository`.

## Out of sprint

- None. Parking is now in the sprint (Q-71).

## Next steps

1. Create sprint 10 on the Jira board (the Jira tools here cannot create a sprint) and add the 13 stories above. Then start it.
2. `refiner` checks the new stories against the Definition of Ready.
3. Each owner creates the sub-tasks (tests first, AGENTS.md rule 12).

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: sprint-planner (main session), Claude Code (claude-opus-5-5), 2026-12-19; parking and Jira keys by Claude Code (claude-opus-5-5), 2026-12-19. Reviewed by: pending.
