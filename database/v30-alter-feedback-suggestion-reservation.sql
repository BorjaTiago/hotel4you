-- v30: a suggestion can also link to a reservation of the client (H4Y-216, RF-27, Q-65).
-- v23 let only a complaint name a reservation. A reservation still needs a client.
-- Run after v23. Do not change v23.
-- You can run it again: it makes the same rule again. Existing rows stay valid, because the new
-- rule accepts more than the old one.

USE hotel4you;

IF COL_LENGTH('dbo.feedback', 'reservation_id') IS NULL
    THROW 50300, N'Execute primeiro o script v23 (reserva da reclamação).', 1;

SET XACT_ABORT ON;
BEGIN TRANSACTION;

ALTER TABLE dbo.feedback DROP CONSTRAINT IF EXISTS ck_feedback_reservation;
ALTER TABLE dbo.feedback ADD CONSTRAINT ck_feedback_reservation
    CHECK (reservation_id IS NULL OR customer_id IS NOT NULL);

COMMIT TRANSACTION;
