-- v25: save the charge frequency of each reservation extra or paid service (H4Y-200).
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

COMMIT TRANSACTION;
