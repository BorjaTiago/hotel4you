# Hotel4You - Domain Model

This document shows the business concepts of H4Y (Hotel4You). It has no controllers, facade or services. It has no methods. It comes from [class-diagram.md](class-diagram.md), [classes.md](classes.md) and the [glossary](../requirements/glossary.md).

## Diagram

```mermaid
classDiagram
    class User {
        <<abstract>>
        id: Long
        name: String
        username: String
        passwordHash: String
        role: Role
    }
    class Receptionist
    class Manager
    class RestaurantStaff
    class Client {
        id: Long
        name: String
        document: String
        birthday: LocalDate
    }
    class Floor {
        number: int
        description: String
    }
    class Location {
        id: Long
        name: String
        guestCardAccess: boolean
        requiresReservation: boolean
    }
    class Room {
        id: Long
        number: int
    }
    class RoomType {
        id: Long
        name: String
        capacity: int
        basePrice: BigDecimal
    }
    class RoomItem {
        quantity: int
    }
    class Reservation {
        id: Long
        startDate: LocalDate
        endDate: LocalDate
        status: ReservationStatus
        checkedInAt: LocalDateTime
        checkedOutAt: LocalDateTime
    }
    class ExtraService {
        id: Long
        name: String
        type: ExtraType
        price: BigDecimal
    }
    class ExtraType {
        <<enumeration>>
        ROOM_EXTRA
        PAID_SERVICE
        ROOM_SERVICE
    }
    class ReservationExtra {
        extraPriceId: long
        name: String
        unitPrice: BigDecimal
    }
    class MagneticCard {
        id: Long
        number: String
        type: CardType
        reservationId: Long
        userId: Long
        active: boolean
        blockedAt: LocalDateTime
    }
    class CardAccessRecord {
        cardId: long
        roomId: Long
        locationId: Long
        entryDateTime: LocalDateTime
    }
    class StockItem {
        id: Long
        name: String
        unit: StockUnit
        stockQuantity: int
    }
    class StockUnit {
        <<enumeration>>
        UNIT
        KILOGRAM
    }
    class StockMovement {
        type: MovementType
        quantity: int
        dateTime: LocalDateTime
        exitReason: ExitReason
    }
    class StockImport {
        supplierName: String
        importedAt: LocalDateTime
        fileFormat: StockFileFormat
    }
    class StockFileFormat {
        <<enumeration>>
        XML
        JSON
    }
    class Feedback {
        type: FeedbackType
        description: String
        createdAt: LocalDateTime
    }
    class Role {
        <<enumeration>>
        CLIENT
        RECEPTIONIST
        MANAGER
        RESTAURANT
        SUPPLIER
    }
    class ReservationStatus {
        <<enumeration>>
        RESERVED
        CANCELLED
        CHECKED_IN
        CHECKED_OUT
    }
    class CardType {
        <<enumeration>>
        CLIENT
        MASTER
    }
    class FeedbackType {
        <<enumeration>>
        SUGGESTION
        COMPLAINT
    }
    class MovementType {
        <<enumeration>>
        ENTRY
        USE
        EXIT
    }
    class ExitReason {
        <<enumeration>>
        DISCARD
        RETURN
        LOSS
    }

    User <|-- Receptionist
    User <|-- Manager
    User <|-- RestaurantStaff

    Client "1" --> "*" Reservation : makes
    Room "1" --> "*" Reservation : reserved in
    User "1" --> "*" Reservation : creates
    Reservation "1" *-- "*" ReservationExtra : includes
    ReservationExtra "*" --> "1" ExtraService : refers to
    ExtraService --> ExtraType : classifies
    Reservation "0..1" --> "0..1" MagneticCard : has
    User "0..1" --> "*" MagneticCard : owns
    MagneticCard "1" --> "*" CardAccessRecord : generates
    CardAccessRecord "*" --> "0..1" Room : at
    CardAccessRecord "*" --> "0..1" Location : at
    Floor "1" --> "*" Location : contains
    Floor "1" --> "*" Room : contains
    Room "*" --> "1" RoomType : has
    Room "1" --> "*" RoomItem : has
    RoomItem "*" --> "1" StockItem : refers to
    Reservation "*" --> "*" Location : includes
    Client "0..1" --> "*" Feedback : leaves
    Reservation "0..1" --> "*" Feedback : complaint about
    StockItem "1" --> "*" StockMovement : has
    User "1" --> "*" StockMovement : records
    StockMovement "*" --> "0..1" StockImport : from
    StockImport "*" --> "1" User : imported by
    StockImport "*" --> "1" StockFileFormat : read from
```

## Concepts

| Concept | Meaning | Main attributes |
|---------|---------|-----------------|
| User | Staff member who logs in. It is abstract. | name, username, passwordHash, role |
| Receptionist | User who does reservations, check-in, check-out and cards. | (from User) |
| Manager | User who manages rooms, prices, staff, stock and the master magnetic card. | (from User) |
| RestaurantStaff | User of the restaurant. | (from User) |
| Client | Hotel guest. | name, document, birthday |
| Floor | Floor of the hotel (-1, 0, 1, 2, 3). | number, description |
| Location | Hotel place with card access, such as restaurant, pool, garage or conference room. | name, guestCardAccess, requiresReservation |
| Room | Sleeping room on a floor. | number |
| RoomType | Type of room with its capacity and base price per night. | name, capacity, basePrice |
| RoomItem | Quantity of a stock item set in a room (Room item). | quantity |
| Reservation | Booking of a room by a client for one or more nights. | startDate, endDate, status, checkedInAt, checkedOutAt |
| ExtraService | Service that adds to the price (Extra service). | name, type, price |
| ReservationExtra | An included extra. It keeps the agreed price per night. | extraPriceId, name, unitPrice |
| MagneticCard | Magnetic card with a number. Type CLIENT or MASTER (Master magnetic card). | number, type, reservationId, userId, active, blockedAt |
| CardAccessRecord | Saved record of a card entry (Card access record). | cardId, roomId, locationId, entryDateTime |
| StockItem | Material stored in the hotel (Stock). | name, unit, stockQuantity |
| StockMovement | Entry, use or exit of a stock item. | type, quantity, dateTime, exitReason |
| StockImport | Import of one supplier stock file (XML or JSON). | supplierName, importedAt, fileFormat |
| Feedback | Suggestion or complaint of a client. | type, description, createdAt |
| Role | Enum: CLIENT, RECEPTIONIST, MANAGER, RESTAURANT, SUPPLIER. | - |
| ReservationStatus | Enum: RESERVED, CANCELLED, CHECKED_IN, CHECKED_OUT. | - |
| CardType | Enum: CLIENT, MASTER. | - |
| FeedbackType | Enum: SUGGESTION, COMPLAINT. | - |
| MovementType | Enum: ENTRY, USE, EXIT. | - |
| ExitReason | Enum: DISCARD, RETURN, LOSS. | - |
| StockFileFormat | Enum: XML, JSON. The format of the supplier stock file (statement update 2026-11-06, Q-59). | - |
| StockUnit | Enum: UNIT, KILOGRAM. Allowed stock item units (H4Y-196). | - |

## Business rules

- A card owner is 0..1. A card belongs to a reservation (client card) OR to a staff user (master card), never both.
- A master magnetic card belongs to a Manager. It opens all client rooms and all zones.
- A client card opens the room. It opens the restaurant and pool only if the reservation includes them.
- A reservation belongs to one client, one room and one user who created it.
- Only the manager deletes a reservation, and only before check-in. Reception cancels a reservation.
- A reservation extra keeps the unit price at the time of use. Later price changes do not change it.
- A room has one room type. The base price comes from the room type. Extras add to it.
- A card access record points to a room or a location (each 0..1).
- A stock movement of type EXIT has an exit reason (DISCARD, RETURN or LOSS).
- Every item from a valid supplier XML or JSON file enters stock. Both formats follow the same rules (statement update 2026-11-06, Q-59). The import creates missing catalogue items (RF-28, Q-10, Q-38; PR #20 decision, 2026-10-21).
- A stock movement from a file import points to its stock import. The import keeps supplier, time and file format. Linked movements keep items and quantities. A save failure undoes all changes for that import, including new catalogue items.
- A client may leave many feedbacks. The client link is 0..1.
- A complaint may name one reservation of its client (0..1, H4Y-192). A suggestion has none. Deleting the reservation keeps the complaint without the link.

## H4Y-103 catalogue

ExtraService has an ExtraType of ROOM_EXTRA, PAID_SERVICE or ROOM_SERVICE. The first two use a fixed price
per night (RF-07, RF-09, Q-11). A custom ROOM_SERVICE uses a price per request (H4Y-191, RF-15).
The nine rows cover sea view, mountain view, drinks, laundry, food, cultural events,
private pools, spa and conference rooms. This step does not attach extras to reservations.

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: Claude Code agent, Claude Sonnet 5.5, 2026-10-16; PR-20 import decision review by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; tdd-guide, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-192 complaint linked to a reservation by Claude Code (claude-opus-5-5), 2026-12-09; H4Y-196 StockUnit in domain model by Copilot (gemini-4-neon), 2026-12-30. Reviewed by: pending.
