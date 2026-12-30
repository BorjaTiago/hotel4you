-- v32: add unit price, VAT percentage/location and order number/date to stock tables (H4Y-197, RF-28).
-- items keeps the latest imported unit price and VAT (G6, G7).
-- stock_movements keeps the unit price and VAT of each import movement (G6, G20).
-- stock_imports keeps the order number and order date from the file header (G11).
-- All new columns are NULL so existing items, movements and imports keep working.
-- Run after v7 (items), v12 (stock_movements) and v22 (stock_imports). Do not change earlier scripts.
-- You can run it again: it skips what already exists.
-- Each GO starts a new batch, so the next batch sees the new columns.

USE hotel4you;

IF OBJECT_ID('items', 'U') IS NULL
    THROW 50320, 'v32: the items table does not exist. Run v7 first.', 1;

IF OBJECT_ID('stock_movements', 'U') IS NULL
    THROW 50321, 'v32: the stock_movements table does not exist. Run v12 first.', 1;

IF OBJECT_ID('stock_imports', 'U') IS NULL
    THROW 50322, 'v32: the stock_imports table does not exist. Run v22 first.', 1;
GO

IF COL_LENGTH('items', 'unit_price') IS NULL
    ALTER TABLE items ADD unit_price DECIMAL(12, 4) NULL;
GO

IF COL_LENGTH('items', 'tax_percent') IS NULL
    ALTER TABLE items ADD tax_percent DECIMAL(7, 4) NULL;
GO

IF COL_LENGTH('items', 'tax_location') IS NULL
    ALTER TABLE items ADD tax_location VARCHAR(20) NULL;
GO

IF OBJECT_ID('ck_items_unit_price', 'C') IS NULL
    ALTER TABLE items ADD CONSTRAINT ck_items_unit_price
        CHECK (unit_price IS NULL OR unit_price >= 0);
GO

IF OBJECT_ID('ck_items_tax_percent', 'C') IS NULL
    ALTER TABLE items ADD CONSTRAINT ck_items_tax_percent
        CHECK (tax_percent IS NULL OR (tax_percent >= 0 AND tax_percent <= 100));
GO

IF OBJECT_ID('ck_items_tax_location', 'C') IS NULL
    ALTER TABLE items ADD CONSTRAINT ck_items_tax_location
        CHECK (tax_location IS NULL OR LEN(LTRIM(RTRIM(tax_location))) > 0);
GO

IF COL_LENGTH('stock_movements', 'unit_price') IS NULL
    ALTER TABLE stock_movements ADD unit_price DECIMAL(12, 4) NULL;
GO

IF COL_LENGTH('stock_movements', 'tax_percent') IS NULL
    ALTER TABLE stock_movements ADD tax_percent DECIMAL(7, 4) NULL;
GO

IF COL_LENGTH('stock_movements', 'tax_location') IS NULL
    ALTER TABLE stock_movements ADD tax_location VARCHAR(20) NULL;
GO

IF OBJECT_ID('ck_stock_movements_unit_price', 'C') IS NULL
    ALTER TABLE stock_movements ADD CONSTRAINT ck_stock_movements_unit_price
        CHECK (unit_price IS NULL OR unit_price >= 0);
GO

IF OBJECT_ID('ck_stock_movements_tax_percent', 'C') IS NULL
    ALTER TABLE stock_movements ADD CONSTRAINT ck_stock_movements_tax_percent
        CHECK (tax_percent IS NULL OR (tax_percent >= 0 AND tax_percent <= 100));
GO

IF OBJECT_ID('ck_stock_movements_tax_location', 'C') IS NULL
    ALTER TABLE stock_movements ADD CONSTRAINT ck_stock_movements_tax_location
        CHECK (tax_location IS NULL OR LEN(LTRIM(RTRIM(tax_location))) > 0);
GO

IF COL_LENGTH('stock_imports', 'order_number') IS NULL
    ALTER TABLE stock_imports ADD order_number VARCHAR(50) NULL;
GO

IF COL_LENGTH('stock_imports', 'order_date') IS NULL
    ALTER TABLE stock_imports ADD order_date DATE NULL;
GO

IF OBJECT_ID('ck_stock_imports_order_number', 'C') IS NULL
    ALTER TABLE stock_imports ADD CONSTRAINT ck_stock_imports_order_number
        CHECK (order_number IS NULL OR LEN(LTRIM(RTRIM(order_number))) > 0);
GO
