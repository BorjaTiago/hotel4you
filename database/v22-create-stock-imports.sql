-- v22: create the stock_imports table for the supplier file imports (H4Y-125, RF-28, Q-10).
-- One row is one load of a supplier file (XML or JSON). stock_movements.import_id links each
-- entry of the file to its load, so the import report is the import row with its movements.
-- Run after v2 (users) and v12 (stock_movements). Do not change v12.
-- You can run it again: it skips what already exists.
-- Each GO starts a new batch, so the next batch sees the new table and column.

USE hotel4you;

IF OBJECT_ID('stock_movements', 'U') IS NULL
    THROW 50200, 'v22: the stock_movements table does not exist. Run v12 first.', 1;
GO

-- Table: stock_imports
IF OBJECT_ID('stock_imports', 'U') IS NULL
    CREATE TABLE stock_imports (
        id            INT           IDENTITY NOT NULL,
        loaded_at     DATETIME2(0)  NOT NULL,
        user_id       SMALLINT      NOT NULL,
        supplier_name VARCHAR(100)  NOT NULL,
        file_format   VARCHAR(4)    NOT NULL,
        CONSTRAINT pk_stock_imports             PRIMARY KEY (id),
        CONSTRAINT fk_stock_imports_user        FOREIGN KEY (user_id) REFERENCES users (id),
        CONSTRAINT ck_stock_imports_file_format CHECK (file_format IN ('xml', 'json'))
    );
GO

-- NULL = a movement entered by hand. Old rows stay valid.
IF COL_LENGTH('stock_movements', 'import_id') IS NULL
    ALTER TABLE stock_movements ADD import_id INT NULL;
GO

IF OBJECT_ID('fk_stock_movements_import', 'F') IS NULL
    ALTER TABLE stock_movements ADD CONSTRAINT fk_stock_movements_import
        FOREIGN KEY (import_id) REFERENCES stock_imports (id);
GO
