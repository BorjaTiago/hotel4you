-- v28: add the readable access code to the access_cards table (H4Y-218, Q-67).
-- The manager sees the number and the access code of each card in the list of all cards.
-- Team decision (Q-67): the code is saved in clear text. This goes against the spirit of RNF-02.
-- The risk is only for the card code. The user passwords stay hashed.
-- access_code_hash stays. A card issued before v28 has access_code NULL: the list shows "—" and the
-- login still checks the hash. A new card saves the hash and the readable code.
-- Run after v17 (access_code_hash). Do not change v16 or v17.
-- You can run it again: it skips what already exists.
-- Each GO starts a new batch, so the next batch sees the new column.

USE hotel4you;

IF OBJECT_ID('dbo.access_cards', 'U') IS NULL
    THROW 50280, 'v28: the access_cards table does not exist. Run v16 and v17 first.', 1;
GO

IF COL_LENGTH('dbo.access_cards', 'access_code') IS NULL
    ALTER TABLE dbo.access_cards ADD access_code VARCHAR(6) NULL;
GO

IF OBJECT_ID('ck_access_cards_access_code', 'C') IS NULL
    ALTER TABLE dbo.access_cards ADD CONSTRAINT ck_access_cards_access_code
        CHECK (access_code IS NULL OR LEN(access_code) = 6);
GO
