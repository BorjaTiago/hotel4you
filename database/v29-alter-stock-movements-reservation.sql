-- v29: link a stock use to its reservation (H4Y-213).
-- Run after v9 and v12. Existing movements keep an empty link.
USE hotel4you;

IF OBJECT_ID('dbo.reservations', 'U') IS NULL OR OBJECT_ID('dbo.stock_movements', 'U') IS NULL
    THROW 50204, N'Execute primeiro os scripts v9 e v12 (reservas e movimentos de stock).', 1;

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF COL_LENGTH('dbo.stock_movements', 'reservation_id') IS NULL
    ALTER TABLE dbo.stock_movements ADD reservation_id INT NULL;

IF OBJECT_ID('dbo.fk_stock_movements_reservation', 'F') IS NULL
    EXEC (N'ALTER TABLE dbo.stock_movements ADD CONSTRAINT fk_stock_movements_reservation
        FOREIGN KEY (reservation_id) REFERENCES dbo.reservations(id);');

IF OBJECT_ID('dbo.ck_stock_movements_reservation_use', 'C') IS NULL
    EXEC (N'ALTER TABLE dbo.stock_movements ADD CONSTRAINT ck_stock_movements_reservation_use
        CHECK (reservation_id IS NULL OR type = ''use'');');

IF COL_LENGTH('dbo.stock_movements', 'charged_unit_price') IS NULL
    ALTER TABLE dbo.stock_movements ADD charged_unit_price DECIMAL(18,4) NULL,
        charged_vat_percent DECIMAL(18,6) NULL, charged_vat_amount DECIMAL(19,2) NULL;

IF OBJECT_ID('dbo.ck_stock_movements_reservation_charge', 'C') IS NULL
    EXEC (N'ALTER TABLE dbo.stock_movements ADD CONSTRAINT ck_stock_movements_reservation_charge
        CHECK ((reservation_id IS NULL AND charged_unit_price IS NULL AND charged_vat_percent IS NULL
                    AND charged_vat_amount IS NULL)
            OR (reservation_id IS NOT NULL AND charged_unit_price IS NOT NULL AND charged_unit_price >= 0
                    AND charged_vat_percent IS NOT NULL AND charged_vat_percent >= 0
                    AND charged_vat_amount IS NOT NULL AND charged_vat_amount >= 0));');

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID('dbo.stock_movements') AND name = 'ix_stock_movements_reservation'
)
    EXEC (N'CREATE INDEX ix_stock_movements_reservation ON dbo.stock_movements (reservation_id)
        WHERE reservation_id IS NOT NULL;');

COMMIT TRANSACTION;
