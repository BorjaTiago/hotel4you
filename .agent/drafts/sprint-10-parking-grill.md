# Sprint 10: parking, grill-me decisions

## Grill-me decisions (user BorjaTiago, 2026-12-19)

These are team decisions, not confirmed by the teacher. Source: statement v1.2 (2026-12-18), section 1, and the help page of the API `parking4hotel` (read 2026-12-19). Epic: `epic-parking`. Questions: Q-71 (answered), Q-72 (open, for the teacher).

API facts (verified on the help page): model Ticket {ClientId string required, LicencePlate string required, StartDate date required, EndDate date required, ParkingSpot string required, Active bool optional}. Dates are ISO 8601. PUT needs all fields. The page has no response schema, no auth scheme and no QR format. A GET without a credential returns 401.

- P1: The credential exists. It stays out of git (local `config.properties` or an environment variable, like the DB password). It never goes in a commit or a log.
- P2: Price: a new catalogue extra "Lugar de estacionamento", per night. The manager edits the price in the existing extra-price screen. No new table.
- P3: The spot is asked on the create-reservation screen. The check box "Quero lugar de estacionamento" shows the licence plate and a list of free spots for the dates.
- P4: Availability: the spot list comes from `GET api/park`. A spot is taken when an active ticket from `GET api/ticket` overlaps the reservation dates. If the reservation starts today, the current occupation from `api/park` also counts.
- P5: The `ClientId` sent is `customers.id` as text. Name and document never leave the system.
- P6: The plate is required, trimmed, upper case, 15 characters at most. Foreign plates are accepted. The plate is not stored.
- P7: DB: only one new column, `reservations.parking_ticket_id UNIQUEIDENTIFIER NULL`, in a new migration. Last applied is v27. v28 is planned by story-ver-codigo-cartao (and S2 of sprint 10 also plans v28). Take the next free number at merge time. The merge order can shift it.
- P8: API failure on create: the reservation is ALWAYS created. The user gets a message that the parking spot failed and to try again later. The reservation flow never stops because of the external API.
- P9: Retry or later request: in the reservations list, a reservation without a ticket (RESERVED or CHECKED_IN) has the button "Pedir lugar de estacionamento" (plate and spot). It creates the ticket.
- P10: A spot asked later always covers the whole reservation (ticket dates and charge = whole stay), because the guest parks anyway. Open fact: the API may refuse a StartDate in the past (Q-72).
- P11: Delete reservation: `DELETE ticket/{id}`. Cancel or check-out: `GET ticket/{id}`, then `PUT ticket/{id}` with the same fields and Active=false. If the API fails, the local action still happens and a warning shows.
- P12: QR: after a reservation is created with a ticket, a dialog shows the spot, the ticket ID and the QR code. The real QR format is seen at the first real call. If it comes as text, an image needs a new library (ZXing). Open point: ask before adding a dependency (RNF-11).
- P13: Client profile: a new item "Estacionamento" in the client side menu (H4Y-201) shows the ticket from `GET ticket/{id}` (spot, dates, QR). No ticket: "Sem lugar de estacionamento."
- P14: Staff view: a new screen "Estacionamento" for manager and receptionist only. It shows all tickets from `GET api/ticket`, with the filter "só ativos". New permission VIEW_PARKING. Restaurant staff has no access.
- P15: Bill and total: line "Estacionamento: N noites × preço", no VAT (G14). It is in the reservation total and in the check-out bill (story-conta-check-out).
- P16: Technique: interface `ParkingApi` in the data layer, implementation `HttpParkingApi` with `java.net.http` and the Jackson already in `pom.xml`. No new dependency. Service tests use a fake `ParkingApi`, never the real API. JSON parse tests use recorded responses with no credential and no personal data. No proxy or SQL-string tests.
- P17: Split (user request): one base story, then one story per API operation.

## Story order

1. story-parking-base (no dependency).
2. story-parking-get-lugares (base).
3. story-parking-post-ticket (base, get-lugares).
4. story-parking-put-ticket (base, post-ticket).
5. story-parking-delete-ticket (base, post-ticket).
6. story-parking-get-ticket-cliente (base, post-ticket).
7. story-parking-get-tickets-funcionarios (base).

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: story-writer, acceptance-criteria, Claude Code (claude-sonnet-5-5), 2026-12-19. Reviewed by: pending.
