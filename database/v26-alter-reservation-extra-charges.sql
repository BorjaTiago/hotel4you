-- v26: save the frequency of each reservation extra or paid service (H4Y-200).
-- Run after v20 and v21. Existing entries keep their nightly charges.
USE hotel4you;

IF OBJECT_ID('dbo.reservation_extras', 'U') IS NULL OR OBJECT_ID('dbo.reservation_services', 'U') IS NULL
    THROW 50202, N'Execute primeiro os scripts v20 e v21 (extras da reserva).', 1;

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF COL_LENGTH('dbo.reservation_extras', 'charged_once') IS NULL
    ALTER TABLE dbo.reservation_extras ADD charged_once BIT NOT NULL
        CONSTRAINT df_reservation_extras_charged_once DEFAULT (0);

IF COL_LENGTH('dbo.reservation_services', 'charged_once') IS NULL
    ALTER TABLE dbo.reservation_services ADD charged_once BIT NOT NULL
        CONSTRAINT df_reservation_services_charged_once DEFAULT (0);

-- A nightly charge and a one-time charge can share the same catalogue entry.
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes i
    JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
    JOIN sys.columns c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
    WHERE i.object_id = OBJECT_ID('dbo.reservation_extras')
      AND i.name = 'pk_reservation_extras' AND c.name = 'charged_once' AND ic.key_ordinal > 0
)
BEGIN
    ALTER TABLE dbo.reservation_extras DROP CONSTRAINT pk_reservation_extras;
    EXEC (N'ALTER TABLE dbo.reservation_extras ADD CONSTRAINT pk_reservation_extras
        PRIMARY KEY (reservation_id, extra_price_id, charged_once);');
END;

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes i
    JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
    JOIN sys.columns c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
    WHERE i.object_id = OBJECT_ID('dbo.reservation_services')
      AND i.name = 'uq_reservation_services_included' AND c.name = 'charged_once' AND ic.key_ordinal > 0
)
BEGIN
    DROP INDEX uq_reservation_services_included ON dbo.reservation_services;
    EXEC (N'CREATE UNIQUE INDEX uq_reservation_services_included
        ON dbo.reservation_services (reservation_id, extra_price_id, charged_once) WHERE used_at IS NULL;');
END;

COMMIT TRANSACTION;
