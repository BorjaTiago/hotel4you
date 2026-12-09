-- v23: link a complaint to a reservation of the client (H4Y-192, RF-27).
-- reservation_id NULL = no reservation. Only a complaint with a client can have one.
-- The FK is NO ACTION like all FKs. To delete a reservation, the backend first clears the link,
-- so the complaint stays (Q-36 rule: the backend handles the children in one transaction).
-- Run after v9 (reservations) and v19 (feedback). Do not change v19.
-- You can run it again: it skips what already exists.
-- Each GO starts a new batch, so the next batch sees the new column.

USE hotel4you;

IF OBJECT_ID('dbo.feedback', 'U') IS NULL
    THROW 50005, N'Execute primeiro o script v19 (sugestões e reclamações).', 1;
IF OBJECT_ID('dbo.reservations', 'U') IS NULL
    THROW 50005, N'Execute primeiro o script v9 (reservas).', 1;
GO

IF COL_LENGTH('dbo.feedback', 'reservation_id') IS NULL
    ALTER TABLE dbo.feedback ADD reservation_id INT NULL;
GO

IF OBJECT_ID('dbo.fk_feedback_reservation', 'F') IS NULL
    ALTER TABLE dbo.feedback ADD CONSTRAINT fk_feedback_reservation
        FOREIGN KEY (reservation_id) REFERENCES dbo.reservations (id);
GO

IF OBJECT_ID('dbo.ck_feedback_reservation', 'C') IS NULL
    ALTER TABLE dbo.feedback ADD CONSTRAINT ck_feedback_reservation
        CHECK (reservation_id IS NULL OR (type = 'complaint' AND customer_id IS NOT NULL));
GO
