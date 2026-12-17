-- v25: create the supplier_item_links table (H4Y-195).
-- One row links a supplier item code to one item of the stock catalogue.
-- A supplier party can use a code only once, so the pair is unique.
-- Run after v7 (items).
-- You can run it again: it skips what already exists.
-- Each GO starts a new batch, so the next batch sees the new table.

USE hotel4you;

IF OBJECT_ID('items', 'U') IS NULL
    THROW 50250, 'v25: the items table does not exist. Run v7 first.', 1;
GO

-- Table: supplier_item_links
IF OBJECT_ID('supplier_item_links', 'U') IS NULL
    CREATE TABLE supplier_item_links (
        id                 INT         IDENTITY NOT NULL,
        item_id            SMALLINT    NOT NULL,
        supplier_party_id  VARCHAR(50) NOT NULL,
        supplier_item_code VARCHAR(50) NOT NULL,
        CONSTRAINT pk_supplier_item_links       PRIMARY KEY (id),
        CONSTRAINT fk_supplier_item_links_item  FOREIGN KEY (item_id) REFERENCES items (id),
        CONSTRAINT uq_supplier_item_links_code  UNIQUE (supplier_party_id, supplier_item_code),
        CONSTRAINT ck_supplier_item_links_party CHECK (LEN(LTRIM(RTRIM(supplier_party_id))) > 0),
        CONSTRAINT ck_supplier_item_links_code  CHECK (LEN(LTRIM(RTRIM(supplier_item_code))) > 0)
    );
GO

-- Index on the foreign key, for lookups of the links of one item.
IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE name = 'ix_supplier_item_links_item'
                 AND object_id = OBJECT_ID('supplier_item_links'))
    CREATE INDEX ix_supplier_item_links_item ON supplier_item_links (item_id);
GO
