# Database - Database Schema (SQL Server)

18 tables. All names in English, snake_case, plural. ER diagram: [erd.md](erd.md).

Server version: the delivery database on the ISEP server is SQL Server 2016 (compatibility level 130, collation `Latin1_General_CI_AS`). The scripts and the Java SQL must not use functions from SQL Server 2017 or later, for example `STRING_AGG`, `TRIM`, `CONCAT_WS` or `TRANSLATE`. See "Prod database" in the README (H4Y-179).

## Tables

```
floors
  id                    TINYINT IDENTITY PK             -- Internal floor ID.
  number                SMALLINT NOT NULL UNIQUE        -- Floor number (-1 to 3: -1 garage and storeroom; 0 reception, bar, conference rooms; 1 restaurant and pool; 2 and 3 rooms). SMALLINT because TINYINT has no negatives.
  description           NVARCHAR(100) NOT NULL          -- Floor description shown to the manager (e.g. Garagem e arrecadação).

room_types
  id                    TINYINT IDENTITY PK             -- Internal room type ID.
  name                  VARCHAR(20) NOT NULL UNIQUE     -- Stored type name: individual, duplo, familiar.
  capacity              TINYINT NOT NULL                -- Maximum number of people (familiar: up to 4).
  base_price            DECIMAL(8,2) NULL               -- Base price per night for this type. NULL = not set yet.

rooms
  id                    SMALLINT IDENTITY PK            -- Internal room ID.
  number                SMALLINT NOT NULL UNIQUE        -- Visible room number (e.g. 202, 301).
  floor_id              TINYINT NOT NULL FK floors      -- Floor of the room.
  room_type_id          TINYINT NOT NULL FK room_types  -- Room type. Sets the capacity and the base price.

locations
  id                    TINYINT IDENTITY PK             -- Internal location ID.
  name                  VARCHAR(50) NOT NULL            -- Name of a place with a card reader (pool, restaurant, bar...).
  floor_id              TINYINT NOT NULL FK floors      -- Floor of the location. Used to check staff access.
  guest_card_access     BIT NOT NULL DEFAULT 0          -- 1 = a client card can open this place. 0 = a client card never opens it (bar, conference rooms, garage, storeroom, private pools, spa; Q-20). See decision 11.
  requires_reservation  BIT NOT NULL DEFAULT 0          -- 1 = the zone needs a reservation to open with the client card (Q-32). Used only when guest_card_access = 1. See decision 11.
  UNIQUE (floor_id, name)                               -- Same name allowed on different floors.

reservation_locations
  reservation_id        INT NOT NULL FK reservations    -- Reservation that may use the location. Part of the PK.
  location_id           TINYINT NOT NULL FK locations   -- Location included in the reservation. Part of the PK.
  PK (reservation_id, location_id)                      -- One location appears once per reservation.

items
  id                    SMALLINT IDENTITY PK            -- Internal item ID.
  name                  VARCHAR(100) NOT NULL UNIQUE    -- Item name (e.g. towel, shampoo, sheet). No repeated names.
  unit                  VARCHAR(20) NOT NULL            -- Unit of the item: 'UNIT' or 'KILOGRAM' (v31, H4Y-196).
  stock_quantity        INT NOT NULL DEFAULT 0          -- Current quantity in the warehouse. Changes with each stock movement.
  unit_price            DECIMAL(12,4) NULL              -- Last imported unit price in EUR (v32, H4Y-197). NULL = never imported with price.
  tax_percent           DECIMAL(7,4) NULL               -- Last imported VAT percentage (v32, H4Y-197). NULL = never imported with VAT.
  tax_location          VARCHAR(20) NULL                -- Last imported VAT location code, e.g. PT or FR (v32, H4Y-197). NULL = not informed.

supplier_item_links
  id                    INT IDENTITY PK                 -- Internal link ID (v25, H4Y-195).
  item_id               SMALLINT NOT NULL FK items      -- Stock catalogue item linked to this supplier code.
  supplier_party_id     VARCHAR(50) NOT NULL            -- Supplier party identifier from the Order file.
  supplier_item_code    VARCHAR(50) NOT NULL            -- Item code at that supplier.
  UNIQUE (supplier_party_id, supplier_item_code)        -- A supplier party can use a code only once.

room_items
  room_id               SMALLINT NOT NULL FK rooms      -- Room that holds the item. Part of the PK.
  item_id               SMALLINT NOT NULL FK items      -- Item assigned to the room. Part of the PK.
  quantity              TINYINT NOT NULL                -- Units of this item in the room, 1 to 255 (set by the manager).
  PK (room_id, item_id)                                 -- One item appears once per room.

stock_imports
  id                    INT IDENTITY PK                 -- Internal import ID (one supplier file load, XML or JSON).
  loaded_at             DATETIME2(0) NOT NULL           -- Date and time of the load.
  user_id               SMALLINT NOT NULL FK users      -- User who loaded the file.
  supplier_name         VARCHAR(100) NOT NULL           -- Supplier that delivered (comes from the file).
  file_format           VARCHAR(4) NOT NULL             -- 'xml' or 'json': the format of the supplier file (H4Y-84, Q-59).
  supplier_party_id     VARCHAR(50) NULL                -- PartyIdentifier of the Order file, the key of the supplier filter (v27, H4Y-203). NULL = import saved before v27.
  order_number          VARCHAR(50) NULL                -- OrderNumber from Order Header (v32, H4Y-197). NULL = not informed.
  order_date            DATE NULL                       -- OrderDate from Order Header (v32, H4Y-197). NULL = not informed.

stock_movements
  id                    INT IDENTITY PK                 -- Internal movement ID.
  item_id               SMALLINT NOT NULL FK items      -- Item that came in, was used or left.
  type                  VARCHAR(5) NOT NULL             -- Type: in, use, out.
  exit_reason           VARCHAR(10) NULL                -- Reason for an "out": discard, return, loss. NULL for "in" and "use". Added by v15 (H4Y-106).
  quantity              SMALLINT NOT NULL               -- Quantity moved. Always positive. The type says add or subtract.
  moved_at              DATETIME2(0) NOT NULL           -- Date and time of the movement.
  user_id               SMALLINT NOT NULL FK users      -- Staff member or manager who recorded the movement.
  import_id             INT NULL FK stock_imports       -- Supplier file load (XML or JSON) that created this movement. NULL = entered by hand. Not in v12: v22 (H4Y-125) adds it with stock_imports.
  unit_price            DECIMAL(12,4) NULL              -- Unit price in EUR recorded on import (v32, H4Y-197). NULL = manual or pre-v32 movement.
  tax_percent           DECIMAL(7,4) NULL               -- VAT percentage recorded on import (v32, H4Y-197). NULL = manual or pre-v32 movement.
  tax_location          VARCHAR(20) NULL                -- VAT location code recorded on import (v32, H4Y-197). NULL = not informed.

customers
  id                    INT IDENTITY PK                 -- Internal customer ID.
  name                  NVARCHAR(100) NOT NULL          -- Full name. NVARCHAR to accept foreign names.
  document_type         VARCHAR(10) NOT NULL            -- CC, PASSPORT or OTHER (CHECK). Java enum DocumentType (Q-54).
  document              VARCHAR(20) NOT NULL            -- ID document number. UNIQUE (document_type, document) avoids duplicate customers.
  birth_date            DATE NOT NULL                   -- Date of birth. CHECK: not in the future (Q-54).
  phone                 VARCHAR(20) NOT NULL            -- Phone number: digits, spaces and one leading '+' (checked in the service).
  nationality           CHAR(2) NOT NULL                -- ISO 3166 country code, for example PT (CHECK: two letters; the list is Locale.getISOCountries()).
  email                 VARCHAR(100) NULL               -- Optional email.
  tax_number            CHAR(9) NULL                    -- Optional tax number (NIF). CHECK: digits only.
  UNIQUE (document_type, document)                      -- The same number can exist for two document types (v10).

roles
  id                    TINYINT IDENTITY PK             -- Internal role ID.
  name                  VARCHAR(20) NOT NULL UNIQUE     -- Role name: CLIENT, RECEPTIONIST, MANAGER, RESTAURANT, SUPPLIER (the 5 actor types of RF-02).

users
  id                    SMALLINT IDENTITY PK            -- Internal user ID.
  name                  NVARCHAR(100) NOT NULL          -- Staff name. The manager uses it to manage the team.
  username              VARCHAR(50) NOT NULL UNIQUE     -- Login name. Not case sensitive. The app trims spaces.
  -- The database hotel4you uses the collation SQL_Latin1_General_CP1_CI_AS (database/v1-create-database.sql).
  password_hash         VARCHAR(255) NOT NULL           -- Password hash. Hashed in the backend. Never stores plain text.
  role_id               TINYINT NOT NULL FK roles       -- User role. Sets the permissions.

reservations
  id                    INT IDENTITY PK                 -- Internal reservation ID.
  customer_id           INT NOT NULL FK customers       -- Customer who made the reservation.
  room_id               SMALLINT NOT NULL FK rooms      -- Reserved room.
  start_date            DATE NOT NULL                   -- Planned arrival date (first night).
  end_date              DATE NOT NULL                   -- Planned departure date.
  status                VARCHAR(15) NOT NULL DEFAULT 'reserved' -- Status: reserved, cancelled, checked_in, checked_out.
  checked_in_at         DATETIME2(0) NULL               -- Real check-in date and time. NULL = no check-in yet.
  checked_out_at        DATETIME2(0) NULL               -- Real check-out date and time.
  created_by_user_id    SMALLINT NOT NULL FK users      -- Staff member who created the reservation.

extra_prices
  id                    SMALLINT IDENTITY PK          -- Internal service ID.
  name                  NVARCHAR(100) NOT NULL UNIQUE -- Service name (e.g. spa, laundry, drinks, sea view, mountain view).
  type                  VARCHAR(20) NOT NULL          -- ROOM_EXTRA or PAID_SERVICE.
  price                 DECIMAL(8,2) NULL             -- Current service price per night. NULL = no price set (see decision 5).

reservation_extras
  reservation_id        INT NOT NULL FK reservations  -- Part of the primary key.
  extra_price_id        SMALLINT NOT NULL FK extra_prices -- Part of the primary key.
  unit_price            DECIMAL(8,2) NOT NULL         -- Saved price.
  charged_once          BIT NOT NULL DEFAULT 0        -- Part of the primary key. 1 = charge once (v26).

reservation_services
  id                    INT IDENTITY PK               -- Internal ID of the service in the reservation.
  reservation_id        INT NOT NULL FK reservations  -- Reservation of the service. NO ACTION (see decision 1).
  extra_price_id        SMALLINT NOT NULL FK extra_prices -- Service included or used.
  unit_price            DECIMAL(8,2) NULL             -- Price at that time. Does not change if the service price changes. NULL = no price.
  used_at               DATETIME2(0) NULL             -- When the service was used. For a room service request: the time of the request. NULL = included but not used yet.
  charged_once          BIT NOT NULL DEFAULT 0        -- 1 for an included paid service added after check-in (v26).

access_cards
  id                    INT IDENTITY PK                 -- Internal card ID.
  card_number           VARCHAR(20) NOT NULL UNIQUE     -- Magnetic card number (e.g. 12345). Never repeats (see decision 7).
  reservation_id        INT NULL FK reservations        -- Reservation of the customer who uses the card. NULL for staff. ON DELETE NO ACTION (see decision 1).
  user_id               SMALLINT NULL FK users          -- Staff member or manager who uses the card. NULL for customers.
  is_master             BIT NOT NULL DEFAULT 0          -- 1 = manager master card (opens all rooms and zones).
  active                BIT NOT NULL DEFAULT 1          -- 1 = card works; 0 = turned off (e.g. after check-out).
  blocked_at            DATETIME2(0) NULL               -- When the card was blocked. NULL = not blocked. The row is never deleted.
  access_code_hash      VARCHAR(255) NULL               -- BCrypt hash of the 6-character access code (card login). NULL = no code (SQL v17, H4Y-132).
  access_code           VARCHAR(6) NULL                 -- Readable access code, shown in the list of all cards (SQL v28, H4Y-218, Q-67). NULL = card issued before v28 (only the hash).

access_logs
  id                    INT IDENTITY PK                 -- Internal log ID.
  access_card_id        INT NOT NULL FK access_cards    -- Card that was swiped.
  location_id           TINYINT NULL FK locations       -- Location entered. NULL if it was a room.
  room_id               SMALLINT NULL FK rooms          -- Room entered. NULL if it was a location.
  entered_at            DATETIME2(0) NOT NULL           -- Date and time of the entry.

feedback
  id                    INT IDENTITY PK                 -- Internal ID of the suggestion or complaint.
  customer_id           INT NULL FK customers           -- Customer who gave the feedback. NULL = anonymous.
  reservation_id        INT NULL FK reservations        -- Stay that a complaint is about. NULL = no reservation. v23 (H4Y-192).
  type                  VARCHAR(10) NOT NULL            -- Type: suggestion, complaint.
  description           NVARCHAR(500) NOT NULL          -- Text written by the customer.
  created_at            DATETIME2(0) NOT NULL           -- Date and time the feedback was recorded.
```

## Groups

### Building and rooms
- `floors`: floors of the hotel. `number` is `SMALLINT` because it can be negative (-1 to 3). `description` is the name the manager sees.
- `room_types`: stored names `individual`, `duplo`, `familiar` (aligned with H4Y-26, user decision, 2026-10-30). Holds `capacity` and `base_price` per night.
- `rooms`: one row per room. Links to one floor and one room type. The view is not here. It is a service of the reservation (see below).
- `locations`: places with a card reader (pool, restaurant, bar). Each one is on one floor. Used to check staff access. `guest_card_access = 0` means a client card never opens the place. `requires_reservation = 1` means the zone needs a reservation to open with the client card. The name is unique per floor.
- `reservation_locations`: locations included in a reservation. Composite PK (`reservation_id`, `location_id`).

### Inventory
- `items`: stock items (towel, shampoo, sheet). `unit` is `'UNIT'` or `'KILOGRAM'` (`database/v31-alter-items-stock-unit.sql`, H4Y-196). `stock_quantity` is the current stock.
- `supplier_item_links`: links one supplier item code (`supplier_party_id`, `supplier_item_code`) to one `items` row. `database/v25-create-supplier-item-links.sql` (H4Y-195) creates it with the FK `fk_supplier_item_links_item` and index `ix_supplier_item_links_item`. Run v25 after v7.
- `stock_imports.supplier_party_id`: the `PartyIdentifier` of the Order file, so the import history filters by supplier (H4Y-203). `database/v27-alter-stock-imports-supplier-party.sql` adds it as NULL (old imports keep NULL and the filter uses `supplier_name`). Run v27 after v22.
- `stock_imports`: one row per supplier file load (XML or JSON). Holds the supplier, the file format, the user and the time. Linked movements identify every imported item and quantity. `database/v22-create-stock-imports.sql` (H4Y-125) creates it and adds `stock_movements.import_id` with the FK `fk_stock_movements_import`. Run v22 after v2 and v12.
- `room_items`: how many units of each item a room has. Composite PK (`room_id`, `item_id`). Set by the manager.
- `stock_movements`: every stock change. `type` is `in`, `use` or `out`. `quantity` is always positive. `exit_reason` (discard, return, loss) is only for `out`. `import_id` links to the supplier file load. Linked to the user who recorded it.

### People and security
- `customers`: hotel guests. The pair (`document_type`, `document`) is unique to avoid duplicates. Birth date, phone and nationality are required; email and tax number are optional (Q-54, v10). A customer with reservations cannot be removed (FK, Q-36).
- `roles`: the 5 actor types of RF-02: CLIENT, RECEPTIONIST, MANAGER, RESTAURANT, SUPPLIER. The seed creates all 5. Only receptionist, manager and restaurant get accounts (Q-13, Q-17).
- `users`: staff accounts. Store `password_hash` only. There is no `active` column: a user is not disabled by a flag (Q-36).

### Reservations and services
- `reservations`: one customer, one room, a date range and a `status` (reserved, cancelled, checked_in, checked_out). Stores the real check-in and check-out times and the user who created it. No price column: the total is computed from `base_price` and the services.
- `extra_prices`: SQL v14 creates the nine initial room extras and paid services without overwriting saved prices. `ROOM_EXTRA` and `PAID_SERVICE` use a price per night. [SQL v24](../../database/v24-alter-extra-prices-room-service.sql) adds `ROOM_SERVICE` for custom services with a price per request (H4Y-191). SQL v18 creates `reservation_services` for the requests. Run v18 and v24 after v14.
- `reservation_services`: services used in a reservation. `unit_price` is a copy of the price at that time. `used_at = NULL` means included but not used yet. Room service requests (food, drink, laundry) use this table. `used_at` is the time of the request. SQL v18 (H4Y-110) creates it. The room service save adds a row only for a `checked_in` reservation of the room.
- `reservation_extras`: v20 stores room extras and their saved prices. [SQL v26](../../database/v26-alter-reservation-extra-charges.sql) adds `charged_once` here and to `reservation_services`. The repository locks the reservation before it changes the extras. An extra added after check-in uses one charge. Existing entries keep their nightly charge. The reservation total uses only included service rows, where `used_at IS NULL`.

### Access control
- `access_cards`: a card belongs to a reservation (customer) or to a user (staff). `is_master = 1` opens everything. `blocked_at` records a block. SQL v16 (H4Y-121) creates it. Checks: `ck_access_cards_owner` (exactly one of `reservation_id` and `user_id`) and `ck_access_cards_master` (a master card has a `user_id`). The Java `CardType` is `MASTER` when `is_master = 1`, else `CLIENT`. SQL v17 (H4Y-132) adds `access_code_hash`: the BCrypt hash of the access code, like `users.password_hash`. [SQL v28](../../database/v28-alter-access-cards-readable-code.sql) (H4Y-218) adds `access_code`: the readable code, so the manager sees it in the list of all cards. Team decision Q-67: the team accepts the risk. This goes against the spirit of RNF-02, only for the card code; `users.password_hash` does not change. A new card saves the hash and the readable code. The login checks `access_code` when it is set, else `access_code_hash`. A card issued before v28 keeps only the hash: the list shows "—" and the login still works. Run v28 after v17.
- `access_logs`: every card swipe. It points to a location or to a room, not both (`ck_access_logs_place`). SQL v16 creates it with two plain indexes: (`access_card_id`, `entered_at`) and (`room_id`, `entered_at`).
- Places allowed for a card: no new table. A master card opens everything. A client card opens the zones that its reservation lists in `reservation_locations` (v13), within the rules of `locations.guest_card_access` and `locations.requires_reservation`. Staff cards follow the user role.
- First master card: v16 adds one master card (number `90001`) for the first user with the role MANAGER, only when no master card exists. A card number is not a secret. The script has no login data. If no manager exists yet, run v3 and then run v16 again.

### Feedback
- `feedback`: suggestion or complaint from a customer, with free text. The reception records it and the manager receives it (Q-18). `database/v19-create-feedback.sql` (H4Y-111) creates it. `customer_id` is NULL when the reception does not choose a client. `database/v23-alter-feedback-reservation.sql` (H4Y-192) adds `reservation_id`: only a complaint with a client can name one of the client's reservations. To delete a reservation, the backend first sets `reservation_id` to NULL in the same transaction, so the complaint stays. Run v23 after v9 and v19.

## Relationships

| Parent | Child | FK | Required | ON DELETE |
|---|---|---|---|---|
| floors | rooms | floor_id | yes | NO ACTION |
| floors | locations | floor_id | yes | NO ACTION |
| room_types | rooms | room_type_id | yes | NO ACTION |
| rooms | room_items | room_id | yes | NO ACTION |
| items | room_items | item_id | yes | NO ACTION |
| items | supplier_item_links | item_id | yes | NO ACTION |
| items | stock_movements | item_id | yes | NO ACTION |
| roles | users | role_id | yes | NO ACTION |
| reservations | reservation_locations | reservation_id | yes | NO ACTION |
| locations | reservation_locations | location_id | yes | NO ACTION |
| users | stock_imports | user_id | yes | NO ACTION |
| stock_imports | stock_movements | import_id | no | NO ACTION |
| users | reservations | created_by_user_id | yes | NO ACTION |
| users | stock_movements | user_id | yes | NO ACTION |
| users | access_cards | user_id | no | NO ACTION |
| customers | reservations | customer_id | yes | NO ACTION |
| customers | feedback | customer_id | no | NO ACTION |
| reservations | feedback | reservation_id | no | NO ACTION |
| rooms | reservations | room_id | yes | NO ACTION |
| reservations | reservation_services | reservation_id | yes | NO ACTION |
| extra_prices | reservation_services | extra_price_id | yes | NO ACTION |
| reservations | reservation_extras | reservation_id | yes | NO ACTION |
| extra_prices | reservation_extras | extra_price_id | yes | NO ACTION |
| reservations | access_cards | reservation_id | no | NO ACTION |
| access_cards | access_logs | access_card_id | yes | NO ACTION |
| locations | access_logs | location_id | no | NO ACTION |
| rooms | access_logs | room_id | no | NO ACTION |

## Constraints

Passwords are hashed in the backend code. The database only stores `password_hash`.

T-SQL has no boolean type. Do not compare two conditions with `=` or `<>`. Use AND/OR.

| Table | Constraint |
|---|---|
| room_types | `capacity > 0`, `base_price IS NULL OR base_price >= 0` |
| locations | `UNIQUE (floor_id, name)`; `guest_card_access` default 0; `requires_reservation` default 0 |
| reservation_locations | PK (`reservation_id`, `location_id`) |
| items | `name` UNIQUE; `stock_quantity >= 0`; `ck_items_unit_price`: `unit_price IS NULL OR unit_price >= 0`; `ck_items_tax_percent`: `tax_percent IS NULL OR (tax_percent >= 0 AND tax_percent <= 100)`; `ck_items_tax_location`: `tax_location IS NULL OR LEN(LTRIM(RTRIM(tax_location))) > 0` (v32, H4Y-197) |
| supplier_item_links | `uq_supplier_item_links_code`: `UNIQUE (supplier_party_id, supplier_item_code)`; `ck_supplier_item_links_party`: `LEN(LTRIM(RTRIM(supplier_party_id))) > 0`; `ck_supplier_item_links_code`: `LEN(LTRIM(RTRIM(supplier_item_code))) > 0` (v25, H4Y-195) |
| room_items | PK (`room_id`, `item_id`); `quantity > 0` |
| extra_prices | `name` UNIQUE; `type IN ('ROOM_EXTRA','PAID_SERVICE','ROOM_SERVICE')` (v24); `price IS NULL OR price >= 0` |
| reservations | `end_date > start_date`; `status` in the 4 values, default `'reserved'`; check-in and check-out dates match the status (see below); `checked_out_at >= checked_in_at` |
| reservation_services | All FKs NO ACTION. An included paid service requires a non-negative price. The filtered unique index covers reservation, catalogue entry and charge frequency where `used_at IS NULL` (v26). |
| reservation_extras | One row per reservation, catalogue entry and charge frequency (v26); `unit_price >= 0`. |
| access_cards | card belongs to a reservation OR a user; `is_master = 0 OR user_id IS NOT NULL`; `card_number` UNIQUE; `ck_access_cards_access_code`: `access_code IS NULL OR LEN(access_code) = 6` (v28, H4Y-218) |
| access_logs | entry is in a location OR a room |
| stock_movements | `type IN ('in','use','out')`; `quantity > 0` (v12). v15 (H4Y-106) adds `ck_stock_movements_exit_reason`: `exit_reason IN ('discard','return','loss')` or NULL, and `ck_stock_movements_type_reason`: an `out` has a reason, an `in` or a `use` has none. v32 (H4Y-197) adds `ck_stock_movements_unit_price`, `ck_stock_movements_tax_percent` (`0` to `100`) and `ck_stock_movements_tax_location` (nullable). |
| stock_imports | `supplier_name` NOT NULL; `ck_stock_imports_file_format`: `file_format IN ('xml','json')` (v22, H4Y-125); `ck_stock_imports_supplier_party`: `supplier_party_id IS NULL OR LEN(LTRIM(RTRIM(supplier_party_id))) > 0` (v27, H4Y-203); `ck_stock_imports_order_number`: `order_number IS NULL OR LEN(LTRIM(RTRIM(order_number))) > 0` (v32, H4Y-197) |
| items | `name` UNIQUE; `stock_quantity >= 0` (v7); `ck_items_unit`: `unit IN ('UNIT', 'KILOGRAM')` (v31, H4Y-196); v32 (H4Y-197) adds `ck_items_unit_price`, `ck_items_tax_percent` (`0` to `100`) and `ck_items_tax_location` (nullable). |
| feedback | `type IN ('suggestion','complaint')`; `ck_feedback_description`: `LEN(description) > 0` (v19, H4Y-111); `ck_feedback_reservation`: `reservation_id IS NULL OR (type = 'complaint' AND customer_id IS NOT NULL)` (v23, H4Y-192) |

CHECK constraints that need AND/OR:

```sql
-- reservations
CHECK ((status IN ('checked_in','checked_out') AND checked_in_at IS NOT NULL)
    OR (status IN ('reserved','cancelled')      AND checked_in_at IS NULL))
CHECK ((status = 'checked_out' AND checked_out_at IS NOT NULL)
    OR (status <> 'checked_out' AND checked_out_at IS NULL))

-- access_cards
CHECK ((reservation_id IS NOT NULL AND user_id IS NULL)
    OR (reservation_id IS NULL AND user_id IS NOT NULL))

-- access_logs
CHECK ((location_id IS NOT NULL AND room_id IS NULL)
    OR (location_id IS NULL AND room_id IS NOT NULL))
```

## Indexes

SQL Server does not create indexes on FK columns. Add only the indexes that the main queries need:

```sql
-- Availability and overlap check
CREATE INDEX ix_reservations_room_dates  ON reservations (room_id, start_date, end_date);

-- Manager report: places visited by card X
CREATE INDEX ix_access_logs_card_time    ON access_logs (access_card_id, entered_at);

-- Manager report: cards that entered room Y
CREATE INDEX ix_access_logs_room_time    ON access_logs (room_id, entered_at);

-- FK scans: delete of reservation children, and the "card exists" check on reservation delete
CREATE INDEX ix_reservation_services_reservation ON reservation_services (reservation_id);
CREATE INDEX ix_access_cards_reservation         ON access_cards (reservation_id) WHERE reservation_id IS NOT NULL;

-- Stock history per item (not in v12: the story that lists the movements adds it)
CREATE INDEX ix_stock_movements_item_time ON stock_movements (item_id, moved_at);

-- Lookups of supplier links for one item (v25, H4Y-195)
CREATE INDEX ix_supplier_item_links_item ON supplier_item_links (item_id);
```

## Decisions

1. **Delete rules**: keep `NO ACTION` on `access_cards.reservation_id` and `access_logs.access_card_id`. The backend issues a card only at check-in. The manager can delete only a reservation in the state `reserved` (a cancelled one stays in the history, Q-05), so no card exists at that time. If a card exists, the delete fails. This is correct: it protects the access history. Do not use CASCADE here. The same rule applies to `reservation_services`, `reservation_locations` and `feedback.reservation_id`: all FKs are `NO ACTION`. A linked complaint stays: the delete sets its `reservation_id` to NULL (H4Y-192). To delete a reservation (RF-22, only in the state `reserved`), the backend deletes its children in the same transaction, then the reservation (Q-36).
2. **Overlap**: the backend checks overlap before the INSERT, in the same transaction. Overlap rule: `new.start_date < existing.end_date AND new.end_date > existing.start_date`, with `existing.status NOT IN ('cancelled', 'checked_out')` (H4Y-212, Q-68: a checked-out reservation frees the room). No trigger. A transaction alone does not stop two parallel requests. Lock the room first in the same transaction, for example `SELECT id FROM rooms WITH (UPDLOCK, HOLDLOCK) WHERE id = @room_id`, or use `SERIALIZABLE`.
3. **Stock**: the backend updates `items.stock_quantity` and inserts into `stock_movements` in one transaction. If a `use` or `out` makes the stock negative, the CHECK `stock_quantity >= 0` fails. The backend catches the error, does a rollback and shows a message.
4. **Password hash size**: `VARCHAR(255)`. A `VARCHAR` stores only the real length, so this costs no extra space.
5. **Price**: multiply the nights by the sum of the current room type base price, saved room extras and included paid services. A missing base price prevents the calculation. Room service requests are separate.
6. **Cancelled after check-in**: not allowed. After check-in, the stay ends with a check-out, not a cancel.

7. **Card number**: `card_number` is plain UNIQUE. A card number never repeats. The backend sets `active = 0` at check-out. A block sets `blocked_at`. The card row is never deleted, so `access_logs` stay as history (RF-30, Q-26, Q-31).
8. **Room items per room**: the manager sets items for each room (`room_items` links `rooms` and `items`). This is more flexible than per room type and costs only one extra row per item. A room or an item with rows here cannot be deleted (NO ACTION, SQL error 547). Removing a row removes only that item from the room.
9. **Views**: "sea view" and "mountain view" are two rows in `extra_prices`, linked by `reservation_extras`. The backend replaces the other view in the same transaction and keeps its charge frequency (Q-37, H4Y-200).
10. **Room service**: a request for an initial or manager-created service is a `reservation_services` row. `used_at` is the request time (Q-33, H4Y-191).
11. **Zones and the client card**: the backend decides in this order. (a) `guest_card_access = 0`: refuse the client card (bar, conference rooms, garage, storeroom, private pools, spa; Q-20). (b) `guest_card_access = 1` and `requires_reservation = 0`: open. (c) `guest_card_access = 1` and `requires_reservation = 1`: open only if `reservation_locations` lists the place for that reservation (restaurant and pool; Q-09, Q-32, RF-18). We chose one extra BIT column because it is the simplest way to say "never". The default is 0, so a new zone is closed to client cards until the manager opens it. Staff and master cards do not use these two flags.
12. **Stock import and exit**: one supplier file load (XML or JSON in the Order format, H4Y-195; statement update 2026-11-06) is one `stock_imports` row. `file_format` keeps the format, so the report and a later check show which reader read the file (H4Y-84, Q-59). Its movements point to it by `import_id`. The supplier is stored here only (RF-28, Q-10). Import every item from a valid XML or JSON file. Item lookup checks `supplier_item_links` by `(supplier_party_id, supplier_item_code)` first (`database/v25-create-supplier-item-links.sql`, H4Y-195), then `items.name` without case, and creates missing `items` rows (Q-10, Q-38; PR #20 decision, 2026-10-21). Save the new catalogue items, supplier links, import, ENTRY movements and balances in one transaction. A failed save undoes the whole import. No rejected-item field is needed. `database/v12-create-stock-movements.sql` (H4Y-90) creates `stock_movements` without `exit_reason`, `import_id` and the history index. `database/v15-alter-stock-movements-exit-reason.sql` (H4Y-106) adds `exit_reason` and its two CHECKs. `database/v22-create-stock-imports.sql` (H4Y-125) adds `stock_imports` and `import_id`. `exit_reason` (discard, return, loss) explains an `out` (Q-34). `items.unit` gives the unit (Q-38).
13. **Zone removal**: the backend deletes the `locations` row. If another row references it (FK NO ACTION, SQL error 547), the delete fails and the backend shows 'A zona tem associações e não pode ser removida.' (Q-36, H4Y-28).

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: main session, Claude Code (claude-opus-5-5), 2026-10-17; doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-17; PR-20 import decision review by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; merge-conflict resolution by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; H4Y-28 floors view by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; H4Y-28 zone merge by doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-26; PR-32 seed example by pr-fixer, Claude Code (claude-opus-5-5), 2026-10-27; H4Y-26 room type name alignment, OpenAI Codex (gpt-6.1-sol), 2026-10-30. H4Y-26 base price by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-25 room type integration, OpenAI Codex (gpt-6.1-sol), 2026-10-30; review fixes by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-52 client CRUD (Q-54) by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; Created by: BorjaTiago. Updated by: BorjaTiago. AI use: main session, Claude Code (claude-opus-5-5), 2026-10-17; doc-updater, Claude Code (claude-sonnet-5-5), 2026-11-13; pr-fixer merge by Claude Code (claude-sonnet-5-5), 2026-11-13. H4Y-90 stock entry by Claude Code (claude-opus-5-5), 2026-11-16. H4Y-90 PR #65 review fixes by Claude Code (claude-opus-5-5), 2026-11-17; H4Y-90 merge of main (H4Y-93) by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-91 room items docs, Claude Code (claude-haiku-5-5), 2026-11-17; H4Y-91 merge of main by Claude Code (claude-opus-5-5), 2026-11-20; tdd-guide, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-132 access code column by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-106 stock use and exit by Claude Code (claude-opus-5-5), 2026-11-22; Created by: BorjaTiago. Updated by: lukassperandio. AI use: main session, Claude Code (claude-opus-5-5), 2026-10-17; H4Y-110 room service request by Claude Code (claude-opus-5-5), 2026-11-24; merge with main after H4Y-106 by Claude Code (claude-opus-5-5), 2026-11-25; PR #88 merge-conflict resolution, Claude Code (claude-opus-5-5), 2026-11-27; H4Y-111 suggestion and complaint by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-111 merge of main by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-125 and H4Y-126 XML and JSON supplier import by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-179 prod database on SQL Server 2016 by Claude Code (claude-opus-5-5), 2026-11-29; PR #97 merge of main (v20 and v21 from main, stock import moved to v22), Claude Code (claude-opus-5-5), 2026-12-01; H4Y-192 complaint linked to a reservation by Claude Code (claude-opus-5-5), 2026-12-09; docs, Copilot (gemini-4-neon), 2026-12-14; H4Y-203 import filter by supplier, Claude Code (claude-opus-5-5), 2026-12-17; H4Y-218 readable card access code by Claude Code (claude-opus-5-5), 2026-12-20; H4Y-212 room free after check-out (Q-68), Claude Code (claude-opus-5-5), 2026-12-21; merge with main after H4Y-212 (PR #114) by Claude Code (claude-opus-5-5), 2026-12-30; H4Y-197 price, VAT and order header by Copilot (gemini-4-neon), 2026-12-30; H4Y-196 stock units (v31) by docs, Copilot (gemini-4-neon), 2026-12-30. Reviewed by: pending.
