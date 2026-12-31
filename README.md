# hotel4you

Hotel4You is a desktop application to manage a hotel. ISEP course project.

## How to start the project

### 1. Install

- JDK 21.
- Git.
- You do not need to install Maven. Use the Maven Wrapper: `./mvnw` (on Windows: `mvnw.cmd`).
- Docker (optional, see step 3).

### 2. Create your settings file

```bash
cp application.properties.example application.properties
```

Open `application.properties` and write your own values. The file has one `key=value` line for each setting.
Git ignores this file, so your passwords stay on your PC. Never commit it.
Do not use the `$` character in any password. Docker Compose reads `$` as a variable, so the password changes and the database login fails.

| Key | What it is | Can I change it? |
|-----|------------|------------------|
| `MSSQL_SA_PASSWORD` | The SQL Server password. Docker uses it to create the server. | **Yes, write your own.** 8 or more characters, with upper case, lower case, a digit and a symbol. Set it **before** the first `docker compose up`. To change it later, run `docker compose down -v` first (this deletes the data). |
| `db.url` | The address of the database. | Only if SQL Server uses another port or host. The default works for Docker and for Express on port 1433. |
| `db.user` | The database user. | Keep `sa`. |
| `db.password` | The password the app uses to enter the database. | **Yes. It must have the same value as `MSSQL_SA_PASSWORD`.** |

Rules for this file:

- Write comments on their own line, starting with `#`. A comment at the end of a value becomes part of the value.
- Do not put spaces around `=` and do not use quotes.

Example:

```properties
# Used by Docker
MSSQL_SA_PASSWORD=MyStrong-Password1!

# Used by the app
db.url=jdbc:sqlserver://localhost:1433;databaseName=hotel4you;encrypt=true;trustServerCertificate=true;loginTimeout=5
db.user=sa
db.password=MyStrong-Password1!
```

### 3. Start SQL Server (choose A or B)

**A. With Docker** (Linux, Mac, Windows):

```bash
docker compose up -d
```

Wait about 20 seconds, until `docker compose ps` shows `healthy`.

**B. Without Docker** (Windows):

1. Install SQL Server 2022 Express.
2. Open SQL Server Configuration Manager. Enable **TCP/IP** on port **1433**.
3. Enable **SQL Server and Windows Authentication** (mixed mode) and set the `sa` password.
4. Restart the SQL Server service.
5. In `application.properties`, set `db.password` to your `sa` password.

### 4. Create the database

Run the scripts in `database/`, in number order. Run each one by hand. You can run them again without error.

In the commands below, replace `MyStrong-Password1!` with your own `MSSQL_SA_PASSWORD`.

With Docker:

```bash
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v1-create-database.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v2-create-roles-users.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v3-insert-test-users.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v4-create-floors-locations.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v5-create-room-types.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v6-create-rooms.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v7-create-stock.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v8-create-customers.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v9-create-reservations.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v10-alter-customers.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v11-create-room-items.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v12-create-stock-movements.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v13-create-reservation-locations.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v14-create-extra-prices.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v15-alter-stock-movements-exit-reason.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v16-create-access-cards.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v17-alter-access-cards-access-code.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v18-create-reservation-services.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v19-create-feedback.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v20-create-reservation-extras.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v21-alter-reservation-services-included.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v22-create-stock-imports.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v24-alter-extra-prices-room-service.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v25-create-supplier-item-links.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v26-alter-reservation-extra-charges.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v27-alter-stock-imports-supplier-party.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v28-alter-access-cards-readable-code.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v31-alter-items-stock-unit.sql
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i /database/v32-alter-stock-price-vat-order.sql
```

Without Docker (`sqlcmd` comes with SQL Server, or open the files in SQL Server Management Studio and run them):

```bash
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v1-create-database.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v2-create-roles-users.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v3-insert-test-users.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v4-create-floors-locations.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v5-create-room-types.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v6-create-rooms.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v7-create-stock.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v8-create-customers.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v9-create-reservations.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v10-alter-customers.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v11-create-room-items.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v12-create-stock-movements.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v13-create-reservation-locations.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v14-create-extra-prices.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v15-alter-stock-movements-exit-reason.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v16-create-access-cards.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v17-alter-access-cards-access-code.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v18-create-reservation-services.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v19-create-feedback.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v20-create-reservation-extras.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v21-alter-reservation-services-included.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v22-create-stock-imports.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v24-alter-extra-prices-room-service.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v25-create-supplier-item-links.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v26-alter-reservation-extra-charges.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v27-alter-stock-imports-supplier-party.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v28-alter-access-cards-readable-code.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v31-alter-items-stock-unit.sql
sqlcmd -S localhost -U sa -P "MyStrong-Password1!" -C -b -I -i database/v32-alter-stock-price-vat-order.sql
```

`v10-alter-customers.sql` from H4Y-52 adds the full client data (document type, birth date, phone, nationality, email, NIF; Q-54). Run it once, after v8. It stops with an error if the `customers` table has rows or if it already ran.

`v12-create-stock-movements.sql` from H4Y-90 creates the `stock_movements` table for the stock entries (RF-29). The number v11 is kept for `room_items`. You can run v12 again: it skips what already exists.

`v13-create-reservation-locations.sql` from H4Y-92 creates the `reservation_locations` table: the restaurant and the pool of a reservation (RF-18). Without it, the reservation save fails. You can run it again: it skips what already exists.

`v15-alter-stock-movements-exit-reason.sql` from H4Y-106 adds the `exit_reason` column to `stock_movements`, for the stock use and exit (RF-29, Q-34). Run it after v12. You can run it again: it skips what already exists, also on an old database that already has the column. Without it, every stock movement save fails.

`v16-create-access-cards.sql` from H4Y-121 creates the `access_cards` and `access_logs` tables and adds the first master card for the first manager (RF-16, RF-23). Run it after v13, and after v3 so that a manager exists. You can run it again: it skips what already exists. The script has no login data.

`v18-create-reservation-services.sql` from H4Y-110 creates the `reservation_services` table. A room service request is one row, with the request time in `used_at` (RF-15, Q-33). It needs v9 and v14 (`extra_prices`). Without it, the room service save fails. You can run it again: it skips what already exists.
`v19-create-feedback.sql` from H4Y-111 creates the `feedback` table for the client suggestions and complaints (RF-27, Q-18). Run it after v8. You can run it again: it skips what already exists. Without it, the save on the screen "Sugestões e reclamações" fails.

Run `v20-create-reservation-extras.sql` to save room extras with their agreed price (H4Y-107). In **Reservas**, select a reservation and open **Extras da reserva**. Run `v21-alter-reservation-services-included.sql` after v18 to include paid services in the reservation (H4Y-108). Open **Preço da reserva** from the main menu to see the breakdown and total (H4Y-130).

H4Y-191 lets the manager create a service in **Preços extra**, with a price per request. Staff can then select it in **Serviço de quarto** for a room with check-in. Apply [v24](database/v24-alter-extra-prices-room-service.sql) after v14. You can run it again. It keeps existing prices and requests.

`v22-create-stock-imports.sql` from H4Y-125 creates the `stock_imports` table and adds `import_id` to `stock_movements`, for the supplier file import (RF-28). Run it after v2 and v12. You can run it again: it skips what already exists. Without it, the supplier file import fails. The XML and JSON Order formats are in `docs/stock-file-format.md`.

`v25-create-supplier-item-links.sql` from H4Y-195 creates the `supplier_item_links` table to link supplier item codes to stock catalogue items (RF-28). Run it after v7. You can run it again: it skips what already exists. Without it, the supplier file import fails.

Apply [v26](database/v26-alter-reservation-extra-charges.sql) after v20 and v21 to use the reservations list and edit extras during the stay (H4Y-200). Existing charges keep their nightly rate. An extra can have a nightly charge and a separate one-time charge added after check-in. The receptionist can remove either charge on its own.

`v27-alter-stock-imports-supplier-party.sql` from H4Y-203 adds `supplier_party_id` to `stock_imports`, so the import history can filter by supplier (RF-28). Run it after v22. You can run it again: it skips what already exists. Without it, the supplier file import and the import history fail.

`v28-alter-access-cards-readable-code.sql` from H4Y-218 adds `access_code` to `access_cards`, so the manager sees the number and the access code of each card in **Cartões** (team decision Q-67). Run it after v17. You can run it again: it skips what already exists. Old cards keep only the hash: the list shows "—" and their login still works. Without it, the card issue, the card login and the list of cards fail.

`v31-alter-items-stock-unit.sql` from H4Y-196 converts `items.unit` to `UNIT` or `KILOGRAM` and adds `ck_items_unit` (RF-28, RF-29). Run it after v7. You can run it again: it skips what already exists.

`v32-alter-stock-price-vat-order.sql` from H4Y-197 adds `unit_price`, `tax_percent` and `tax_location` to `items` and `stock_movements`, and `order_number` and `order_date` to `stock_imports` (RF-28). Run it after v7, v12 and v22. You can run it again: it skips what already exists. Without it, stock screens and supplier file imports fail.

`v5-create-room-types.sql` from H4Y-26 creates `individual`, `duplo` and `familiar`. Run it before `v6-create-rooms.sql`. The manager then uses "Quartos" to register rooms. The separate "Preços" screen sets base prices. No room registration requires a base price to be set.

`v3-insert-test-users.sql` adds one test user for each staff role. Use it only on a local test database. The usernames and passwords are in the script header.

### 5. Run the application

```bash
./mvnw compile javafx:run
```

Log in with `gestor` / `1234` (created by `v3-insert-test-users.sql`, local tests only).

If SQL Server is not running, the app shows the message
`Base de dados indisponível. Verifique se o SQL Server está a funcionar.` (database not available).

### Stop Docker

```bash
docker compose down        # stop, keep the data
docker compose down -v     # stop and delete the data
```

## Prod database (ISEP server)

The team database for the delivery runs on the ISEP SQL Server (H4Y-179). Ask the Team Leader for the server name, the database name, the login and the password. Never commit them: this repository is public.

### Connect the app to prod

Keep your local settings and put the prod settings in a second file, for example `application.prod.properties`. Git ignores every `application*.properties` file. To use prod, copy it over `application.properties`:

```properties
db.url=jdbc:sqlserver://<server>:1433;databaseName=<database>;encrypt=false;loginTimeout=30
db.user=<login>
db.password=<password>
```

- `databaseName` is necessary. The default database of the login is `master`.
- `encrypt=false` is necessary. The TLS handshake of the server fails with the current JDBC driver and `sqlcmd`.
- Use `loginTimeout=30`. The app opens a new connection for each action, and a login on this server can take more than 7 seconds. With 10 seconds, some actions failed with "Base de dados indisponível".
- Do not put `application.properties` or `application.prod.properties` in the delivery zip.

### What is on prod

- Scripts v2 and v4 to v20 ran on 2026-11-29. The schema is the same as a local database with all scripts.
- v1 did not run: the database exists, and the login cannot create databases.
- v3 did not run: its passwords are public in this repository. Prod has one manager, `gestor`, with a strong password. The Team Leader has the password. Create the other staff accounts in the screen "Funcionários".
- v16 gave the first master card, `90001`, to `gestor`.

### Rules for prod

- The server is **SQL Server 2016** (compatibility level 130). Do not use functions from SQL Server 2017 or later in the Java SQL or in the scripts, for example `STRING_AGG`, `TRIM`, `CONCAT_WS` and `TRANSLATE`. Use `FOR XML PATH` to join text, as `JdbcReservationRepository.findActive` does. A local Docker database accepts these functions, so local tests do not find the error.
- Each script starts with `USE hotel4you;`. On prod, the database has another name. Run a new script on prod only after its PR is in `main`, and change the `USE` line first:

```bash
sed 's/^USE hotel4you;/USE [<database>];/' database/vNN-name.sql > /tmp/prod.sql
sqlcmd -S <server> -U <login> -P "<password>" -N disable -d <database> -b -i /tmp/prod.sql
```

  `-N disable` is for the `sqlcmd` of Homebrew (go-sqlcmd). In SQL Server Management Studio, open the script, change the `USE` line, and connect with the encryption set to **Optional**.
- Do not run test scripts or test data on prod.

## Room availability service (H4Y-72)

The service searches a room type and a date period. The free-room search is tab "2. Quarto" of the "Reservar quarto" screen (H4Y-73). It lists the free rooms. The search does not hold a room.

Run the scripts in order, v1 to v11. v11 (room_items, H4Y-91) needs v6 and v7. A room or an item that has `room_items` rows cannot be deleted. v8 (customers) comes from H4Y-69. v9 (reservations, H4Y-72) needs v8, because reservations has a foreign key to customers. No customer table or client service is implemented by H4Y-72. Do not skip the customer foreign key or create a replacement customer table.

Availability tests use their own in-memory reservations and JDBC doubles. SQL Server integration is not verified.

The overlap rule excludes the departure date and ignores cancelled reservations. Future booking creation must reuse it and recheck availability in its own transaction. The search does not hold a room.

## Build and test

```bash
./mvnw verify            # build and run the unit tests
./mvnw javadoc:javadoc   # build the Javadoc
```

More details and the build tool versions: [docs/setup.md](docs/setup.md).

To run `JdbcReservationPaidServicesIntegrationTest`, use a disposable SQL Server database whose name starts with `hotel4you_test_`. Apply the database scripts through v21 and include the local test users from v3. Set `H4Y_TEST_SQL_URL`, `H4Y_TEST_SQL_USER` and `H4Y_TEST_SQL_PASSWORD`, then run `./mvnw -Dtest=JdbcReservationPaidServicesIntegrationTest test`. The regular test run skips this test when the connection URL is absent.

## Documentation

### Requirements

- [actors.md](docs/requirements/actors.md): project actors
- [glossary.md](docs/requirements/glossary.md): project terms
- [questions.md](docs/requirements/questions.md): open questions for the teacher
- [requirements.md](docs/requirements/requirements.md): functional and non-functional requirements
- [use-cases.md](docs/requirements/use-cases.md): use cases

### UML

- [README.md](docs/uml/README.md): UML folder guide
- [class-diagram.md](docs/uml/class-diagram.md): class diagram
- [classes.md](docs/uml/classes.md): classes per layer
- [component-diagram.md](docs/uml/component-diagram.md): component diagram
- [component-guide.md](docs/uml/component-guide.md): notes on the component diagram
- [domain-model.md](docs/uml/domain-model.md): domain model (business concepts)
- [guide.md](docs/uml/guide.md): class design guide
- [sequence-diagrams.md](docs/uml/sequence-diagrams.md): sequence diagrams
- [sequence-guide.md](docs/uml/sequence-guide.md): notes on the sequence diagrams
- [traceability.md](docs/uml/traceability.md): requirements to classes and methods
- [use-case-catalog.md](docs/uml/use-case-catalog.md): use-case catalogue
- [use-cases.md](docs/uml/use-cases.md): use-case diagrams

### Database

- [erd.md](docs/database/erd.md): ER diagram
- [schema.md](docs/database/schema.md): database schema (SQL Server)
- [tables.md](docs/database/tables.md): table guide

### Other

- [setup.md](docs/setup.md): setup and build
- [libraries.md](docs/libraries.md): external libraries

Created by: BorjaTiago. Updated by: BorjaTiago. AI use: Claude Code (claude-opus-5-5), 2026-10-23; H4Y-25 review corrections, OpenAI Codex (gpt-6.1-sol), 2026-10-29; statement room constants review, OpenAI Codex (gpt-6.1-sol), 2026-10-29; H4Y-25 entity and room type integration review, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-52 client registration by main session, Claude Code (claude-opus-5-5), 2026-11-01; room-availability-implementation, OpenAI Codex (gpt-6.1-sol), 2026-11-03; H4Y-72 Sprint 04 scope alignment, OpenAI Codex (gpt-6.1-sol), 2026-11-03; merge with main after H4Y-72 by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-52 client CRUD (Q-54) by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-73 merge with main after H4Y-52 by Claude Code (claude-opus-5-5), 2026-11-06. H4Y-90 stock entry by Claude Code (claude-opus-5-5), 2026-11-16; H4Y-91 room items database, Claude Code (claude-sonnet-5-5), 2026-11-17; H4Y-91 merge of main by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-92 restaurant and pool in a reservation, Claude Code (claude-opus-5-5), 2026-11-18; merge with main for H4Y-92 by Claude Code (claude-opus-5-5), 2026-11-20; merge with main after H4Y-91 by Claude Code (claude-opus-5-5), 2026-11-20; tdd-guide, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-106 stock use and exit by Claude Code (claude-opus-5-5), 2026-11-22; H4Y-110 room service request by Claude Code (claude-opus-5-5), 2026-11-24; merge with main after H4Y-106 by Claude Code (claude-opus-5-5), 2026-11-25; PR #88 merge-conflict resolution, Claude Code (claude-opus-5-5), 2026-11-27; H4Y-111 suggestion and complaint by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-111 merge of main by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-125 and H4Y-126 XML and JSON supplier import by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-179 prod database on SQL Server 2016 by Claude Code (claude-opus-5-5), 2026-11-29; PR #97 merge of main (v20 and v21 from main, stock import moved to v22), Claude Code (claude-opus-5-5), 2026-12-01; docs, Copilot (gemini-4-neon), 2026-12-14; H4Y-203 import filter by supplier, Claude Code (claude-opus-5-5), 2026-12-17; H4Y-218 readable card access code by Claude Code (claude-opus-5-5), 2026-12-20; H4Y-197 price, VAT and order header by Copilot (gemini-4-neon), 2026-12-30; H4Y-196 stock units (v31) by docs, Copilot (gemini-4-neon), 2026-12-30. Reviewed by: pending.
