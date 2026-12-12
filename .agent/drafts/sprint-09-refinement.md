---
type: refinement
sprint: 09
team_leader: Tiago Borja (BorjaTiago), Q-64
status: draft
source: teacher feedback during sprint 8 (F1 to F10)
---

# Sprint 09 refinement - teacher feedback

Input for `story-writer`. Each candidate story names the feedback item, the gap in the code and the team decision. Points stay empty. The `estimator` writes `points_suggested` later.

## Team decisions (user, 2026-12-12)

- D1 (F1): The supplier file gives the value and the tax for each item. The system calculates the VAT. It also does a reverse check: it confirms that the values and the percentages in the file agree. The import report shows each mismatch as a notice. Sample files: `Catering.json` and `ProductHero.xml` (from the user, 2026-12-12). The import reads only XML and JSON. `ProductHero.xsd.xml` is an example of the structure only; the system does not load or validate against an XSD. The VAT story goes last. A "grill me" session on these files comes before its draft.
- D2 (F5/F6): An extra added after check-in is charged one time (consumption). It is not charged per night.
- D3 (F9): The check-out payment pop-up is a confirmation only. No payment table and no "paid" state.
- D4 (F8/F10): The client logs in with the card and gets a sidebar with two screens: "Entradas" (card passes) and "Sugestões/Reclamações" of the reservation of that card. The client creates and sees only own feedback. A suggestion also links to the reservation. The check-out pop-up uses the same feedback form.

These decisions change RF-27 ("Reception records") and the v23 rule (reservation only on a complaint). Update `requirements.md` and `questions.md` (new Q-64+) together with the stories.

## Candidate stories

| # | Feedback | Title (draft) | Gap found in code | Size | Depends on |
|---|----------|---------------|-------------------|------|------------|
| S1 | F1 | Importar valor e IVA dos itens do fornecedor com verificação | `StockItem`, `stock_movements`, readers and `docs/stock-file-format.md` have no price or tax. New columns (migration v24+), reader fields, reverse check, notice in the import report. | L, split in two: S1a read and store value and tax; S1b reverse check and notices | XML/JSON sample (D1) |
| S2 | F2 | Registar consumo de produtos na reserva | `stock_movements` has no reservation link. A stock use must charge the reservation of the room, with unit value and VAT. | M | S1 |
| S3 | F7 | Corrigir o pedido de serviço de quarto | `JdbcReservationExtrasRepository.includedOnly` filters `used_at IS NULL`, so room service never reaches the price. Bebidas and Lavandaria are `ROOM_EXTRA` in the catalogue, not `PAID_SERVICE`. A null catalogue price loses the charge with no error. Confirm with the teacher what is wrong in the demo. On `origin/main`, H4Y-191 made the room service list come from the catalogue (`RoomServiceType` is now a record). The `used_at IS NULL` filter is still there (`JdbcReservationExtrasRepository` line 85), so the charge is still lost. | M | S2 (same charge model) |
| S4 | F5, F6 | Adicionar extras depois do check-in e ver o total na lista de reservas | `ReservationExtrasService.checkEditable` and `ReservationExtrasController.canEdit` allow only RESERVED. The reservations screen has no price column, and `ReservationSummary` has no price. Extras after check-in cost one time (D2). Existing AC that say "read-only after check-in" change. | M | none |
| S5 | F2, F9 | Mostrar a conta no check-out | Check-out (`ReservationsController` lines 300-312) has no dialog. The pop-up shows stay, extras, consumption, VAT percentage and total. The receptionist confirms (D3). | M | S2, S4 |
| S6 | F8, F10 | Cliente regista e consulta sugestões e reclamações da sua reserva | `CardLoginController` opens only `my-card.fxml`. No client sidebar. `REGISTER_FEEDBACK` is for receptionist and manager only. v23 allows a reservation only on a complaint. | L, split in two: S6a client sidebar (Entradas + Sugestões/Reclamações); S6b client creates feedback linked to the reservation (suggestion included) | none (check H4Y-193 page on main) |
| S7 | F9 | Pedir sugestão ou reclamação depois do check-out | Second pop-up after the bill. Reuses the S6 form. | S | S5, S6 |
| S8 | F3 | Gestor consulta todos os cartões | `CardRepository` has no `findAll`. Only master cards have a list (`MasterCardController`). New screen with number, type, reservation, room and state. Manager only (`MANAGE_CARDS`). | S | none |
| S9 | F4 | Filtrar o histórico de importações por fornecedor | `stock_imports` already keeps supplier and date. `StockImportReportController` has no supplier filter. Check if `story-ver-relatorio-importacao` already covers it. | S | none |

## Sprint fit

The team rule says: a story that depends on another story goes to a later sprint. One owner per story.

Updated after refine and estimate (2026-12-12). The import is now four stories plus one receptionist story. `points_suggested` in brackets.

Changed 2026-12-12 (user BorjaTiago): sprint 9 is light. One story per member, no dependency between them. The team gives the rest to whoever has time.

- Sprint 09 (5 stories, 28 points suggested):
  - `story-importar-encomenda-preco-iva` (8): the import owner.
  - S4 `story-extras-apos-check-in` (8)
  - S6a `story-cliente-menu-lateral-feedback` (5)
  - S8 `story-gestor-consultar-cartoes` (5)
  - S9 `story-filtrar-importacoes-fornecedor` (2), with the `supplier_name` fallback.
- Ready for extra work in sprint 9 (only for a member who has finished, and only with no wait on another open story): S6b, and for the import owner `story-unidade-stock-importacao` (3) after part 1 is done.
- Sprint 10: import owner: `story-unidade-stock-importacao` (3), `story-rececionista-importar-encomenda` (3), `story-guardar-preco-iva-encomenda` (5). Others: S2, S3, S6b.
- Sprint 11: import owner: `story-verificar-iva-importacao` (8). Others: S5 and S7 (they depend on S2 and S6b).

## Sample file facts (input for the grill-me session)

Checked with a script, 2026-12-12. Rule used: start = quantity x price per unit; tax = start x percent, rounded half-up to 2 decimals; base = start + tax.

- 7 of 8 lines agree. `ProductHero.xml` line 2: TaxAmount is 160.51, but 698.00 x 23% = 160.54. LineBaseAmount 858.54 uses the correct tax. This is the case the reverse check must report.
- `LineBaseAmount` is the total with VAT, not the amount before VAT.
- `Catering.json` uses 20% VAT with TaxLocation FR. This is not a PT rate. Decide: accept any percent, or check against the rate of TaxLocation.
- `Catering.json` lines 2 and 3 have the same description ("Pão Campagne Francês") and different ProductIdentifier codes. Decide: does the catalogue match by name or by code?
- `ProductHero.xml` line 1 is in Box (50) with informational count 500 Unit. Price is per Box. Decide the stock unit and the unit price stored.
- The two formats differ: date (JSON string vs XML Year/Month/Day), country (JSON object vs XML attribute), JSON has no Address2 (XSD says required), JSON quantity has a nested Value.
- The XSD is an example only (user, 2026-12-12). No XSD validation. Its types (Quantity unsignedShort, TaxPercent unsignedByte) only hint at the limits the readers check.
- Current readers and `docs/stock-file-format.md` use a different, simpler format. Decide: replace it or support both.

## Grill-me decisions (user BorjaTiago, 2026-12-12)

These decisions replace the "Decide" items of the section above. They are team decisions, not confirmed by the teacher.

### Import (S1a, S1b)

- G1: The `Order` format (Header, SupplierParty, Line) replaces the old `delivery` format. The old format is no longer accepted.
- G2: The supplier key is `PartyIdentifier`. `Name` is shown. Address and country are not saved.
- G3: An item is found by supplier + `ProductIdentifier`. When the pair is new, the item is found by description (case is not important) and the pair is saved as a link to that item. If no item has that name, a new item is created. The same product from two suppliers is one item with one stock.
- G4: Quantity: UOM Unit uses `Quantity`. UOM Box uses the `InformationalQuantity` with `QuantityType="Count"` and UOM Unit (50 Box -> 500 units). UOM Kilogram enters in kg.
- G5: Enum `StockUnit { UNIT, KILOGRAM }`. Box is only read from the file, never saved. A migration converts old units ("unidade", "frasco" -> UNIT, "kg" -> KILOGRAM, unknown -> UNIT).
- G6: Unit price saved = line price / units (4 decimals, for example 2.51 / 10 = 0.2510). The item always keeps the unit price and the VAT percent of the most recent import (prices follow inflation). Each movement keeps its own price.
- G7: Any `TaxPercent` from the file is accepted. `TaxLocation` is saved and shown. No rate table.
- G8: Reverse check, per line, to the cent, half-up: (1) quantity x price = `MonetaryAdjustmentStartAmount`; (2) start x percent = `TaxAmount`; (3) start + tax = `LineBaseAmount`. Each failed step is a warning with the file value and the expected value.
- G9: With warnings, a dialog lists them and offers "Importar tudo" or "Descartar". On import, the file values are saved as they are, the warnings are saved with the import, and the history marks the import "com avisos".
- G10: Same supplier + `OrderNumber` already imported: a warning in the same dialog. The user may still import.
- G11: `OrderDate` is saved for information only. The stock movement date stays the load time.
- G12: Structure errors refuse the whole file and the stock does not change: a required field is missing (for example `PricePerUnit`, `TaxPercent`), quantity <= 0, Box with no Count in Unit, a bad number, a currency other than EUR, a known item with a different unit.

- G19: Step 3 of G8 uses the `TaxAmount` of the file (the file must agree with itself). The saved VAT is the file value. Example: `ProductHero.xml` line 2 gives two warnings: tax 160.51, expected 160.54; total 858.54, expected 698.00 + 160.51 = 858.51.
- G20: The same item twice in one file: the quantities add up; the item keeps the unit price and VAT of the last line. Each movement keeps its own price. A new item takes the unit of its first line; a later line with another unit is a structure error (G12).
- G21: The repeated-order warning (G10) counts only saved imports. A discarded import is not saved.
- G22: The manager and the receptionist import (permission `IMPORT_STOCK`, as today). The saved warnings show in the import report, and the history marks the import "com avisos" (G9).

### Bill (S2, S5)

- G13: The client pays the purchase unit price + VAT of the item (no margin).
- G14: On the bill only products show VAT (percent and amount). Stay and extras show no VAT. Closes O2.

### S4

- G15: An extra added after check-in is charged one time (D2). After check-in the receptionist can remove any extra. A per-night extra that is removed leaves the whole stay (price recalculated as if it never existed). CANCELLED or CHECKED_OUT: refused with "Só pode alterar extras de reservas ativas." and the buttons are disabled.

### S6a

- G16: The client sees all feedback of the reservation of the card (created by reception or by the client), read-only: type, date, text. RF-27 changes and Q-65 records it.

### S8

- G17: States: "Ativo" (`isActive()`), "Bloqueado" (`blockedAt` set), "Desativado" (client card after check-out). Filter by type (Cliente, Mestre, Todos). Double click opens the places of the card (reuse CardPlaces).

### S9

- G18: A ComboBox with the suppliers that have imports (Name, key `PartyIdentifier`). "Todos" is the default. No free text, no dates.

## Open points

- O1: Closed. Sample files received. Details go to the grill-me session.
- O2: Closed by G14. Only products carry VAT on the bill.
- O3: Room service (F7): the team reads the flaws from the code. Confirm with the teacher what failed.
- O4: A client who writes feedback changes RF-27 and the card-login rule (Q-13). Record as a teacher request in `questions.md`.
- O5: Next free Jira key in drafts is H4Y-195. Check the board first.

## Next steps

1. Answer O1 and O2.
2. `story-writer` writes one draft per S-row. `acceptance-criteria` writes the AC.
3. `refiner`, then `estimator`.
4. The team sets points and approves. Then `sprint-planner` writes `docs/scrum/sprint-09/planning.md`.

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: analyser and main session, Claude Code (claude-opus-5-5), 2026-12-12. Reviewed by: pending.
