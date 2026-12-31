# Database - ER Diagram

Diagram of the schema in [schema.md](schema.md). View it on GitHub or at mermaid.live.

```mermaid
erDiagram
    floors ||--o{ rooms : "floor_id"
    floors ||--o{ locations : "floor_id"
    room_types ||--o{ rooms : "room_type_id"
    rooms ||--o{ room_items : "room_id"
    items ||--o{ room_items : "item_id"
    items ||--o{ supplier_item_links : "item_id"
    items ||--o{ stock_movements : "item_id"
    roles ||--o{ users : "role_id"
    reservations ||--o{ reservation_locations : "reservation_id"
    locations ||--o{ reservation_locations : "location_id"
    users ||--o{ stock_imports : "user_id"
    stock_imports |o--o{ stock_movements : "import_id"
    users ||--o{ reservations : "created_by_user_id"
    users ||--o{ stock_movements : "user_id"
    users |o--o{ access_cards : "user_id"
    customers ||--o{ reservations : "customer_id"
    customers |o--o{ feedback : "customer_id"
    reservations |o--o{ feedback : "reservation_id"
    rooms ||--o{ reservations : "room_id"
    reservations ||--o{ reservation_services : "reservation_id"
    extra_prices ||--o{ reservation_services : "extra_price_id"
    reservations ||--o{ reservation_extras : "reservation_id"
    extra_prices ||--o{ reservation_extras : "extra_price_id"
    reservations |o--o{ access_cards : "reservation_id"
    access_cards ||--o{ access_logs : "access_card_id"
    locations |o--o{ access_logs : "location_id"
    rooms |o--o{ access_logs : "room_id"

    floors {
        TINYINT id PK
        SMALLINT number UK
        NVARCHAR100 description
    }
    room_types {
        TINYINT id PK
        VARCHAR20 name UK
        TINYINT capacity
        DECIMAL base_price "nullable"
    }
    rooms {
        SMALLINT id PK
        SMALLINT number UK
        TINYINT floor_id FK
        TINYINT room_type_id FK
    }
    locations {
        TINYINT id PK
        VARCHAR50 name "unique per floor"
        TINYINT floor_id FK
        BIT guest_card_access
        BIT requires_reservation
    }
    reservation_locations {
        INT reservation_id PK,FK
        TINYINT location_id PK,FK
    }
    items {
        SMALLINT id PK
        VARCHAR100 name UK
        VARCHAR20 unit "UNIT or KILOGRAM (v31, H4Y-196)"
        INT stock_quantity
        DECIMAL unit_price "nullable, last imported price per unit (v32, H4Y-197)"
        DECIMAL tax_percent "nullable, last imported VAT % (v32, H4Y-197)"
        VARCHAR20 tax_location "nullable, VAT location (v32, H4Y-197)"
    }
    supplier_item_links {
        INT id PK
        SMALLINT item_id FK
        VARCHAR50 supplier_party_id UK "with supplier_item_code (v25, H4Y-195)"
        VARCHAR50 supplier_item_code UK "with supplier_party_id (v25, H4Y-195)"
    }
    room_items {
        SMALLINT room_id PK,FK
        SMALLINT item_id PK,FK
        TINYINT quantity
    }
    stock_imports {
        INT id PK
        DATETIME2 loaded_at
        SMALLINT user_id FK
        VARCHAR100 supplier_name
        VARCHAR4 file_format
        VARCHAR50 supplier_party_id "NULL before v27 (H4Y-203)"
        VARCHAR50 order_number "nullable, Order Header (v32, H4Y-197)"
        DATE order_date "nullable, Order Header (v32, H4Y-197)"
    }
    stock_movements {
        INT id PK
        SMALLINT item_id FK
        VARCHAR5 type
        VARCHAR10 exit_reason "nullable, only for out (v15, H4Y-106)"
        SMALLINT quantity
        DATETIME2 moved_at
        SMALLINT user_id FK
        INT import_id FK "nullable, supplier file load (v20, H4Y-125)"
        DECIMAL unit_price "nullable, imported price per unit (v32, H4Y-197)"
        DECIMAL tax_percent "nullable, imported VAT % (v32, H4Y-197)"
        VARCHAR20 tax_location "nullable, VAT location (v32, H4Y-197)"
    }
    customers {
        INT id PK
        NVARCHAR100 name
        VARCHAR10 document_type UK "with document"
        VARCHAR20 document UK "with document_type"
        DATE birth_date
        VARCHAR20 phone
        CHAR2 nationality
        VARCHAR100 email "nullable"
        CHAR9 tax_number "nullable"
    }
    roles {
        TINYINT id PK
        VARCHAR20 name UK
    }
    users {
        SMALLINT id PK
        NVARCHAR100 name
        VARCHAR50 username UK
        VARCHAR255 password_hash
        TINYINT role_id FK
    }
    reservations {
        INT id PK
        INT customer_id FK
        SMALLINT room_id FK
        DATE start_date
        DATE end_date
        VARCHAR15 status
        DATETIME2 checked_in_at
        DATETIME2 checked_out_at
        SMALLINT created_by_user_id FK
    }
    extra_prices {
        SMALLINT id PK
        NVARCHAR100 name UK
        VARCHAR20 type "ROOM_EXTRA, PAID_SERVICE or ROOM_SERVICE"
        DECIMAL price "nullable, per night"
    }
    reservation_extras {
        INT reservation_id PK,FK
        SMALLINT extra_price_id PK,FK
        DECIMAL unit_price "saved price"
        BIT charged_once PK "default 0, v26"
    }
    reservation_services {
        INT id PK
        INT reservation_id FK
        SMALLINT extra_price_id FK
        DECIMAL unit_price "nullable"
        DATETIME2 used_at
        BIT charged_once "default 0, v26"
    }
    access_cards {
        INT id PK
        VARCHAR20 card_number UK
        INT reservation_id FK
        SMALLINT user_id FK
        BIT is_master
        BIT active
        DATETIME2 blocked_at "nullable"
        VARCHAR255 access_code_hash "nullable"
        VARCHAR6 access_code "nullable, v28 (H4Y-218)"
    }
    access_logs {
        INT id PK
        INT access_card_id FK
        TINYINT location_id FK
        SMALLINT room_id FK
        DATETIME2 entered_at
    }
    feedback {
        INT id PK
        INT customer_id FK "nullable"
        INT reservation_id FK "nullable, complaint only"
        VARCHAR10 type
        NVARCHAR500 description
        DATETIME2 created_at
    }
```

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: PR-20 import decision review by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; H4Y-28 floors view by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; H4Y-52 client CRUD (Q-54) by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12. H4Y-90 PR #65 review fixes by Claude Code (claude-opus-5-5), 2026-11-17; H4Y-90 merge of main (H4Y-93) by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-132 access code column by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-106 stock use and exit by Claude Code (claude-opus-5-5), 2026-11-22; H4Y-125 and H4Y-126 XML and JSON supplier import by Claude Code (claude-opus-5-5), 2026-11-27; PR #97 merge of main (v20 and v21 from main, stock import moved to v22), Claude Code (claude-opus-5-5), 2026-12-01; H4Y-192 complaint linked to a reservation by Claude Code (claude-opus-5-5), 2026-12-09; docs, Copilot (gemini-4-neon), 2026-12-14; H4Y-203 import filter by supplier, Claude Code (claude-opus-5-5), 2026-12-17; H4Y-218 readable card access code by Claude Code (claude-opus-5-5), 2026-12-20; H4Y-197 price, VAT and order header by Copilot (gemini-4-neon), 2026-12-30; H4Y-196 stock units (v31) by docs, Copilot (gemini-4-neon), 2026-12-30. Reviewed by: pending.
