-- H4Y-191: allow custom room services in the existing price catalogue.
-- Run after v14. Existing catalogue entries and requests keep their data.
-- Set the numbered migration name when the team reserves it.
USE hotel4you;

IF OBJECT_ID('dbo.extra_prices', 'U') IS NULL
    THROW 50201, 'Execute primeiro o script v14 (preços extra).', 1;

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF EXISTS (SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID('dbo.extra_prices')
        AND name = 'ck_extra_prices_type' AND CHARINDEX('ROOM_SERVICE', definition) = 0)
    ALTER TABLE dbo.extra_prices DROP CONSTRAINT ck_extra_prices_type;

IF OBJECT_ID('dbo.ck_extra_prices_type', 'C') IS NULL
    ALTER TABLE dbo.extra_prices WITH CHECK ADD CONSTRAINT ck_extra_prices_type
        CHECK (type IN ('ROOM_EXTRA', 'PAID_SERVICE', 'ROOM_SERVICE'));

COMMIT TRANSACTION;
