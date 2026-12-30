-- v28: convert legacy item units to StockUnit values (UNIT or KILOGRAM) and enforce the
-- allowed values with a CHECK constraint (H4Y-196, G5).
-- Legacy "unidade", "frasco" and unknown units become UNIT; "kg" becomes KILOGRAM.
-- Run after v7 (items). Do not change v7.
-- You can run it again: it skips what already exists.

USE hotel4you;

IF OBJECT_ID('items', 'U') IS NULL
    THROW 50280, 'v28: the items table does not exist. Run v7 first.', 1;
GO

UPDATE items
SET unit = CASE
    WHEN LOWER(LTRIM(RTRIM(unit))) IN ('kg', 'kilogram') THEN 'KILOGRAM'
    ELSE 'UNIT'
END
WHERE unit NOT IN ('UNIT', 'KILOGRAM');
GO

IF OBJECT_ID('ck_items_unit', 'C') IS NULL
    ALTER TABLE items ADD CONSTRAINT ck_items_unit
        CHECK (unit IN ('UNIT', 'KILOGRAM'));
GO
