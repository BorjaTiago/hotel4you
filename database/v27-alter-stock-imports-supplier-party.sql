-- v27: add the supplier party to the stock_imports table (H4Y-203, RF-28).
-- The import history filters the imports by supplier. Two suppliers can have the same name,
-- so the filter uses the PartyIdentifier of the Order file (G2, H4Y-195).
-- supplier_party_id is the PartyIdentifier of the file, not a foreign key: there is no
-- supplier table. NULL = an import saved before v27. The filter then uses supplier_name.
-- Run after v22 (stock_imports). Do not change v22.
-- You can run it again: it skips what already exists.
-- Each GO starts a new batch, so the next batch sees the new column.

USE hotel4you;

IF OBJECT_ID('stock_imports', 'U') IS NULL
    THROW 50270, 'v27: the stock_imports table does not exist. Run v22 first.', 1;
GO

IF COL_LENGTH('stock_imports', 'supplier_party_id') IS NULL
    ALTER TABLE stock_imports ADD supplier_party_id VARCHAR(50) NULL;
GO

IF OBJECT_ID('ck_stock_imports_supplier_party', 'C') IS NULL
    ALTER TABLE stock_imports ADD CONSTRAINT ck_stock_imports_supplier_party
        CHECK (supplier_party_id IS NULL OR LEN(LTRIM(RTRIM(supplier_party_id))) > 0);
GO
