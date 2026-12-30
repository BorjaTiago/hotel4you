# Hotel4You - Class Diagram (Organized)

## Reading notes

- Constructors and getters are not shown.
- `RoomTypeRepository` is in the data layer. `JdbcRoomTypeRepository` is the SQL Server version.
- H4Y-121 (H4Y-109, RF-16, RF-23) adds the card domain and data. `MagneticCard` keeps the owner as `reservationId` or `userId`, with the same rule as the table `access_cards`: exactly one is set, and a MASTER card has a `userId`. `CardAccessRecord` keeps `cardId` and exactly one of `roomId` or `locationId`. `CardRepository` and `CardAccessRecordRepository` are in the data layer. `JdbcCardRepository` and `JdbcCardAccessRecordRepository` are the SQL Server versions. `CardNumberGenerator` (service layer) makes card numbers that never repeat. `InMemoryCardRepository` (in `src/test`) is a test helper, so it is not in this diagram.  No new table lists the places a client card may open: `reservation_locations` already does it.
- H4Y-132 (H4Y-109 AC-2, AC-3, RF-16 to RF-21, RF-23, RF-30) adds `CardAccessService`. Each issue returns an `IssuedCard`: the saved card and its access code in clear text. The code has 6 characters from `AccessCodeGenerator.ALPHABET` (no 0, O, 1, I). Only the BCrypt hash is saved in `MagneticCard.accessCodeHash` (`AuthService.hashPassword`, SQL v17). H4Y-218 also saves the readable code (see below). `Permission.MANAGE_CARDS` (manager only) allows the master card operations and the entry queries. Issue, activate and deactivate of a client card need `MANAGE_RESERVATIONS`. `register` saves only allowed entries; a refused entry throws `AccessDeniedException("Entrada recusada.")` and saves nothing. `ReservationRepository.findById` now also loads `Reservation.locationIds`. The `HotelFacade` card methods are wired in H4Y-122.
- H4Y-155 (RF-20) adds `CardQueryService`, `CardEntry` and `CardPlacesController` (`card-places.fxml`). `CardQueryService.getPlacesByCard(number, actor)` calls `CardAccessService.getPlacesByCard`, so the manager check and `CardNotFoundException` come first. It then gives each entry a place name: "Quarto N" for a room, or the zone name. A blocked card is still listed. `HotelFacade` gets `cardQueryService` as the ninth constructor argument. The manager opens the screen from the menu button "Locais de um cartão" (`Permission.MANAGE_CARDS`). The query screens use their own controllers, so `onShowPlacesByCardClicked` moves from `CardController` to `CardPlacesController.onSearchClicked`.
- H4Y-156 (RF-21) adds `CardQueryService.getPassesByRoom(roomNumber, actor)`, `RoomPassesController` (`room-passes.fxml`), `RoomNotFoundException` ("O quarto não existe.") and `CardRepository.findById`. The manager check comes first, so a receptionist is refused even for an unknown room. A number that is not a room gives `RoomNotFoundException`. The service then calls `CardAccessService.getPassesByRoom` and reads each card by its id, so client and master card entries both show with the card number and type. The manager picks the room from the list of rooms or types the number. The menu button is "Passagens de um quarto" (`Permission.MANAGE_CARDS`). `onShowPassesByRoomClicked` moves from `CardController` to `RoomPassesController.onSearchClicked`.
- H4Y-202 (feedback F3, RF-20, G17) adds the screen "Cartões" (`CardListController`, `cards.fxml`) with all cards, client and master. The menu button shows only with `MANAGE_CARDS`. `CardRepository.findSummaries()` reads all cards by id, with the owner and the room, in one query with joins, so the screen opens one connection. `CardQueryService.listAllCards(actor)` checks `MANAGE_CARDS` first ("Só o gestor pode consultar os cartões."), then returns one `CardSummary` per card: number, type, reservation, owner (the client of the reservation, or the staff user or manager), room number and `CardState`. A master card has no reservation and no room. `MagneticCard.getState()` gives `BLOCKED` when `blockedAt` is set, else `ACTIVE` or `DISABLED` (a client card after the check-out); no new column. The screen filters by type (Todos, Cliente, Mestre). An empty table names the chosen type ("Não existem cartões.", "Não existem cartões de cliente.", "Não existem cartões mestre."). If the cards cannot be read, the error message stays when the manager changes the type. A double click on a card opens `card-places.fxml` with `ScreenLoader.load(fxmlName, controllerType, setup)`, which calls `CardPlacesController.showCard(number)`.
- H4Y-218 (RF-16, RF-01, RNF-02, Q-67) adds the readable access code. `MagneticCard.accessCode` keeps it (SQL v28, column `access_code`), next to `accessCodeHash`. A new constructor takes both; the old constructors give `accessCode = null`. `CardAccessService.issue` saves the hash and the readable code; `change` keeps both. `login` checks `accessCode` when it is set (the code is not case sensitive), else the hash, so a card issued before v28 still logs in. A wrong code gives the same message ("Número do cartão ou código errado."). `CardSummary.accessCode` brings the code to the screen "Cartões": `CardListController.codeColumn` ("Código", after "Número") shows `codeText(card)`, which gives "—" for a card with only the hash. `CardQueryService.listAllCards` sets `accessCode = null` on master cards, so the list shows "—" for them (PR #113 review, AC-6): a manager cannot log in with the master card of another manager, and the access log keeps the right person. Only `MANAGE_CARDS` opens the list, as in H4Y-202. Team decision Q-67: the code is readable in the database, against the spirit of RNF-02; user passwords do not change.
- H4Y-133 (H4Y-109 AC-4, Q-13) adds `CardAccessService.login(number, code)`. It acts as the card reader: it returns the card for `canOpen`, `canOpenRoom` and `register`. The code is not case sensitive. An unknown card, a card without code and a wrong code throw the same `LoginFailedException` ("Número do cartão ou código errado."). A blocked card throws `CardBlockedException`, and an inactive card throws `CardInactiveException`. The code is checked first, so these two messages show only with the right code.
- H4Y-153 (RF-30) adds the screen "Cartões mestre" (`MasterCardController`, `master-cards.fxml`). The menu button shows only with `MANAGE_CARDS`. `CardRepository.findMasters()` gives all master cards by id. `CardAccessService.listMasterCards(actor)` and `blockMasterCard(number, actor)` need `MANAGE_CARDS`. `blockMasterCard` throws `CardNotFoundException` when no master card has the number, and `CardBlockedException("O cartão já está bloqueado.")` when it is blocked already. The block sets `active` to false and `blockedAt` to now. `HotelFacade` takes `CardAccessService` as its ninth argument. The planned `CardController.onBlockMasterCardClicked` is done by `MasterCardController.onBlockClicked`.
- H4Y-154 (RF-30) adds the button "Novo cartão mestre" to the screen "Cartões mestre" (`MasterCardController.onReplaceClicked`). It calls `HotelFacade.replaceMasterCard(oldNumber, actor)`, which calls `CardAccessService.replaceMasterCard`. The screen shows the new number and the 6-character code once, in a dialog (`issuedText`). The code is not saved in clear text. This is how the manager gets a master card code: the first master card (90001) has no code. When the old master card is still active, the screen shows "Bloqueie primeiro o cartão mestre atual." and no card is created.
- H4Y-122 (H4Y-109 AC-6, AC-7, RF-17, RF-19, RF-23) adds the screens "Entrar com cartão" (`CardLoginController`) and "O meu cartão" (`MyCardController`). `CardAccessService.listPlaces(card)` returns one `CardPlace` per place: first the rooms (the reservation room for a client card, every room for the master card, no room for a staff card), then every zone in floor order. `allowed` comes from `canOpenRoom` and `canOpen`. `enter(card, place)` calls `register`, so an allowed place saves one entry (place and time) and a locked place throws `AccessDeniedException("Entrada recusada.")` and saves nothing. Only entries are saved. `HotelApp.currentCard` keeps the card after the card login.
- H4Y-135 (RF-17) adds `EntryRefusedException`, a subclass of `AccessDeniedException`. Its message stays "Entrada recusada." and `getReason()` tells why. `register` reads the card again by its number: an unknown card is refused ("Cartão desconhecido."), and a card that was blocked or deactivated after the login is refused with "O cartão está bloqueado." or "O cartão não está ativo.". A client card opens only the room of its reservation after the check-in ("A reserva do cartão não tem check-in.", "Este quarto não é o da sua reserva."). A staff card opens no room ("Este cartão não abre quartos."). `canOpen` and `canOpenRoom` use the same private rules, so the screen and the entry always agree. "O meu cartão" shows "Entrada recusada: <place>. <reason>".
- H4Y-136 (RF-18) keeps the zone rule: a client card opens a zone marked "requires reservation" (restaurant, pool) only when the reservation includes it. The refusal reason is now "A sua reserva não inclui este local.".
- H4Y-137 (RF-18, RF-03) keeps the rule for the places that are not for clients (`guestCardAccess` false: bar, conference rooms, garage, storage, private pools, spa). A client card is refused there with "Este local não é para clientes." and nothing is saved. The room of the reservation still opens.
- H4Y-152 (RF-23) keeps the master card rule: an active master card opens every room and every zone of a floor, and each entry is saved with the place and the time. A blocked master card is refused ("O cartão está bloqueado.") and its login is refused. A zone that is no longer on a floor stays closed for the master card ("Este local já não existe.").
- H4Y-150 (RF-19) keeps the passage log: `register` saves one `CardAccessRecord` per allowed entry, with the room or the zone and the time. A refused entry saves nothing. Refused attempts are not logged (RF-19 talks only about entries). No new table.
- H4Y-134 (RF-13, RF-16, RF-17) issues the card at the check-in. `HotelFacade.checkIn` refuses a reservation that already has a card (`CardAccessService.findCardByReservation`), calls `ReservationService.checkIn` (it returns the checked-in reservation) and then `CardAccessService.issueCard`. It returns the `IssuedCard`. `ReservationsController.issuedCardText` shows the card number and the code one time.
- H4Y-151 (RF-14, RF-17, Q-30) deactivates the card at the check-out. `HotelFacade.checkOut` calls `ReservationService.checkOut` first, so a refused check-out does not change the card. Then it calls `CardAccessService.deactivateCard` for the card of the reservation, if there is one. The entries stay saved. The doors and the card login refuse the inactive card.
- `MANAGE_PRICES` is allowed for a manager only (H4Y-26).
- `setBasePrice` and `listBasePrices` throw `AccessDeniedException` for other users (H4Y-26).
- `parsePrice` turns the screen text into a price. The invalid price error comes from the service, so the screen has no price rule (RNF-07).
- `PriceController` is a separate screen from `RoomController`. One controller class cannot serve two FXML files with different fields.
- Unit tests use `InMemoryUserRepository` (in `src/test`). It is a test helper, so it is not in this diagram.
- `InMemoryFloorRepository` (in `src/test`) is a test helper, so it is not in this diagram.
- `UserRepository` is in the data layer. `JdbcUserRepository` is the SQL Server version.
- `RoomRepository` stores rooms and reads the floor and room type catalogues. `JdbcRoomRepository` uses SQL Server. Tests use an in-memory implementation.
- `InMemoryLocationRepository` (in `src/test`) is a test helper, so it is not in this diagram. Its `delete` returns false when other rows use the zone.
- The stock catalogue (H4Y-51) uses `Permission.MANAGE_STOCK`, for a manager only. `StockService.createItem`, `editItem` and `listItems` throw `AccessDeniedException` for other users. A new item starts with `stockQuantity` 0. `editItem` changes only the name and the unit, so the stock stays. Two items cannot have the same name: `createItem` and `editItem` throw `StockItemNameTakenException`. `editItem` throws `StockItemNotFoundException` for an unknown item. No item is removed (Q-38).
- `StockController` is one screen for the stock catalogue (H4Y-51). The manager selects a row, and the form fills. `onClearClicked` clears the item form, the stock movement form (H4Y-90, H4Y-106), the table selection and the message. It sets the type back to entry. The supplier file import has its own screens (H4Y-127 to H4Y-129), because the receptionist cannot open this screen.
- H4Y-90 (RF-29) adds the stock entry on the same screen. The manager chooses the item, writes the quantity and clicks "Registar entrada" (`onRegisterMovementClicked`). The date is today and the field is read-only. `HotelFacade.parseQuantity` turns the text into a whole number, so the screen has no number rule (RNF-07). `StockService.registerMovement(item, type, quantity, user)` checks `Permission.MANAGE_STOCK` (manager only, user decision 2026-11-13). It refuses no item ("Escolha um item."), no type ("Escolha o tipo de movimento."), a quantity of 0 or less ("A quantidade tem de ser maior que zero.") and a quantity above 32767 ("A quantidade máxima é 32767."; 32767 is the SMALLINT column). It also refuses an entry that makes the stock larger than the INT column ("O stock do item ficaria acima do máximo."). `ItemRepository.addMovement` adds the quantity to `items.stock_quantity` and inserts the `stock_movements` row in one transaction (`database/v12-create-stock-movements.sql`). It returns false when the item does not exist, and the service throws `StockItemNotFoundException`. Only types that raise the stock are allowed in `addMovement` now. The service reads the item once after the save, so the returned `StockMovement` has the real new stock. The screen shows it and the saved date. `applyMovement` (no permission check, for the import) is still future.
- H4Y-106 (RF-29, Q-34) adds the stock use and exit on the same form. The section is now "Movimento de stock". The manager chooses the item, the type (`Entrada`, `Uso` or `Saída`), the exit reason (`Descarte`, `Devolução` or `Perda`; the field shows only for `Saída`) and the quantity, and clicks "Registar movimento". `MovementType` has `ENTRY`, `USE` and `EXIT`. `ExitReason` has `DISCARD`, `RETURN` and `LOSS`. `StockService.registerMovement(item, type, quantity, exitReason, user)` and `HotelFacade.registerMovement` get the `exitReason`. An exit without a reason gives "Escolha o motivo da saída." (AC-3). An entry or a use with a reason gives "Só a saída tem motivo.". The service reads the saved item first, so an unknown item gives `StockItemNotFoundException` (AC-7) and the stock checks use the stock of the database. A use or an exit larger than the stock gives "A quantidade é maior que o stock do item." (AC-2, AC-5). A use or an exit equal to the stock is allowed, so the stock can be 0. `ItemRepository.addMovement` adds the quantity for an entry and subtracts it for a use or an exit. `JdbcItemRepository` writes the codes `in`, `use`, `out` and `discard`, `return`, `loss` (`database/v15-alter-stock-movements-exit-reason.sql`). When another user lowers the stock at the same time, the CHECK `stock_quantity >= 0` fails with SQL error 547. The repository does a rollback and throws `NotEnoughStockException`, and the service shows the same message. `StockMovement.exitReason` is null for an entry and a use.
- `ItemRepository` is in the data layer. `JdbcItemRepository` is the SQL Server version. `InMemoryItemRepository` (in `src/test`) is a test helper, so it is not in this diagram.
- `$` marks a static member.
- `ClientService` checks `Permission.MANAGE_CLIENTS` first in every method (receptionist and manager; clients do not log in, Q-13, Q-54). `register` and `editClient` trim the texts and check each field: a missing or wrong field throws `IllegalArgumentException` and the message names the field. Required: name (at most 100), `documentType`, document (at most 20), `birthDate` (not in the future), phone (digits, spaces and one leading '+', at most 20) and nationality (ISO code from `Locale.getISOCountries()`). Optional: email (at most 100) and tax number (9 digits). A client with the same document type and number (not case sensitive) throws `ClientExistsException`. `JdbcClientRepository.save` and `update` also throw it when the database finds the same document (error 2601 or 2627). `editClient` and `removeClient` throw `ClientNotFoundException` for an unknown client. `JdbcClientRepository.delete` throws `ClientInUseException` on SQL error 547, so a client with reservations is not removed (Q-36). `searchClients` takes a `ClientSearchField` (`DOCUMENT`, `NAME` or `PHONE`) and the text. A null field throws `IllegalArgumentException` ("Escolha o campo de pesquisa."). A blank text lists all clients (H4Y-52).
- `ClientController` is one screen like the rooms screen: a search box and the client table, and the form beside it. A click on a row fills the form. "Remover" asks for a confirmation. The field that the message names turns red (`field-error`). The search has a `ComboBox<ClientSearchField>` ("Documento", "Nome", "Telefone"; "Documento" by default). "Continuar com este cliente" gives the selected client to `ReservationController` (`setOnClientChosen`). The screen is tab "1. Cliente" of "Reservar quarto", not a menu item.
- `InMemoryClientRepository` (in `src/test`) is a test helper, so it is not in this diagram.
- `actor` is the logged-in user that `login()` returned. `Permission` holds the roles that may use each function. `Permission.allows(actor)` is false when `actor` is null. `createStaff` throws `AccessDeniedException` when `MANAGE_STAFF` does not allow the actor (H4Y-27, H4Y-60).
- `MANAGE_FLOORS` is allowed for a manager only. `listFloors` and `findFloor` throw `AccessDeniedException` for other users, and `findFloor` throws `FloorNotFoundException` for an unknown floor (H4Y-28). `LocationService` checks `MANAGE_FLOORS` and throws `AccessDeniedException` when it does not allow the actor (H4Y-28).
- `MainController` shows a menu button only when `canUse(actor, permission)` allows it. Staff uses `MANAGE_STAFF`, floors and zones use `MANAGE_FLOORS`, prices use `MANAGE_PRICES`, and the "Quartos" button uses `LIST_ROOMS`. The screen has no role check of its own (H4Y-24, H4Y-60). The top shows "Olá, <name> (<role>)" with `Role.displayName()`. Without a logged-in user, no button shows and `openLogin()` opens the login screen (H4Y-61).
- `RoomService.saveRoom` checks `Permission.MANAGE_ROOMS`. Only a manager may register a room. The service checks the floor catalogue, room floor, room type and duplicate number. The repository checks the floor limit inside its save transaction (H4Y-25).
- `RoomService.removeRoom` checks `Permission.MANAGE_ROOMS`. It throws `RoomInUseException` when `RoomRepository.delete` returns false (Q-36). `RoomRepository.delete` throws `IllegalArgumentException` for an unknown room. The manager removes a room on the "Quartos" screen ("Remover quarto", then a confirmation). "Limpar" clears the form, the table selection and the message (user decision, 2026-10-30).
- `RoomController` is one screen ("Quartos") for the room table, the type filter, the registration form, the edit form and the room summary (H4Y-50). The table and filter are for every user with `LIST_ROOMS`. The form and the summary show only when `canUse(actor, Permission.MANAGE_ROOMS)` is true, so a receptionist sees the table and the filter only. The manager selects a row. The form fills. The manager changes the number, floor or type and clicks "Guardar alterações" (`onSaveRoomChangesClicked`). The screen asks for a confirmation, then calls `HotelFacade.editRoom`. The floor box is a `ComboBox<Floor>`. For the manager it calls `listFloors(actor)` and keeps only the floors in `roomFloorLimits()`. Layout, top to bottom: title, type filter, summary, table, form with the "Registar quarto" and "Guardar alterações" buttons, message.
- `RoomController` calls `listRoomSummaries` for the table. For the manager only, it calls `listRooms` for the summary, which always counts all rooms. `listRooms(actor)` and `listRoomTypes(actor)` require `MANAGE_ROOMS`. The controller passes the logged-in user through the facade.
- `RoomService.listRoomSummaries` checks `Permission.LIST_ROOMS`. A receptionist or a manager sees each room with type, floor and base price. A blank type shows all rooms. `basePrice` is null until the manager sets the price of the type (H4Y-26). The table shows "—" (H4Y-50). The floor shows as number and description, for example "3 - Quartos". Floors 2 and 3 have the same description, so the number tells them apart.
- `RoomService` holds the statement rules as constants: floors 2 and 3 allow 10 rooms each. `roomFloorLimits()` returns the immutable map used by validation, floor choices and the summary. These rules are not application settings.
- Q-01 is a team decision, not confirmed by the teacher. The 7/10/3 split is a provisional summary target and test scenario. `RoomService` does not enforce room type totals.
- `Floor` is a record: the floors are fixed (RF-03). `Location` is a class: the manager creates, edits and removes zones (Q-32). `FloorController` is the one screen for floors and zones (H4Y-28): it has the zone form, so there is no `LocationController` for zone CRUD. `createLocation`, `editLocation` and `removeLocation` need a manager. `removeLocation` throws `LocationInUseException` when `LocationRepository.delete` returns false (Q-36). `HotelFacade.removeLocation(reservation, location)` is the reservation method and stays.
- `LocationService.canAccess(location, actor)` is the one access rule by zone (H4Y-87). A receptionist may enter only the zones of floors 0 and 1 (RF-24). A restaurant employee may enter only the zones named "Cozinha" and "Restaurante", case is not important (RF-25). A manager may enter every zone. Other roles and a null actor or zone are refused. `Location` has no floor number, so the rule reads `FloorRepository.findAll()` and finds the floor that holds a zone with the same id. A receptionist zone on no floor is refused. The rule returns `false` and does not throw `AccessDeniedException`: the card stories (`CardAccessService.canOpen`) call it as a yes or no check. It uses `Role` and adds no value to `Permission`. No screen calls it in sprint 6.

H4Y-72 (RF-05) adds read-only reservation periods and one half-open overlap rule. `searchRooms` and the search type catalogue require `SEARCH_ROOMS` (receptionist or manager). The actor parameter protects the public entry point. `isAvailable` is an internal business query. `Reservation` implements only the listed read getters, period validation and `overlaps` in this task; its write/lifecycle methods remain planned. `checkedInAt` and `checkedOutAt` remain planned domain fields and are not read by this projection. The new `RoomSearchResult` supplies the AC-5 message without JavaFX.

H4Y-73 (RF-05, RNF-07) adds the screen "Quartos livres" with its own controller, `FreeRoomController`, and `free-rooms.fxml`. One controller class cannot serve two FXML files with different fields. The screen calls `HotelFacade.searchRoomsWithMessage` and shows the message of the service. It has no date rule (RNF-07). `RoomType.totalFor(start, end)` gives the total for the nights. It returns null when the base price is not set. Since H4Y-76 the screen is tab "2. Quarto" of "Reservar quarto" and has no menu button. The chosen room and dates go to `ReservationController` by callback, not through `HotelApp`.

H4Y-56 (RF-11, RF-05, RNF-07) adds the reservation create. `ReservationService` checks `Permission.MANAGE_RESERVATIONS` first in every method. The receptionist and the manager have it (the manager can use every function, H4Y-23 AC-1). `create` refuses missing data with one `IllegalArgumentException` that names all missing fields (client, room, check-in date, check-out date, AC-3). After the period check, it refuses an arrival date before today with "A data de entrada não pode ser antes de hoje." (Q-55, AC-5). An arrival date of today is allowed. Then it uses `Reservation.validatePeriod` and `RoomService.isAvailable`, the same overlap rule as the free-room search. A busy room throws `RoomNotAvailableException` ("O quarto já está reservado nessas datas.", AC-2). `JdbcReservationRepository.save` runs the overlap check and the insert in one SQL statement (`INSERT ... SELECT ... WHERE NOT EXISTS` with `UPDLOCK, HOLDLOCK`). The SQL repeats the rule of `Reservation.overlaps` (half-open nights, cancelled and checked-out bookings do not count, H4Y-212), because only the database can stop two saves at the same moment. When the insert adds no row, `save` throws `RoomNotAvailableException`. So two receptionists cannot reserve the same room for the same nights. `RoomNotAvailableException` is in the data package, next to `DuplicateRoomException`. The new reservation has the state `RESERVED` and keeps the client and the user who created it (`created_by_user_id`, AC-1). `quote` returns a `ReservationQuote` with the base price per night of the room type (null if not set) and the number of nights (AC-4). `listClientReservations` returns the `ClientReservation` rows of one client, with the cancelled ones (history). The actor is a parameter of `create`, `quote` and `listClientReservations`, as in the other services. `ReservationController` is the screen "Reservar quarto" (`reservations.fxml`) with three tabs. Tab "1. Cliente" includes `client.fxml` (`ClientController`). Tab "2. Quarto" includes `free-rooms.fxml` (`FreeRoomController`). Tab "3. Confirmar" shows the client, room, dates, price summary and total, the "Confirmar reserva" button, and the client reservations table. Tabs 2 and 3 stay disabled until a client and a room are chosen. The list button "Reservas" in the menu shows only when `canUse(actor, Permission.MANAGE_RESERVATIONS)` is true (H4Y-81). `ReservationController` gets the two included controllers with `fx:include` and gives them callbacks (`onClientChosen`, `onRoomChosen`). If the quote throws in `onRoomChosen`, the room tab shows the message. The static `summaryText(roomNumber, quote)` builds the price summary that the screen shows before the confirmation (AC-4). After the save, the screen shows "Reserva criada para o quarto N." and forgets the room choice. It does not read the price again.

H4Y-81 (RF-11, RF-13, RF-14) makes the screen "Reservas" (`reservations-list.fxml`) the main screen. The list button "Reservas" in the menu shows for users with `MANAGE_RESERVATIONS`. For these users, the screen opens by default after login. It replaces the H4Y-82 check-in and check-out screen. `ReservationsController` lists the `ReservationSummary` rows of `HotelFacade.listActiveReservations`. The static `filter` searches by client name or document and applies the quick filters. The static `canCheckIn` and `canCheckOut` decide which button is on. `canCheckIn` also checks the stay period (Q-61). The "+ Reservar quarto" button opens `reservations.fxml` in the same area. It is the only way to open that screen. The return to the list after a save comes with PR #53 (H4Y-81 AC-9).

H4Y-55 (RF-12, Q-05) adds the cancel. The receptionist and the manager cancel a RESERVED reservation with the "Cancelar" button on the screen "Reservas". The static `canCancel` turns the button on only for a RESERVED row. The screen asks first with `cancelQuestion` (room and dates). `ReservationService.cancel(reservationId, actor)` checks `MANAGE_RESERVATIONS`, reads the reservation and calls `Reservation.checkCanCancel()`. It refuses a cancelled reservation ("A reserva já está cancelada."), a reservation with a check-in ("A reserva já tem check-in.") and a reservation with a check-out ("A reserva já tem check-out."). `ReservationRepository.cancel(id)` runs `UPDATE ... SET status = 'cancelled' WHERE id = ? AND status = 'reserved'`. The row stays in the database, so the client history shows it. A cancelled reservation does not block the room (`Reservation.overlaps`). An update that changes no row gives "A reserva mudou de estado. Atualize a lista.". The planned `Reservation.cancel()` is replaced by `checkCanCancel()`, as for the check-in and the check-out. The cancel button is on the screen "Reservas", so `onCancelReservationClicked` is added to `ReservationsController`. No code moved from `ReservationController`.

H4Y-212 (RF-14, RF-05, RF-11, Q-68) frees the room after the check-out. `Reservation.overlaps` returns false for `CANCELLED` and `CHECKED_OUT`. Only `RESERVED` and `CHECKED_IN` block the nights. `RoomService.searchRooms` and `RoomService.isAvailable` use this rule, so the free-room search and `ReservationService.create` see the room as free after the check-out, also when the guest leaves before the end date. `JdbcReservationRepository.save` repeats the rule in SQL: `status NOT IN ('cancelled', 'checked_out')`. The check-out changes only `status` and `checked_out_at`. The closed reservation keeps its dates, so its price (nights times `base_price`) does not change, and it stays in the client history. No new class, method or column.

H4Y-57 (RF-22, Q-05, Q-36) adds the permanent delete of a reservation before the check-in. `Permission.DELETE_RESERVATIONS` allows only the manager. `ReservationService.delete(reservationId, actor)` checks it first and throws `AccessDeniedException` ("Só o gestor pode apagar reservas.") for other users. An unknown id throws `ReservationNotFoundException` ("A reserva não existe.", AC-3). `JdbcReservationRepository.delete` runs `DELETE FROM reservations WHERE id = ? AND status = 'reserved'`, so a check-in or a cancel at the same moment stops the delete. Only a RESERVED reservation is deleted (Q-05). The service reads the state first. For a cancelled, checked-in or checked-out reservation it throws the same message and does not call the repository, so a cancelled reservation stays in the history. When no row is deleted, the service throws "A reserva mudou de estado. Atualize a lista.". The deleted row is gone from the active list and the client history (AC-1), and the room is free again for the same nights (AC-2). On the "Reservas" screen, `ReservationsController` shows the "Apagar" button (`action-button, danger-button`) only when `canUse(actor, Permission.DELETE_RESERVATIONS)` is true. The static `canDelete` turns it on only for a `RESERVED` row (AC-4). The static `deleteQuestion` gives the confirmation text. The refusal for other roles (H4Y-58) and the refusal after the check-in with its own message (story block-delete-after-check-in) add guards to the same method. The ids replace the old planned `delete(reservation, user)` signature, as in `checkIn` and `checkOut`.

H4Y-91 (RF-08) adds the room items. A `RoomItem` links one room to one stock item, with a quantity from 1 to 255. `RoomRepository` reads the items of a room (`findItems`), saves an item with its quantity (`saveItem`: it updates the row, or inserts it when no row exists, in one transaction) and removes an item (`deleteItem`: it returns false when the database refuses the delete with SQL error 547). `RoomService` takes `ItemRepository` as its fourth dependency. `configureItem(room, item, quantity, actor)` adds an item or changes its quantity (AC-1, AC-6). `removeItem(room, item, actor)` throws `RoomItemInUseException` when `deleteItem` returns false (AC-2, AC-4). `listRoomItems(room, actor)` gives the items of one room. `parseQuantity(text)` accepts text of one to three digits and returns the number, so "0" gives 0. It refuses null, blank text and text that is not one to three digits, including a negative number, with "A quantidade é inválida." (AC-7). `configureItem` refuses a quantity below 1 and above 255 with the same message. An unknown room gives "O quarto não existe." (AC-3). An item that is not in the catalogue gives "O item não existe no catálogo." (AC-8). A user without `MANAGE_ROOMS` gets `AccessDeniedException` (AC-5). No new `Permission` value is added. `HotelFacade` has `configureRoomItem`, `removeRoomItem`, `listRoomItems` and `parseRoomItemQuantity`, with the same rules. The item part of `RoomController` is the section "Itens do quarto". It shows only for `MANAGE_ROOMS`. Its table shows the item and the quantity. "Guardar item" adds an item or changes its quantity (`configureRoomItem`). "Remover item" asks for a confirmation, then calls `removeRoomItem`.

H4Y-190 (RF-08, RF-29, Q-58) makes the stock follow the room items. `configureItem` compares the new quantity with the quantity in the room. More units give a `USE` movement with the difference. Fewer units give an `ENTRY` movement with the difference. The same quantity gives no movement. `removeItem` gives an `ENTRY` movement with the quantity that was in the room. When the difference is above the stock of the item, `configureItem` refuses with "A quantidade é maior que o stock do item." and nothing changes. `RoomRepository.saveItem` and `deleteItem` take the movement (null when the stock does not change) and save the room item and the movement in one transaction. `JdbcRoomRepository` uses the package method `JdbcItemRepository.applyMovement(connection, movement)`, the same code as `addMovement`. A `NotEnoughStockException` from the database becomes the same message. No table changes. In `RoomController`, the item list shows the name and the stock, for example "toalhas (18)" (`itemText`, AC-8), and reads the catalogue again after "Guardar item" and "Remover item". A click on a row of the room item table puts its item (`choiceFor`) and its quantity in the fields below the table (AC-9). When the lists cannot be read again after a saved change, the message keeps the saved text and adds the error (`refreshErrorText`). `deleteItem` saves the movement only when the DELETE removes a row, so the stock does not go up twice when two managers remove the same item.

H4Y-111 (RF-27, Q-18) adds the record of a client suggestion or complaint. The menu button "Sugestões e reclamações" shows for users with `Permission.REGISTER_FEEDBACK` (receptionist and manager; the manager may use every function, H4Y-23). The screen `feedback.fxml` (`FeedbackController`) has the type (Sugestão or Reclamação), an optional client from `HotelFacade.listClients` (button "Sem cliente" clears it) and the text. `FeedbackService.save(client, type, description, actor)` checks the permission first and throws `AccessDeniedException` ("Não tem permissão para registar sugestões ou reclamações.", AC-4). Then it refuses no type ("Escolha o tipo: sugestão ou reclamação."), an empty text ("Escreva o texto da sugestão ou reclamação.", AC-3) and a text above 500 characters ("O texto tem no máximo 500 caracteres."). It trims the text. `JdbcFeedbackRepository.save` inserts one row in `feedback` (`database/v19-create-feedback.sql`) with `created_at = SYSDATETIME()` and reads the id and the time with `OUTPUT`. No client gives `customer_id` NULL. SQL error 547 (the client was removed at the same moment) throws `IllegalArgumentException`. The screen shows the type, the date and time and the client. H4Y-131 adds the manager list, and H4Y-193 splits it into two pages. The menu buttons "Ver sugestões" and "Ver reclamações" show only for `Permission.VIEW_FEEDBACK` (manager only). `MainController.onSuggestionsClicked` and `onComplaintsClicked` open `suggestions.fxml` and `complaints.fxml` with `openScreen`, so the menu marks them. Both pages use `FeedbackListController`; the page root gives the type in `userData` (SUGGESTION or COMPLAINT). `HotelFacade.listFeedback(type, actor)` calls `FeedbackService.list(type, actor)`. The service checks `VIEW_FEEDBACK` first and throws `AccessDeniedException` ("Não tem permissão para consultar sugestões ou reclamações."). `JdbcFeedbackRepository.findByType(type)` reads `feedback` WHERE `type = ?`, with a LEFT JOIN on `customers`, `reservations` and `rooms`, the newest first (`ORDER BY f.created_at DESC, f.id DESC`). No client or no reservation gives null. `FeedbackType.fromDatabase` reads the column `type`. The table shows the text, the date and time and the client; the complaints page also shows the reservation (`FeedbackController.reservationText`: room, dates and state, or "Sem reserva"). An empty page shows "Ainda não existem reclamações registadas." or "Ainda não existem sugestões registadas.". `HotelFacade` takes `FeedbackService` as its twelfth constructor parameter, after `RoomServiceRequestService`.

H4Y-192 (RF-27) links a complaint to a reservation of the client. `Feedback` has an optional `reservation` (`ClientReservation`). In `feedback.fxml`, the reservation box shows all reservations of the chosen client, also the cancelled ones (`HotelFacade.listClientReservations`). The box is active only for a complaint with a client. `FeedbackService.save` refuses a reservation on a suggestion or without a client. `JdbcFeedbackRepository.save` inserts nothing when the reservation is not of the client (INSERT ... SELECT ... WHERE EXISTS). `JdbcReservationRepository.delete` clears `feedback.reservation_id` in the same transaction, so the complaint stays. `database/v23-alter-feedback-reservation.sql` adds the column.

H4Y-201 (RF-27, RF-01, RF-19, Q-65) gives the client a side menu after the card login. `CardLoginController` opens `client-main.fxml` (`ClientMainController`) only after `HotelFacade.loginWithCard` returns the card; a refused card stays on "Entrar com cartão". The menu has only "Entradas" and "Sugestões/Reclamações", never a staff function. "Sugestões/Reclamações" shows only for a card of a reservation. "Entradas" opens `my-card.fxml` in the centre: `MyCardController` keeps the place buttons and adds a table with the place and the time of each pass of the card (`HotelFacade.listCardEntries(card)`, `CardQueryService.listCardEntries`, `CardAccessService.listEntries`). The table shows the newest pass first. After each allowed entry, `MyCardController.addEntry` puts the new pass at the top of the table with no new query, so a failed reload cannot replace "Entrada permitida". `CardAccessService.listEntries` refuses a null or not saved card with `IllegalArgumentException`. The table has a minimum height of 160, so rows stay visible when the card has many places. `CardQueryService.entries` reads each zone name one time only and makes no query when there are no passes. "Sair" moves from `MyCardController` to `ClientMainController`. "Sugestões/Reclamações" opens `reservation-feedback.fxml`, which reuses `FeedbackListController` with `userData` RESERVATION: the columns type, date and time, and text, read-only. `HotelFacade.listCardFeedback(card)` calls `FeedbackService.listByCard(card)`. The card is the credential, so no staff `Permission` applies: a null card or a card without a reservation throws `AccessDeniedException` ("Só o cartão de uma reserva mostra as sugestões e reclamações."). `JdbcFeedbackRepository.findByReservation(reservationId)` reads `feedback` WHERE `reservation_id = ?`, the newest first, so no row of another reservation shows. It reads both types, so the suggestions of story S6b show with no change. An empty list shows "Ainda não existem sugestões nem reclamações nesta reserva.". No table changes.

H4Y-216 (RF-27, RF-01, Q-65) lets the client with the card record a suggestion or a complaint. `reservation-feedback.fxml` has a form above the list: type, text and "Registar". `FeedbackListController.onSaveCardFeedbackClicked` calls `HotelFacade.saveCardFeedback(card, type, description)` and `FeedbackService.saveByCard`. The client does not choose a reservation: it comes from the card. The card is the credential, so `REGISTER_FEEDBACK` does not change. `JdbcFeedbackRepository.saveByCard` does one INSERT ... SELECT from `access_cards` and `reservations` WHERE the card is active. So a card that the check-out disabled after the login saves nothing and throws `CardInactiveException`. The type and text rules are the same as in `FeedbackService.save`. After the save, the list loads again and shows "Sugestão registada. O gestor vai recebê-la.". `suggestions.fxml` now has the reservation column, like `complaints.fxml`. `database/v30-alter-feedback-suggestion-reservation.sql` lets a suggestion have a reservation. The reception screen does not change: it still links only a complaint.

H4Y-92 (RF-11, RF-18) adds the restaurant and the pool to a new reservation. Tab "3. Confirmar" of "Reservar quarto" has one check box for each zone with `requires_reservation = 1` (in the reference data v4: "Restaurante" and "Piscina"), not selected by default. `LocationService.listReservableZones` (and `HotelFacade.listReservableZones`) gives these zones to a user with `MANAGE_RESERVATIONS`. Each check box keeps the zone id. `ReservationService.create` and `HotelFacade.createReservation` get `locationIds`: `Reservation.locationIds` holds both ids, one of them or none (AC-1 to AC-3). The id, not the name, identifies the zone, so the manager can rename a zone and the reservation still saves. `JdbcReservationRepository.save` inserts the reservation and one `reservation_locations` row per id in one transaction. It checks the id with `requires_reservation = 1`. If a zone does not exist or no longer needs a reservation, the save stops and nothing is saved. Only this SQL checks `requires_reservation = 1`: `ReservationService` and the in-memory test repository do not check it. `create` treats a null list as empty and keeps each id once (`distinct`), so a repeated id does not break the primary key of `reservation_locations`. Only `save` fills `Reservation.locationIds`: `findById`, `findByRoom` and `findByRooms` do not read the zones, so the list is empty there. `findActive` gives the current names in `ReservationSummary.locations` (`FOR XML PATH`, because the delivery server is SQL Server 2016 and has no `STRING_AGG`, H4Y-179; "" when none), and the screen "Reservas" shows them in the column "Locais". `delete` deletes the `reservation_locations` rows first, in the same transaction, because the foreign keys have no CASCADE (Q-36). To change the zones after the create is not in the statement, so the planned `addLocation` and `removeLocation` stay planned. The card check (RF-18) is in the final delivery.

```mermaid
classDiagram
    %% ==========================================
    %% LAYER 1: INTERFACE (JavaFX Controllers)
    %% ==========================================
    class LoginController {
        -onLoginClicked() void
        -onCardLoginClicked() void
    }
    class CardLoginController {
        +CardLoginController(facade: HotelFacade)
        -onLoginClicked() void
        -onPasteClicked() void
        -onBackClicked() void
        ~CLIENT_SCREEN: String$
        ~pasteText(text: String)$ String[]
    }
    class CardCopy {
        ~copyText(issued: IssuedCard) String$
        ~addCopyButton(dialog: Alert, issued: IssuedCard) void$
    }
    class MyCardController {
        -entryTable: TableView~CardEntry~
        +MyCardController(facade: HotelFacade)
        -initialize() void
        -showEntries(card: MagneticCard) void
        -placeButton(card: MagneticCard, place: CardPlace) Button
        -onPlaceClicked(card: MagneticCard, place: CardPlace) void
        -showResult(text: String, allowed: boolean) void
        ~addEntry(entries: List~CardEntry~, card: MagneticCard, place: CardPlace, entry: CardAccessRecord)$ void
    }
    class ClientMainController {
        ~ENTRIES_SCREEN: String$
        ~FEEDBACK_SCREEN: String$
        -entriesButton: Button
        -feedbackButton: Button
        -contentPane: StackPane
        +ClientMainController(facade: HotelFacade)
        -initialize() void
        -onEntriesClicked() void
        -onFeedbackClicked() void
        -openScreen(fxmlName: String, menuButton: Button) void
        -onLogoutClicked() void
    }
    class MainController {
        -cardsButton: Button
        -suggestionsButton: Button
        -complaintsButton: Button
        -initialize() void
        -onStaffClicked() void
        -onFloorsClicked() void
        -onRoomsClicked() void
        -onReservationsListClicked() void
        -onReservationPriceClicked() void
        -onPricesClicked() void
        -onExtraPricesClicked() void
        -onStockClicked() void
        -onStockImportClicked() void
        -onStockImportReportsClicked() void
        -onCardsClicked() void
        -onRoomServiceClicked() void
        -onSuggestionsClicked() void
        -onComplaintsClicked() void
        -openScreen(fxmlName: String, menuButton: Button) void
        ~markSelected(styleClasses: List~String~, current: boolean) void$
        -onLogoutClicked() void
        -openLogin() void
    }
    class HotelApp {
        +facade: HotelFacade$
        +currentUser: User$
        +currentCard: MagneticCard$
        +startError: String$
        +start(stage: Stage) void
    }
    class ScreenLoader {
        +load(fxmlName: String) Parent
        +load(fxmlName: String, controllerType: Class~T~, setup: Consumer~T~) Parent
    }
    class MessageStyle {
        ~markSuccess(styleClasses: List~String~, success: boolean) void$
    }
    class RoomController {
        -initialize() void
        -onSaveRoomClicked() void
        -onSaveRoomChangesClicked() void
        -onRemoveRoomClicked() void
        -onClearClicked() void
        -onConfigureRoomItemClicked() void
        -onRemoveRoomItemClicked() void
        ~toRoom(row: RoomSummary) Room$
    }
    class ClientController {
        -initialize() void
        -onSearchClientClicked() void
        -onRegisterClientClicked() void
        -onSaveClientChangesClicked() void
        -onRemoveClientClicked() void
        -onContinueClicked() void
        -onClearClicked() void
        +setOnClientChosen(onClientChosen: Consumer~Client~) void
    }
    class ReservationController {
        +ReservationController(facade: HotelFacade)
        -initialize() void
        -onClientChosen(client: Client) void
        -onRoomChosen(choice: Choice) void
        -onCreateReservationClicked() void
        ~summaryText(roomNumber: int, quote: ReservationQuote) String$
        +onAddExtraClicked() void
        +onRemoveExtraClicked() void
        +onAddLocationClicked() void
        +onRemoveLocationClicked() void
    }
    %% The Total (sem IVA) column refreshes after an extra changes.
    class ReservationsController {
        -totalPriceColumn: TableColumn
        +ReservationsController(facade: HotelFacade)
        ~canCheckIn(row: ReservationSummary, today: LocalDate) boolean$
        ~issuedCardText(issued: IssuedCard) String$
        ~canCheckOut(row: ReservationSummary) boolean$
        ~canCancel(row: ReservationSummary) boolean$
        ~cancelQuestion(row: ReservationSummary) String$
        ~canDelete(row: ReservationSummary) boolean$
        ~deleteQuestion(row: ReservationSummary) String$
        ~statusText(status: ReservationStatus) String$
        ~filter(rows: List~ReservationSummary~, filter: QuickFilter, text: String, today: LocalDate) List~ReservationSummary~$
        -initialize() void
        -onNewReservationClicked() void
        -onCheckInClicked() void
        -onCheckOutClicked() void
        -onCancelReservationClicked() void
        -onDeleteReservationClicked() void
        -loadReservations() boolean
        -reloadAfterExtraChange() void
        -applyFilter() void
        -currentFilter() QuickFilter
        -updateButtons(chosen: ReservationSummary) void
        -matchesFilter(row: ReservationSummary, filter: QuickFilter, today: LocalDate) boolean$
        -showMessage(message: String, success: boolean) void
    }
    class QuickFilter {
        <<enumeration>>
        ALL_ACTIVE
        ARRIVING_TODAY
        CHECKED_IN
    }
    class DateCell {
        -updateItem(date: LocalDate, empty: boolean) void
    }
    class StaffController {
        -initialize() void
        -onCreateStaffClicked() void
        -onSaveStaffChangesClicked() void
        -onClearClicked() void
        -onRemoveStaffClicked() void
        +onListUsersClicked() void
        -onFindUserClicked() void
    }
    class CardController {
        +onIssueCardClicked() void
        +onIssueMasterCardClicked() void
        +onBlockMasterCardClicked() void
    }
    class MasterCardController {
        -initialize() void
        -onBlockClicked() void
        -onReplaceClicked() void
        ~stateText(card: MagneticCard)$ String
        ~blockedAtText(card: MagneticCard)$ String
        ~blockedMessage(card: MagneticCard)$ String
        ~issuedText(issued: IssuedCard)$ String
        ~issuedMessage(card: MagneticCard)$ String
    }
    class StockController {
        -initialize() void
        -onSaveItemClicked() void
        -onEditItemClicked() void
        -onClearClicked() void
        -onRegisterMovementClicked() void
    }
    class StockImportController {
        -facade: HotelFacade
        -chosenFile: String
        -preview: StockImport
        -previewFile: String
        +StockImportController(facade: HotelFacade)
        -initialize() void
        -onChooseFileClicked() void
        -onImportClicked() void
        -onConfirmClicked() void
        -onCancelClicked() void
        ~previewToConfirm(preview: StockImport, previewFile: String, chosenFile: String)$ StockImport
        ~previewMessage(preview: StockImport)$ String
        ~resultMessage(result: StockImport)$ String
        ~chosenFileText(file: String)$ String
    }
    class StockImportReportController {
        ~ALL: ImportSupplier$
        -facade: HotelFacade
        -loadingSuppliers: boolean
        -supplierChoice: ComboBox~ImportSupplier~
        +StockImportReportController(facade: HotelFacade)
        -initialize() void
        -onRefreshClicked() void
        -loadSuppliersAndImports() void
        -loadImports() void
        -showReport(chosen: StockImport) void
        ~supplierOptions(suppliers: List~ImportSupplier~)$ List~ImportSupplier~
        ~keepChoice(options: List~ImportSupplier~, chosen: ImportSupplier)$ ImportSupplier
        ~supplierText(stockImport: StockImport, shown: List~StockImport~)$ String
        ~dateTimeText(dateTime: LocalDateTime)$ String
        ~summaryText(report: StockImport)$ String
    }
    class FeedbackController {
        -facade: HotelFacade
        -typeBox: ComboBox~FeedbackType~
        -clientBox: ComboBox~Client~
        -reservationBox: ComboBox~ClientReservation~
        -descriptionArea: TextArea
        -messageLabel: Label
        +FeedbackController(facade: HotelFacade)
        -initialize() void
        -onNoClientClicked() void
        -onNoReservationClicked() void
        -loadReservations(client: Client) void
        -onSaveFeedbackClicked() void
        -showMessage(text: String, success: boolean) void
        ~clientText(client: Client) String$
        ~reservationText(reservation: ClientReservation) String$
        ~confirmationText(feedback: Feedback) String$
    }
    class FeedbackListController {
        ~RESERVATION_PAGE: String$
        -facade: HotelFacade
        -screenRoot: VBox
        -listLabel: Label
        -feedbackTable: TableView~Feedback~
        -typeColumn: TableColumn~Feedback, String~
        -descriptionColumn: TableColumn~Feedback, String~
        -createdAtColumn: TableColumn~Feedback, String~
        -clientColumn: TableColumn~Feedback, String~
        -reservationColumn: TableColumn~Feedback, String~
        -typeLabel: Label
        -typeBox: ComboBox~FeedbackType~
        -descriptionLabel: Label
        -descriptionArea: TextArea
        -messageLabel: Label
        +FeedbackListController(facade: HotelFacade)
        -initialize() void
        -load(type: FeedbackType) void
        -onSaveCardFeedbackClicked() void
        -showMessage(text: String, success: boolean) void
        ~savedText(type: FeedbackType) String$
        ~emptyText(type: FeedbackType) String$
        ~dateTimeText(feedback: Feedback) String$
        ~clientText(feedback: Feedback) String$
    }
    class FloorController {
        -initialize() void
        -onSearchClicked() void
        -onCreateLocationClicked() void
        -onSaveLocationClicked() void
        -onRemoveLocationClicked() void
    }
    class PriceController {
        -initialize() void
        -onSavePriceClicked() void
    }
    class FreeRoomController {
        -initialize() void
        -onSearchClicked() void
        -onChooseRoomClicked() void
        +setOnRoomChosen(onRoomChosen: Consumer~Choice~) void
    }
    class Choice {
        <<record>>
        +room: Room
        +start: LocalDate
        +end: LocalDate
    }
    note for Choice "Nested record FreeRoomController.Choice"

    %% ==========================================
    %% LAYER 2: BUSINESS - FACADE
    %% ==========================================
    class HotelFacade {
        +HotelFacade(authService: AuthService, staffService: StaffService, locationService: LocationService, roomService: RoomService, stockService: StockService, clientService: ClientService, reservationService: ReservationService, extraPriceService: ExtraPriceService, cardAccessService: CardAccessService, cardQueryService: CardQueryService, roomServiceRequestService: RoomServiceRequestService, feedbackService: FeedbackService)
        +registerRoomService(roomNumber: String, type: RoomServiceType, actor: User) RoomServiceRequest
        +listRoomServiceTypes(actor: User) List~RoomServiceType~
        +createRoomService(name: String, price: BigDecimal, actor: User) void
        +listMasterCards(actor: User) List~MagneticCard~
        +blockMasterCard(number: String, actor: User) MagneticCard
        +replaceMasterCard(oldNumber: String, actor: User) IssuedCard
        +login(username: String, password: String) User
        +loginWithCard(number: String, code: String) MagneticCard
        +listCardPlaces(card: MagneticCard) List~CardPlace~
        +enterPlace(card: MagneticCard, place: CardPlace) CardAccessRecord
        +createReservation(client: Client, room: Room, start: LocalDate, end: LocalDate, locationIds: List~Long~, actor: User) Reservation
        +quoteReservation(room: Room, start: LocalDate, end: LocalDate, actor: User) ReservationQuote
        +listReservationExtraOptions(type: ExtraType, actor: User) List~ExtraService~
        +listReservationExtras(reservationId: long, type: ExtraType, actor: User) List~ReservationExtra~
        +addReservationExtra(reservationId: long, extraPriceId: long, type: ExtraType, actor: User) void
        +removeReservationExtra(reservationId: long, extraPriceId: long, type: ExtraType, chargedOnce: boolean, actor: User) void
        +quoteReservationPrice(reservationId: long, actor: User) ReservationPrice
        +listClientReservations(client: Client, actor: User) List~ClientReservation~
        +cancelReservation(reservationId: long, actor: User) void
        +deleteReservation(reservationId: long, actor: User) void
        +addLocation(reservation: Reservation, location: Location) void
        +removeLocation(reservation: Reservation, location: Location) void
        +registerClient(client: Client, actor: User) Client
        +listClients(actor: User) List~Client~
        +searchClients(field: ClientSearchField, text: String, actor: User) List~Client~
        +editClient(client: Client, actor: User) void
        +removeClient(id: long, actor: User) void
        +checkIn(reservationId: long, actor: User) IssuedCard
        +checkOut(reservationId: long, actor: User) void
        +listActiveReservations(actor: User) List~ReservationSummary~
        +issueCard(reservation: Reservation) MagneticCard
        +issueMasterCard(manager: Manager) MagneticCard
        +blockMasterCard(card: MagneticCard) void
        +listAllCards(actor: User) List~CardSummary~
        +getPlacesByCard(number: String, actor: User) List~CardEntry~
        +listCardEntries(card: MagneticCard) List~CardEntry~
        +getPassesByRoom(roomNumber: String, actor: User) List~CardEntry~
        +createStaff(name: String, username: String, password: String, role: Role, actor: User) void
        +canUse(actor: User, permission: Permission) boolean
        +editStaff(id: long, name: String, username: String, role: Role, actor: User) void
        +removeStaff(id: long, actor: User) void
        +listUsers(actor: User) List~User~
        +findUser(username: String, actor: User) User
        +searchRooms(start: LocalDate, end: LocalDate, type: RoomType, actor: User) List~Room~
        +searchRoomsWithMessage(start: LocalDate, end: LocalDate, type: RoomType, actor: User) RoomSearchResult
        +listSearchRoomTypes(actor: User) List~RoomType~
        +roomFloorLimits() Map
        +roomTypeTargets() List~RoomTypeTarget~
        +saveRoom(room: Room, actor: User) Room
        +editRoom(room: Room, actor: User) Room
        +removeRoom(id: long, actor: User) void
        +listRooms(actor: User) List~Room~
        +listRoomSummaries(roomTypeName: String, actor: User) List~RoomSummary~
        +listRoomTypes(actor: User) List~String~
        +configureRoomItem(room: Room, item: StockItem, quantity: int, actor: User) void
        +removeRoomItem(room: Room, item: StockItem, actor: User) void
        +listRoomItems(room: Room, actor: User) List~RoomItem~
        +parseRoomItemQuantity(text: String) int
        +setBasePrice(type: RoomType, price: BigDecimal, actor: User) void
        +listBasePrices(actor: User) List~RoomType~
        +parsePrice(text: String) BigDecimal
        +setExtraPrice(extra: ExtraService, price: BigDecimal, actor: User) void
        +listExtraPrices(actor: User) List~ExtraService~
        +createLocation(floorNumber: int, name: String, guestCardAccess: boolean, requiresReservation: boolean, actor: User) Location
        +editLocation(id: long, floorNumber: int, name: String, guestCardAccess: boolean, requiresReservation: boolean, actor: User) Location
        +removeLocation(id: long, actor: User) void
        +prepareImport(file: String, user: User) StockImport
        +confirmImport(preview: StockImport, user: User) StockImport
        +listImports(user: User) List~StockImport~
        +listImports(user: User, supplierKey: String) List~StockImport~
        +listImportSuppliers(user: User) List~ImportSupplier~
        +getImport(importId: long, user: User) StockImport
        +createItem(name: String, unit: String, actor: User) StockItem
        +editItem(item: StockItem, actor: User) void
        +listItems(actor: User) List~StockItem~
        +registerMovement(item: StockItem, type: MovementType, quantity: int, exitReason: ExitReason, user: User) StockMovement
        +parseQuantity(text: String) int
        +saveFeedback(client: Client, reservation: ClientReservation, type: FeedbackType, description: String, actor: User) Feedback
        +listFeedback(type: FeedbackType, actor: User) List~Feedback~
        +saveCardFeedback(card: MagneticCard, type: FeedbackType, description: String) void
        +listCardFeedback(card: MagneticCard) List~Feedback~
        +listFloors(actor: User) List~Floor~
        +findFloor(number: int, actor: User) Floor
        +listReservableZones(actor: User) List~Location~
    }

    %% ==========================================
    %% LAYER 2: BUSINESS - SERVICES
    %% ==========================================
    class AuthService {
        +login(username: String, password: String) User
        +hashPassword(password: String) String
        +matchesPassword(password: String, passwordHash: String) boolean
    }
    class ClientService {
        +ClientService(clientRepository: ClientRepository)
        +register(client: Client, actor: User) Client
        +listClients(actor: User) List~Client~
        +searchClients(field: ClientSearchField, text: String, actor: User) List~Client~
        +editClient(client: Client, actor: User) void
        +removeClient(id: long, actor: User) void
    }
    class LocationService {
        -RECEPTION_FLOORS: Set~Integer~$
        -RESTAURANT_ZONES: List~String~$
        +createLocation(floorNumber: int, name: String, guestCardAccess: boolean, requiresReservation: boolean, actor: User) Location
        +editLocation(id: long, floorNumber: int, name: String, guestCardAccess: boolean, requiresReservation: boolean, actor: User) Location
        +removeLocation(id: long, actor: User) void
        +listFloors(actor: User) List~Floor~
        +findFloor(number: int, actor: User) Floor
        +listReservableZones(actor: User) List~Location~
        +canAccess(location: Location, actor: User) boolean
    }
    class RoomService {
        -ROOMS_PER_FLOOR: int$
        -ROOM_FLOOR_LIMITS: Map$
        -ROOM_TYPE_TARGETS: List~RoomTypeTarget~$
        +RoomService(roomRepository: RoomRepository, roomTypeRepository: RoomTypeRepository, reservationRepository: ReservationRepository, itemRepository: ItemRepository)
        +isAvailable(room: Room, start: LocalDate, end: LocalDate) boolean
        +searchRooms(start: LocalDate, end: LocalDate, type: RoomType, actor: User) List~Room~
        +searchRoomsWithMessage(start: LocalDate, end: LocalDate, type: RoomType, actor: User) RoomSearchResult
        +listSearchRoomTypes(actor: User) List~RoomType~
        +roomFloorLimits() Map
        +roomTypeTargets() List~RoomTypeTarget~
        +saveRoom(room: Room, actor: User) Room
        +editRoom(room: Room, actor: User) Room
        +removeRoom(id: long, actor: User) void
        +listRooms(actor: User) List~Room~
        +listRoomSummaries(roomTypeName: String, actor: User) List~RoomSummary~
        +listRoomTypes(actor: User) List~String~
        +configureItem(room: Room, item: StockItem, quantity: int, actor: User) void
        +removeItem(room: Room, item: StockItem, actor: User) void
        +listRoomItems(room: Room, actor: User) List~RoomItem~
        +parseQuantity(text: String) int
        +setBasePrice(type: RoomType, price: BigDecimal, actor: User) void
        +listBasePrices(actor: User) List~RoomType~
        +parsePrice(text: String) BigDecimal
    }
    class ReservationService {
        +ReservationService(reservationRepository: ReservationRepository, roomService: RoomService, roomTypeRepository: RoomTypeRepository)
        +create(client: Client, room: Room, start: LocalDate, end: LocalDate, locationIds: List~Long~, actor: User) Reservation
        +quote(room: Room, start: LocalDate, end: LocalDate, actor: User) ReservationQuote
        +listClientReservations(client: Client, actor: User) List~ClientReservation~
        +cancel(reservationId: long, actor: User) void
        +delete(reservationId: long, actor: User) void
        +addLocation(reservation: Reservation, location: Location) void
        +removeLocation(reservation: Reservation, location: Location) void
        +checkIn(reservationId: long, actor: User) Reservation
        +checkOut(reservationId: long, actor: User) void
        +listActive(actor: User) List~ReservationSummary~
    }
    class StaffService {
        +createStaff(name: String, username: String, password: String, role: Role, actor: User) void
        +editStaff(id: long, name: String, username: String, role: Role, actor: User) void
        +removeStaff(id: long, actor: User) void
        +listUsers(actor: User) List~User~
        +findUser(username: String, actor: User) User
    }
    class CardAccessService {
        +ENTRY_REFUSED: String$
        +LOGIN_FAILED: String$
        +login(number: String, code: String) MagneticCard
        +findCardByReservation(reservationId: long) Optional~MagneticCard~
        +issueCard(reservation: Reservation, actor: User) IssuedCard
        +issueMasterCard(manager: User, actor: User) IssuedCard
        +replaceMasterCard(oldNumber: String, actor: User) IssuedCard
        +listMasterCards(actor: User) List~MagneticCard~
        +blockMasterCard(number: String, actor: User) MagneticCard
        +activateCard(number: String, actor: User) MagneticCard
        +deactivateCard(number: String, actor: User) MagneticCard
        +blockCard(number: String, actor: User) MagneticCard
        +canOpen(card: MagneticCard, location: Location) boolean
        +canOpenRoom(card: MagneticCard, room: Room) boolean
        +register(card: MagneticCard, room: Room, location: Location) CardAccessRecord
        +listPlaces(card: MagneticCard) List~CardPlace~
        +enter(card: MagneticCard, place: CardPlace) CardAccessRecord
        +getPlacesByCard(number: String, actor: User) List~CardAccessRecord~
        +listEntries(card: MagneticCard) List~CardAccessRecord~
        +getPassesByRoom(room: Room, actor: User) List~CardAccessRecord~
    }
    class AccessCodeGenerator {
        +ALPHABET: String$
        +LENGTH: int$
        +AccessCodeGenerator()
        +AccessCodeGenerator(random: IntUnaryOperator)
        +next() String
    }
    class CardPlace {
        <<record>>
        +name: String
        +room: Room
        +location: Location
        +allowed: boolean
    }
    class IssuedCard {
        <<record>>
        +card: MagneticCard
        +accessCode: String
    }
    class CardNotFoundException {
        <<exception>>
    }
    class CardBlockedException {
        <<exception>>
        +CardBlockedException()
        +CardBlockedException(message: String)
    }
    class CardAlreadyIssuedException {
        <<exception>>
    }
    class MasterCardActiveException {
        <<exception>>
    }
    class CardInactiveException {
        <<exception>>
    }
    class EntryRefusedException {
        <<exception>>
        -reason: String
        +getReason() String
    }
    class StockService {
        +StockService(itemRepository: ItemRepository)
        +importStock(file: String, user: User) StockImport
        +prepareImport(file: String, user: User) StockImport
        +confirmImport(preview: StockImport, user: User) StockImport
        +createItem(name: String, unit: String, actor: User) StockItem
        +editItem(item: StockItem, actor: User) void
        +listItems(actor: User) List~StockItem~
        +registerMovement(item: StockItem, type: MovementType, quantity: int, exitReason: ExitReason, user: User) StockMovement
        +parseQuantity(text: String) int
        +listImports(user: User) List~StockImport~
        +listImports(user: User, supplierKey: String) List~StockImport~
        +listImportSuppliers(user: User) List~ImportSupplier~
        +getImport(importId: long, user: User) StockImport
        %% future: not in StockService yet (RF-28 import)
        +applyMovement(item: StockItem, type: MovementType, quantity: int, exitReason: ExitReason, user: User) StockMovement
    }
    class FeedbackService {
        +FeedbackService(repository: FeedbackRepository)
        +save(client: Client, reservation: ClientReservation, type: FeedbackType, description: String, actor: User) Feedback
        +saveByCard(card: MagneticCard, type: FeedbackType, description: String) void
        -requireType(type: FeedbackType) void$
        -checkedText(description: String) String$
        +list(type: FeedbackType, actor: User) List~Feedback~
        +listByCard(card: MagneticCard) List~Feedback~
    }
    class FeedbackRepository {
        <<interface>>
        +save(client: Client, reservation: ClientReservation, type: FeedbackType, description: String) Feedback
        +saveByCard(cardId: long, type: FeedbackType, description: String) boolean
        +findByType(type: FeedbackType) List~Feedback~
        +findByReservation(reservationId: long) List~Feedback~
    }
    class JdbcFeedbackRepository {
        -FOREIGN_KEY_ERROR: int$
        +JdbcFeedbackRepository(database: Database)
        +save(client: Client, reservation: ClientReservation, type: FeedbackType, description: String) Feedback
        +saveByCard(cardId: long, type: FeedbackType, description: String) boolean
        +findByType(type: FeedbackType) List~Feedback~
        +findByReservation(reservationId: long) List~Feedback~
        -find(sql: String, value: Object) List~Feedback~
        -clientOf(row: ResultSet) Client$
        -reservationOf(row: ResultSet) ClientReservation$
    }
    class LoginFailedException {
        <<exception>>
    }
    class AccessDeniedException {
        <<exception>>
    }
    class UsernameTakenException {
        <<exception>>
    }
    class StaffNotFoundException {
        <<exception>>
    }
    class StaffInUseException {
        <<exception>>
    }
    class FloorNotFoundException {
        <<exception>>
    }
    class LocationNotFoundException {
        <<exception>>
    }
    class LocationNameTakenException {
        <<exception>>
    }
    class LocationInUseException {
        <<exception>>
    }
    class RoomInUseException {
        <<exception>>
    }
    class RoomItemInUseException {
        <<exception>>
    }
    class ClientNotFoundException {
        <<exception>>
    }
    class ReservationNotFoundException {
        <<exception>>
    }
    class StockItemNameTakenException {
        <<exception>>
    }
    class StockItemNotFoundException {
        <<exception>>
    }
    class StockImportNotFoundException {
        <<exception>>
    }
    class DuplicateItemException {
        <<exception>>
    }
    class NotEnoughStockException {
        <<exception>>
    }

    %% ==========================================
    %% LAYER: CONFIG
    %% ==========================================
    class AppConfig {
        <<record>>
        +dbUrl: String
        +dbUser: String
        +dbPassword: String
        +load(file: Path) AppConfig$
        +toString() String
    }
    class Main {
        +main(args: String[]) void$
    }

    %% ==========================================
    %% LAYER: DATA
    %% ==========================================
    class UserRepository {
        <<interface>>
        +findAll() List~User~
        +findByUsername(username: String) Optional~User~
        +findById(id: long) Optional~User~
        +existsByUsername(username: String) boolean
        +save(user: User) User
        +update(user: User) boolean
        +delete(id: long) boolean
    }
    class FloorRepository {
        <<interface>>
        +findAll() List~Floor~
        +findByNumber(number: int) Optional~Floor~
    }
    class LocationRepository {
        <<interface>>
        +findById(id: long) Optional~Location~
        +findByFloorAndName(floorNumber: int, name: String) Optional~Location~
        +save(floorNumber: int, location: Location) Location
        +update(floorNumber: int, location: Location) void
        +delete(id: long) boolean
    }
    class RoomRepository {
        <<interface>>
        +findAll() List~Room~
        +findById(id: long) Optional~Room~
        +findSummaries() List~RoomSummary~
        +save(room: Room, floorLimit: int) Room
        +update(room: Room, floorLimit: int) Room
        +delete(id: long) boolean
        +findItems(roomId: long) List~RoomItem~
        +saveItem(roomId: long, itemId: long, quantity: int, movement: StockMovement) void
        +deleteItem(roomId: long, itemId: long, movement: StockMovement) boolean
    }
    class ClientRepository {
        <<interface>>
        +findById(id: long) Optional~Client~
        +findByDocument(documentType: DocumentType, document: String) Optional~Client~
        +findAll() List~Client~
        +search(field: ClientSearchField, text: String) List~Client~
        +save(client: Client) Client
        +update(client: Client) boolean
        +delete(id: long) boolean
    }
    class JdbcClientRepository
    class ReservationRepository {
        <<interface>>
        +findByRoom(roomId: long) List~Reservation~
        +findByRooms(roomIds: List~Long~) List~Reservation~
        +save(reservation: Reservation) Reservation
        +findByClient(clientId: long) List~ClientReservation~
        +findById(id: long) Optional~Reservation~
        +findActive() List~ReservationSummary~
        +checkIn(id: long) boolean
        +checkOut(id: long) boolean
        +cancel(id: long) boolean
        +delete(id: long) boolean
    }
    class JdbcReservationRepository {
        +findByRoom(roomId: long) List~Reservation~
        +findByRooms(roomIds: List~Long~) List~Reservation~
        +save(reservation: Reservation) Reservation
        +findByClient(clientId: long) List~ClientReservation~
        +findById(id: long) Optional~Reservation~
        +findActive() List~ReservationSummary~
        +checkIn(id: long) boolean
        +checkOut(id: long) boolean
        +cancel(id: long) boolean
        +delete(id: long) boolean
    }
    class Database {
        +NOT_AVAILABLE String$
        +connect() Connection
        +check() void
        +prepare(connection: Connection, sql: String, values: Object...) PreparedStatement$
    }
    class RoomTypeRepository {
        <<interface>>
        +findAll() List~RoomType~
        +updateBasePrice(id: long, price: BigDecimal) boolean
    }
    class ItemRepository {
        <<interface>>
        +findById(id: long) Optional~StockItem~
        +findByName(name: String) Optional~StockItem~
        +findBySupplierItem(supplierPartyId: String, supplierItemCode: String) Optional~StockItem~
        +findAll() List~StockItem~
        +save(item: StockItem) StockItem
        +update(item: StockItem) boolean
        +addMovement(movement: StockMovement) boolean
        +saveImport(stockImport: StockImport) StockImport
        +findImports() List~StockImport~
    }
    class CardRepository {
        <<interface>>
        +findByNumber(number: String) Optional~MagneticCard~
        +findById(id: long) Optional~MagneticCard~
        +existsByNumber(number: String) boolean
        +findByReservationId(reservationId: long) Optional~MagneticCard~
        +findByUserId(userId: long) List~MagneticCard~
        +findMasters() List~MagneticCard~
        +findSummaries() List~CardSummary~
        +save(card: MagneticCard) MagneticCard
        +update(card: MagneticCard) boolean
    }
    class CardAccessRecordRepository {
        <<interface>>
        +save(record: CardAccessRecord) CardAccessRecord
        +findByCardId(cardId: long) List~CardAccessRecord~
        +findByRoomId(roomId: long) List~CardAccessRecord~
    }
    class CardNumberGenerator {
        +CardNumberGenerator(cardRepository: CardRepository)
        +CardNumberGenerator(cardRepository: CardRepository, source: LongSupplier)
        +next() String
    }
    class JdbcCardRepository
    class JdbcCardAccessRecordRepository
    class JdbcUserRepository
    class JdbcFloorRepository
    class JdbcLocationRepository
    class JdbcRoomRepository {
        +findById(id: long) Optional~Room~
        +update(room: Room, floorLimit: int) Room
        +delete(id: long) boolean
        +findItems(roomId: long) List~RoomItem~
        +saveItem(roomId: long, itemId: long, quantity: int, movement: StockMovement) void
        +deleteItem(roomId: long, itemId: long, movement: StockMovement) boolean
    }
    class DuplicateRoomException
    class RoomNotAvailableException
    class ClientExistsException
    class ClientInUseException
    class RoomLimitExceededException
    class JdbcRoomTypeRepository
    class JdbcItemRepository

    %% ==========================================
    %% LAYER 3: DOMAIN - USERS
    %% ==========================================
    class User {
        <<abstract>>
        -id: Long
        -name: String
        -username: String
        -passwordHash: String
        -role: Role
    }
    class Receptionist
    class Manager
    class RestaurantStaff
    class Client {
        -id: Long
        -name: String
        -documentType: DocumentType
        -document: String
        -birthDate: LocalDate
        -phone: String
        -nationality: String
        -email: String
        -taxNumber: String
    }

    %% ==========================================
    %% LAYER 3: DOMAIN - HOTEL
    %% ==========================================
    class Floor {
        <<record>>
        +number: int
        +description: String
    }
    class Location {
        -id: Long
        -name: String
        -guestCardAccess: boolean
        -requiresReservation: boolean
    }
    class Room {
        +MAX_NUMBER: int$
        +Room(id: Long, number: int, floorNumber: int, roomTypeName: String)
        +getId() Long
        +getNumber() int
        +getFloorNumber() int
        +getRoomTypeName() String
        -id: Long
        -number: int
        -floorNumber: int
        -roomTypeName: String
    }
    class RoomTypeTarget {
        <<record>>
        -name: String
        -label: String
        -total: int
        +name() String
        +label() String
        +total() int
    }
    class ClientReservation {
        <<record>>
        -id: long
        -roomNumber: int
        -startDate: LocalDate
        -endDate: LocalDate
        -status: ReservationStatus
    }
    class ReservationSummary {
        <<record>>
        -id: long
        -clientName: String
        -document: String
        -roomNumber: int
        -startDate: LocalDate
        -endDate: LocalDate
        -status: ReservationStatus
        -locations: String
        -totalPrice: BigDecimal
    }
    class ReservationQuote {
        <<record>>
        -pricePerNight: BigDecimal
        -nights: long
    }
    class RoomSearchResult {
        <<record>>
        -rooms: List~Room~
        -message: String
        +rooms() List~Room~
        +message() String
    }
    class RoomSummary {
        <<record>>
        -id: long
        -number: int
        -floorNumber: int
        -floorDescription: String
        -roomTypeName: String
        -basePrice: BigDecimal
    }
    class RoomType {
        -id: Long
        -name: String
        -capacity: int
        -basePrice: BigDecimal
        +totalFor(start: LocalDate, end: LocalDate) BigDecimal
    }
    class RoomItem {
        -item: StockItem
        -quantity: int
        +getItem() StockItem
        +getQuantity() int
    }
    class Reservation {
        -id: Long
        -clientId: Long
        -roomId: long
        -createdByUserId: Long
        -locationIds: List~Long~
        +Reservation(id: Long, roomId: long, startDate: LocalDate, endDate: LocalDate, status: ReservationStatus)
        +Reservation(id: Long, clientId: Long, roomId: long, startDate: LocalDate, endDate: LocalDate, status: ReservationStatus, createdByUserId: Long)
        +Reservation(id: Long, clientId: Long, roomId: long, startDate: LocalDate, endDate: LocalDate, status: ReservationStatus, createdByUserId: Long, locationIds: List~Long~)
        +getId() Long
        +getClientId() Long
        +getRoomId() long
        +getCreatedByUserId() Long
        +getLocationIds() List~Long~
        +getStartDate() LocalDate
        +getEndDate() LocalDate
        +getStatus() ReservationStatus
        +validatePeriod(start: LocalDate, end: LocalDate) void$
        -startDate: LocalDate
        -endDate: LocalDate
        -status: ReservationStatus
        -checkedInAt: LocalDateTime
        -checkedOutAt: LocalDateTime
        +checkCanCheckIn(today: LocalDate) void
        +checkCanCheckOut() void
        +checkCanCancel() void
        +overlaps(start: LocalDate, end: LocalDate) boolean
    }
    class ReservationExtra {
        +extraPriceId() long
        +name() String
        +unitPrice() BigDecimal
        +chargedOnce() boolean
    }
    class ReservationExtrasController {
        ~setOnChanged(onChanged: Runnable) void
        ~selectReservation(selected: ReservationSummary) void
        -onAddClicked() void
        -onRemoveClicked() void
    }
    class ReservationExtrasService {
        +INACTIVE_RESERVATION: String$
        +listCatalogue(actor: User) List~ExtraService~
        +listExtras(reservationId: long, actor: User) List~ReservationExtra~
        +addExtra(reservationId: long, extraPriceId: long, actor: User) void
        +removeExtra(reservationId: long, extraPriceId: long, chargedOnce: boolean, actor: User) void
    }
    class ReservationServicesService {
        +listCatalogue(actor: User) List~ExtraService~
        +listServices(reservationId: long, actor: User) List~ReservationExtra~
        +addService(reservationId: long, extraPriceId: long, actor: User) void
        +removeService(reservationId: long, extraPriceId: long, chargedOnce: boolean, actor: User) void
    }
    class ReservationExtrasRepository {
        <<interface>>
        +findByReservation(reservationId: long, type: ExtraType) List~ReservationExtra~
        +add(reservationId: long, extra: ExtraService, replacedExtraId: Long) EditResult
        +remove(reservationId: long, extraPriceId: long, type: ExtraType, chargedOnce: boolean) boolean
    }
    class EditResult {
        <<enumeration>>
        ACCEPTED
        ALREADY_INCLUDED
        INACTIVE
    }
    class JdbcReservationExtrasRepository
    class ReservationPriceController {
        -showPrice() void
    }
    class ReservationPriceService {
        +quote(reservationId: long, actor: User) ReservationPrice
    }
    class ReservationPrice {
        +oneTimeCharges() BigDecimal
        +pricePerNight() BigDecimal
        +total() BigDecimal
    }
    class MagneticCard {
        -id: Long
        -number: String
        -type: CardType
        -reservationId: Long
        -userId: Long
        -active: boolean
        -blockedAt: LocalDateTime
        -accessCodeHash: String
        -accessCode: String
        +isBlocked() boolean
        +getState() CardState
    }
    class CardAccessRecord {
        -id: Long
        -cardId: long
        -roomId: Long
        -locationId: Long
        -entryDateTime: LocalDateTime
    }

    %% ==========================================
    %% LAYER 3: DOMAIN - EXTRAS
    %% ==========================================
    class ExtraService {
        -id: Long
        -name: String
        -type: ExtraType
        -price: BigDecimal
        +ExtraService(id: Long, name: String, type: ExtraType, price: BigDecimal)
        +getId() Long
        +getName() String
        +getType() ExtraType
        +getPrice() BigDecimal
    }
    class ExtraType {
        <<enumeration>>
        ROOM_EXTRA
        PAID_SERVICE
        ROOM_SERVICE
    }
    class ExtraPriceService {
        +ExtraPriceService(repository: ExtraPriceRepository)
        +listPrices(actor: User) List~ExtraService~
        +createRoomService(name: String, price: BigDecimal, actor: User) void
        +setPrice(extra: ExtraService, price: BigDecimal, actor: User) void
    }
    class PriceRules {
        -PriceRules()
        ~parse(text: String) BigDecimal$
        ~normalize(price: BigDecimal) BigDecimal$
    }
    class ExtraPriceRepository {
        <<interface>>
        +findAll() List~ExtraService~
        +insertRoomService(name: String, price: BigDecimal) boolean
        +updatePrice(id: long, price: BigDecimal) boolean
    }
    class CardEntry {
        <<record>>
        +cardNumber: String
        +cardType: CardType
        +place: String
        +entryDateTime: LocalDateTime
    }
    class CardQueryService {
        -cardAccessService: CardAccessService
        -cardRepository: CardRepository
        -roomRepository: RoomRepository
        -locationRepository: LocationRepository
        +CardQueryService(cardAccessService: CardAccessService, cardRepository: CardRepository, roomRepository: RoomRepository, locationRepository: LocationRepository)
        +listAllCards(actor: User) List~CardSummary~
        +getPlacesByCard(number: String, actor: User) List~CardEntry~
        +listCardEntries(card: MagneticCard) List~CardEntry~
        +getPassesByRoom(roomNumber: String, actor: User) List~CardEntry~
        -entries(card: MagneticCard, records: List~CardAccessRecord~) List~CardEntry~
    }
    class CardSummary {
        <<record>>
        +number: String
        +accessCode: String
        +type: CardType
        +reservationId: Long
        +owner: String
        +roomNumber: Integer
        +state: CardState
    }
    class CardListController {
        -facade: HotelFacade
        -allCards: List~CardSummary~
        -loaded: boolean
        -screenRoot: VBox
        -typeGroup: ToggleGroup
        -clientToggle: RadioButton
        -masterToggle: RadioButton
        -cardTable: TableView~CardSummary~
        -numberColumn: TableColumn
        -codeColumn: TableColumn
        -typeColumn: TableColumn
        -reservationColumn: TableColumn
        -ownerColumn: TableColumn
        -roomColumn: TableColumn
        -stateColumn: TableColumn
        -emptyLabel: Label
        -messageLabel: Label
        +CardListController(facade: HotelFacade)
        -initialize() void
        -loadCards() void
        -applyFilter() void
        -chosenType() CardType
        -openPlaces(card: CardSummary) void
        -showMessage(text: String, success: boolean) void
        ~typeText(type: CardType) String$
        ~codeText(card: CardSummary) String$
        ~reservationText(card: CardSummary) String$
        ~roomText(card: CardSummary) String$
        ~filter(cards: List~CardSummary~, type: CardType) List~CardSummary~$
        ~emptyText(type: CardType) String$
        ~resultMessage(cards: List~CardSummary~) String$
    }
    class RoomNotFoundException {
        +RoomNotFoundException()
    }
    class RoomPassesController {
        -facade: HotelFacade
        -roomNumberLabel: Label
        -roomNumberBox: ComboBox~String~
        -entryTable: TableView~CardEntry~
        -cardColumn: TableColumn
        -typeColumn: TableColumn
        -timeColumn: TableColumn
        -messageLabel: Label
        +RoomPassesController(facade: HotelFacade)
        -initialize() void
        -onSearchClicked() void
        -showMessage(text: String, success: boolean) void
        ~cardTypeText(type: CardType) String$
        ~resultMessage(entries: List~CardEntry~) String$
    }
    class CardPlacesController {
        -facade: HotelFacade
        -cardNumberLabel: Label
        -cardNumberField: TextField
        -entryTable: TableView~CardEntry~
        -placeColumn: TableColumn
        -timeColumn: TableColumn
        -messageLabel: Label
        +CardPlacesController(facade: HotelFacade)
        +showCard(number: String) void
        -initialize() void
        -onSearchClicked() void
        -showMessage(text: String, success: boolean) void
        ~timeText(time: LocalDateTime) String$
        ~resultMessage(entries: List~CardEntry~) String$
    }
    class ExtraPriceController {
        -facade: HotelFacade
        -extraLabel: Label
        -priceLabel: Label
        -extraTable: TableView~ExtraService~
        -nameColumn: TableColumn
        -priceColumn: TableColumn
        -typeColumn: TableColumn
        -priceField: TextField
        -saveButton: Button
        -messageLabel: Label
        -serviceNameLabel: Label
        -serviceNameField: TextField
        -servicePriceLabel: Label
        -servicePriceField: TextField
        +ExtraPriceController(facade: HotelFacade)
        -initialize() void
        -loadPrices() boolean
        -onSavePriceClicked() void
        -onCreateRoomServiceClicked() void
        -showMessage(text: String, success: boolean) void
        ~priceText(price: BigDecimal) String$
    }
    class JdbcExtraPriceRepository {
        +JdbcExtraPriceRepository(database: Database)
        +findAll() List~ExtraService~
        +insertRoomService(name: String, price: BigDecimal) boolean
        +updatePrice(id: long, price: BigDecimal) boolean
    }

    %% ==========================================
    %% ROOM SERVICE REQUESTS (H4Y-110, RF-15, Q-33)
    %% ==========================================
    class RoomServiceController {
        -facade: HotelFacade
        -roomLabel: Label
        -roomBox: ComboBox~String~
        -typeLabel: Label
        -typeBox: ComboBox~RoomServiceType~
        -messageLabel: Label
        +RoomServiceController(facade: HotelFacade)
        -initialize() void
        -onRegisterClicked() void
        -loadRooms() void
        -showMessage(text: String, success: boolean) void
        ~confirmationText(request: RoomServiceRequest) String$
        ~checkedInRooms(reservations: List~ReservationSummary~) List~String~$
    }
    class RoomServiceRequestService {
        -repository: RoomServiceRequestRepository
        +RoomServiceRequestService(repository: RoomServiceRequestRepository)
        +listServiceTypes(actor: User) List~RoomServiceType~
        +register(roomNumber: String, type: RoomServiceType, actor: User) RoomServiceRequest
        -parseRoomNumber(text: String) int$
    }
    class RoomNotOccupiedException {
        +RoomNotOccupiedException(roomNumber: int)
    }
    class RoomServiceRequestRepository {
        <<interface>>
        +findServiceTypes() List~RoomServiceType~
        +save(roomNumber: int, type: RoomServiceType) Optional~RoomServiceRequest~
    }
    class JdbcRoomServiceRequestRepository {
        -database: Database
        +JdbcRoomServiceRequestRepository(database: Database)
        +findServiceTypes() List~RoomServiceType~
        +save(roomNumber: int, type: RoomServiceType) Optional~RoomServiceRequest~
    }
    class RoomServiceRequest {
        -id: long
        -reservationId: long
        -roomNumber: int
        -type: RoomServiceType
        -unitPrice: BigDecimal
        -requestedAt: LocalDateTime
        +getId() long
        +getReservationId() long
        +getRoomNumber() int
        +getType() RoomServiceType
        +getUnitPrice() BigDecimal
        +getRequestedAt() LocalDateTime
    }
    class RoomServiceType {
        <<record>>
        +catalogueName: String
        +displayName() String
        +catalogueName() String
    }

    %% ==========================================
    %% LAYER 3: DOMAIN - STOCK
    %% ==========================================
    class StockItem {
        -id: Long
        -name: String
        -unit: String
        -stockQuantity: int
    }
    class StockMovement {
        -type: MovementType
        -quantity: int
        -dateTime: LocalDateTime
        -exitReason: ExitReason
        -supplierItemCode: String
    }
    class StockImport {
        -id: Long
        -supplierName: String
        -supplierPartyId: String
        -importedAt: LocalDateTime
        -fileFormat: StockFileFormat
        +getSupplierKey() String
    }
    class StockFileFormat {
        <<enumeration>>
        XML
        JSON
        +fromFileName(fileName: String) StockFileFormat$
    }

    %% ==========================================
    %% LAYER 3: DOMAIN - FEEDBACK
    %% ==========================================
    class Feedback {
        +MAX_DESCRIPTION_LENGTH: int$
        -id: long
        -client: Client
        -reservation: ClientReservation
        -type: FeedbackType
        -description: String
        -createdAt: LocalDateTime
        +getId() long
        +getClient() Client
        +getReservation() ClientReservation
        +getType() FeedbackType
        +getDescription() String
        +getCreatedAt() LocalDateTime
    }

    %% ==========================================
    %% ENUMS
    %% ==========================================
    class Role {
        <<enumeration>>
        CLIENT
        RECEPTIONIST
        MANAGER
        RESTAURANT
        SUPPLIER
        -displayName: String
        +displayName() String
    }
    class Permission {
        <<enumeration>>
        MANAGE_STAFF
        MANAGE_FLOORS
        MANAGE_ROOMS
        MANAGE_PRICES
        MANAGE_EXTRA_PRICES
        LIST_ROOMS
        MANAGE_STOCK
        IMPORT_STOCK
        MANAGE_CLIENTS
        SEARCH_ROOMS
        MANAGE_RESERVATIONS
        REGISTER_FEEDBACK
        VIEW_FEEDBACK
        DELETE_RESERVATIONS
        MANAGE_CARDS
        REGISTER_ROOM_SERVICE
        -allowedRoles: Set~Role~
        +allows(actor: User) boolean
    }
    class ReservationStatus {
        +fromDatabase(value: String) ReservationStatus$
        +allowsExtraChanges() boolean
        <<enumeration>>
        RESERVED
        CANCELLED
        CHECKED_IN
        CHECKED_OUT
    }
    class DocumentType {
        +displayName() String
        +fromDatabase(value: String) DocumentType$
        <<enumeration>>
        CC
        PASSPORT
        OTHER
    }
    class ClientSearchField {
        <<enumeration>>
        DOCUMENT
        NAME
        PHONE
        -displayName: String
        +displayName() String
    }
    class CardType {
        <<enumeration>>
        CLIENT
        MASTER
    }
    class CardState {
        <<enumeration>>
        ACTIVE
        BLOCKED
        DISABLED
        -displayName: String
        +displayName() String
    }
    class FeedbackType {
        <<enumeration>>
        SUGGESTION
        COMPLAINT
        -displayName: String
        +displayName() String
        +databaseValue() String
        +fromDatabase(value: String) FeedbackType$
    }
    class MovementType {
        <<enumeration>>
        ENTRY
        USE
        EXIT
    }
    class ExitReason {
        <<enumeration>>
        DISCARD
        RETURN
        LOSS
    }
    %% supplier file readers (RF-28, Q-59): XML (H4Y-125) and JSON (H4Y-126) with Jackson into OrderDocument; Order format (H4Y-195)
    class StockFileReader {
        <<interface>>
        +format() StockFileFormat
        +read(content: String) List~StockFileLine~
    }
    class XmlStockFileReader {
        +format() StockFileFormat
        +read(content: String) List~StockFileLine~
    }
    class JsonStockFileReader {
        +format() StockFileFormat
        +read(content: String) List~StockFileLine~
    }
    class OrderLineValidator {
        +validate(line: int, supplierName: String, partyId: String, itemCode: String, itemName: String, uom: String, quantity: String, boxCount: String, price: String, currency: String, tax: String) StockFileLine$
    }
    class StockFileLine {
        <<record>>
        +supplierName: String
        +supplierPartyId: String
        +supplierItemCode: String
        +itemName: String
        +unit: String
        +quantity: int
        +unitPrice: BigDecimal
        +taxPercent: BigDecimal
    }
    class ImportSupplier {
        <<record>>
        +key: String
        +name: String
        +toString() String
    }

    %% ==========================================
    %% INHERITANCES
    %% ==========================================
    User <|-- Receptionist
    User <|-- Manager
    User <|-- RestaurantStaff

    %% ==========================================
    %% ASSOCIATIONS
    %% ==========================================
    Client "1" --> "*" Reservation : makes
    Room "1" --> "*" Reservation : reserved in
    User "1" --> "*" Reservation : creates
    Reservation "1" *-- "*" ReservationExtra : includes
    ReservationExtra "*" --> "1" ExtraService : refers to
    ReservationsController --> ReservationExtrasController
    ReservationExtrasController --> HotelFacade
    ReservationPriceController --> HotelFacade
    HotelFacade --> ReservationExtrasService
    HotelFacade --> ReservationServicesService
    ReservationServicesService --> ReservationExtrasService : uses shared rules
    HotelFacade --> ReservationPriceService
    ReservationExtrasService --> ReservationExtrasRepository
    ReservationExtrasRepository ..> EditResult : returns
    ReservationPriceService --> ReservationExtrasRepository
    ReservationPriceService --> ReservationPrice : returns
    JdbcReservationExtrasRepository ..|> ReservationExtrasRepository
    Reservation "0..1" --> "0..1" MagneticCard : has
    User "0..1" --> "*" MagneticCard : owns
    MagneticCard "1" --> "*" CardAccessRecord : generates
    CardAccessRecord "*" --> "0..1" Room : at
    CardAccessRecord "*" --> "0..1" Location : at
    Floor "1" --> "*" Location : contains
    Floor "1" --> "*" Room : contains
    Room "*" --> "1" RoomType : has
    Room "*" --> "1" Floor : assigned to
    Room "1" --> "*" RoomItem : has
    RoomItem "*" --> "1" StockItem : refers to
    Reservation "*" --> "*" Location : includes
    Client "0..1" --> "*" Feedback : leaves
    Feedback "*" --> "0..1" ClientReservation : is about
    StockMovement "*" --> "1" StockItem : moves
    StockMovement "*" --> "1" User : recorded by
    StockImport "1" --> "1..*" StockMovement : records
    StockImport "*" --> "1" User : imported by
    StockImport "*" --> "1" StockFileFormat : read from
    XmlStockFileReader ..|> StockFileReader : implements
    JsonStockFileReader ..|> StockFileReader : implements
    XmlStockFileReader ..> OrderLineValidator : uses
    JsonStockFileReader ..> OrderLineValidator : uses
    OrderLineValidator ..> StockFileLine : creates
    StockFileReader ..> StockFileLine : reads
    StockService ..> StockFileReader : picks by format

    %% ==========================================
    %% DEPENDENCIES (Controllers -> Facade)
    %% ==========================================
    LoginController ..> HotelFacade : uses
    MainController ..> HotelFacade : uses
    RoomController ..> HotelFacade : uses
    ClientController ..> HotelFacade : uses
    ReservationController ..> HotelFacade : uses
    ReservationsController ..> HotelFacade : uses
    ReservationsController ..> ScreenLoader : opens reservations.fxml
    ReservationsController ..> QuickFilter : uses
    ReservationsController ..> DateCell : uses
    StaffController ..> HotelFacade : uses
    CardController ..> HotelFacade : uses
    MasterCardController ..> HotelFacade : uses
    CardLoginController ..> HotelFacade : uses
    MyCardController ..> HotelFacade : uses
    ClientMainController ..> HotelFacade : uses
    StockController ..> HotelFacade : uses
    StockImportController ..> HotelFacade : uses
    StockImportReportController ..> HotelFacade : uses
    StockImportReportController ..> ImportSupplier : filters by
    StockService ..> ImportSupplier : creates
    FeedbackController ..> HotelFacade : uses
    FeedbackController ..> ReservationsController : uses statusText
    FeedbackListController ..> HotelFacade : uses
    FloorController ..> HotelFacade : uses
    PriceController ..> HotelFacade : uses
    FreeRoomController ..> HotelFacade : uses
    FreeRoomController ..> Choice : creates
    ClientController ..> ClientSearchField : uses
    ReservationController "1" *-- "1" ClientController : includes clientStep
    ReservationController "1" *-- "1" FreeRoomController : includes roomStep

    %% ==========================================
    %% DEPENDENCIES (Facade -> Services)
    %% ==========================================
    HotelFacade ..> AuthService : uses
    HotelFacade ..> ClientService : uses
    HotelFacade ..> RoomService : uses
    HotelFacade ..> LocationService : uses
    HotelFacade ..> ReservationService : uses
    HotelFacade ..> StaffService : uses
    HotelFacade ..> CardAccessService : uses
    HotelFacade ..> StockService : uses
    HotelFacade ..> FeedbackService : uses
    StaffService ..> AuthService : uses
    AuthService ..> UserRepository : uses
    StaffService ..> UserRepository : uses
    LocationService ..> FloorRepository : uses
    LocationService ..> LocationRepository : uses
    ClientService ..> ClientRepository : uses
    ClientRepository ..> Client : stores
    ClientRepository ..> ClientSearchField : searches by
    ClientService ..> ClientSearchField : uses
    JdbcClientRepository ..|> ClientRepository : implements
    JdbcClientRepository ..> Database : uses
    ClientService ..> ClientExistsException : throws
    ClientRepository ..> ClientExistsException : throws
    ClientService ..> AccessDeniedException : throws
    ClientService ..> ClientNotFoundException : throws
    ClientRepository ..> ClientInUseException : throws
    Client --> DocumentType : has
    RoomService ..> RoomTypeRepository : uses
    UserRepository ..> User : stores
    FloorRepository ..> Floor : stores
    LocationRepository ..> Location : stores
    RoomTypeRepository ..> RoomType : stores
    JdbcUserRepository ..|> UserRepository : implements
    JdbcUserRepository ..> Database : uses
    JdbcFloorRepository ..|> FloorRepository : implements
    JdbcFloorRepository ..> Database : uses
    JdbcLocationRepository ..|> LocationRepository : implements
    JdbcCardRepository ..|> CardRepository : implements
    JdbcCardRepository ..> Database : uses
    JdbcCardAccessRecordRepository ..|> CardAccessRecordRepository : implements
    JdbcCardAccessRecordRepository ..> Database : uses
    CardRepository ..> MagneticCard : stores
    CardRepository ..> CardSummary : returns
    CardAccessRecordRepository ..> CardAccessRecord : stores
    CardNumberGenerator ..> CardRepository : uses
    CardAccessService ..> CardRepository : uses
    CardAccessService ..> CardAccessRecordRepository : uses
    CardAccessService ..> ReservationRepository : uses
    CardAccessService ..> UserRepository : uses
    CardAccessService ..> LocationService : uses
    CardAccessService ..> CardNumberGenerator : uses
    CardAccessService ..> AccessCodeGenerator : uses
    CardAccessService ..> AuthService : uses
    CardAccessService ..> RoomRepository : uses
    CardAccessService ..> FloorRepository : uses
    CardAccessService ..> CardPlace : returns
    CardPlace --> Room : names
    CardPlace --> Location : names
    CardAccessService ..> IssuedCard : returns
    CardAccessService ..> CardNotFoundException : throws
    CardAccessService ..> CardBlockedException : throws
    CardAccessService ..> CardAlreadyIssuedException : throws
    CardAccessService ..> MasterCardActiveException : throws
    CardAccessService ..> CardInactiveException : throws
    CardAccessService ..> LoginFailedException : throws
    CardAccessService ..> AccessDeniedException : throws
    CardAccessService ..> EntryRefusedException : throws
    AccessDeniedException <|-- EntryRefusedException
    IssuedCard --> MagneticCard : holds
    JdbcLocationRepository ..> Database : uses
    RoomService ..> RoomTypeTarget : supplies fixed summary data
    RoomController ..> RoomTypeTarget : displays
    RoomController ..> RoomSummary : displays
    RoomController ..> Floor : displays
    RoomController ..> RoomItem : displays
    RoomController ..> StockItem : uses
    RoomService ..> RoomSearchResult : returns
    RoomSearchResult ..> Room : contains
    FreeRoomController ..> RoomSearchResult : displays
    FreeRoomController ..> RoomType : displays
    RoomService ..> ReservationRepository : reads booking periods
    ReservationRepository ..> Reservation : saves and reads
    ReservationRepository ..> ClientReservation : reads
    ReservationRepository ..> ReservationSummary : reads
    JdbcReservationRepository ..|> ReservationRepository : implements
    JdbcReservationRepository ..> Database : uses
    RoomService ..> RoomRepository : uses
    RoomService ..> ItemRepository : uses
    RoomService ..> RoomItem : returns
    RoomRepository ..> Room : stores
    RoomRepository ..> RoomItem : stores
    JdbcRoomRepository ..|> RoomRepository : implements
    JdbcRoomRepository ..> Database : uses
    JdbcRoomTypeRepository ..|> RoomTypeRepository : implements
    JdbcRoomTypeRepository ..> Database : uses
    JdbcItemRepository ..|> ItemRepository : implements
    JdbcItemRepository ..> Database : uses
    ItemRepository ..> StockItem : stores
    ItemRepository ..> StockMovement : stores
    StockService ..> ItemRepository : uses
    Database ..> AppConfig : uses
    AuthService ..> LoginFailedException : throws
    StaffService ..> UsernameTakenException : throws
    StaffService ..> StaffNotFoundException : throws
    StaffService ..> StaffInUseException : throws
    StaffService ..> AccessDeniedException : throws
    LocationService ..> FloorNotFoundException : throws
    LocationService ..> AccessDeniedException : throws
    LocationService ..> LocationNotFoundException : throws
    LocationService ..> LocationNameTakenException : throws
    LocationService ..> LocationInUseException : throws
    RoomService ..> AccessDeniedException : throws
    RoomService ..> RoomInUseException : throws
    RoomService ..> RoomItemInUseException : throws
    StockService ..> AccessDeniedException : throws
    StockService ..> StockItemNameTakenException : throws
    StockService ..> StockItemNotFoundException : throws
    StockService ..> StockImportNotFoundException : throws
    StockService ..> DuplicateItemException : catches
    RoomRepository ..> DuplicateRoomException : throws
    RoomRepository ..> RoomLimitExceededException : throws
    ReservationRepository ..> RoomNotAvailableException : throws
    JdbcItemRepository ..> DuplicateItemException : throws
    ItemRepository ..> NotEnoughStockException : throws
    StockService ..> NotEnoughStockException : catches

    HotelFacade ..> Permission : uses
    StaffService ..> Permission : uses
    HotelFacade ..> ExtraPriceService : uses
    ExtraPriceController ..> HotelFacade : uses
    CardPlacesController ..> HotelFacade : uses
    CardPlacesController ..> CardEntry : shows
    HotelFacade ..> CardQueryService : uses
    CardQueryService ..> CardAccessService : uses
    CardQueryService ..> CardRepository : uses
    CardQueryService ..> RoomRepository : uses
    CardQueryService ..> LocationRepository : uses
    CardQueryService ..> CardEntry : returns
    CardEntry --> CardType
    CardQueryService ..> CardSummary : returns
    CardSummary --> CardType
    CardSummary --> CardState
    MagneticCard ..> CardState : gives
    CardListController ..> HotelFacade : uses
    CardListController ..> CardSummary : shows
    CardListController ..> ScreenLoader : opens card-places.fxml
    CardListController ..> CardPlacesController : showCard on double click
    RoomPassesController ..> HotelFacade : uses
    RoomPassesController ..> CardEntry : shows
    CardQueryService ..> RoomNotFoundException : throws
    ExtraPriceService ..> ExtraPriceRepository : reads and updates
    ExtraPriceService ..> Permission : checks manager
    ExtraPriceService ..> PriceRules : validates
    RoomService ..> PriceRules : validates
    JdbcExtraPriceRepository ..|> ExtraPriceRepository
    JdbcExtraPriceRepository ..> Database : connects
    ExtraPriceRepository ..> ExtraService : returns
    ExtraService --> ExtraType : classifies
    Main ..> ExtraPriceService : creates
    Main ..> JdbcExtraPriceRepository : creates
    Main ..> RoomServiceRequestService : creates
    Main ..> JdbcRoomServiceRequestRepository : creates
    MainController ..> RoomServiceController : opens
    RoomServiceController ..> HotelFacade : uses
    HotelFacade ..> RoomServiceRequestService : uses
    RoomServiceRequestService ..> RoomServiceRequestRepository : saves
    RoomServiceRequestService ..> Permission : checks reception
    RoomServiceRequestService ..> RoomNotOccupiedException : throws
    JdbcRoomServiceRequestRepository ..|> RoomServiceRequestRepository
    JdbcRoomServiceRequestRepository ..> Database : connects
    RoomServiceRequestRepository ..> RoomServiceRequest : returns
    RoomServiceRequest --> RoomServiceType : classifies
    RoomService ..> Permission : uses
    LocationService ..> Permission : uses
    StockService ..> Permission : uses
    ClientService ..> Permission : uses
    FeedbackService ..> Permission : checks REGISTER_FEEDBACK
    FeedbackService ..> FeedbackRepository : saves and lists
    FeedbackService ..> Permission : checks VIEW_FEEDBACK
    JdbcFeedbackRepository ..|> FeedbackRepository
    JdbcFeedbackRepository ..> Database : connects
    FeedbackRepository ..> Feedback : returns
    Feedback --> FeedbackType : has
    Main ..> FeedbackService : creates
    Main ..> JdbcFeedbackRepository : creates
    MainController ..> FeedbackController : opens feedback.fxml
    MainController ..> StockImportController : opens stock-import.fxml
    MainController ..> StockImportReportController : opens stock-imports.fxml
    MainController ..> FeedbackListController : opens suggestions.fxml and complaints.fxml
    FeedbackListController ..> FeedbackController : uses reservationText and converter
    FeedbackListController ..> MessageStyle : uses markSuccess
    FeedbackService ..> CardInactiveException : throws
    ClientMainController ..> FeedbackListController : opens reservation-feedback.fxml
    Permission ..> Role : uses

    %% ==========================================
    %% DEPENDENCIES (Start-up)
    %% ==========================================
    Main ..> AppConfig : uses
    Main ..> HotelApp : starts
    ReservationService ..> ReservationRepository : saves and reads
    ReservationService ..> RoomService : checks free nights
    ReservationService ..> RoomTypeRepository : reads base price
    ReservationService ..> Permission : uses
    ReservationService ..> AccessDeniedException : throws
    ReservationService ..> ReservationNotFoundException : throws
    ReservationService ..> RoomNotAvailableException : throws
    ReservationService ..> ReservationQuote : returns
    ReservationService ..> ClientReservation : returns
    ReservationService ..> ReservationSummary : returns
    ReservationController ..> ClientReservation : displays
    ReservationsController ..> ReservationSummary : displays
    ReservationController ..> ReservationQuote : displays
    Main ..> ReservationService : creates
    Main ..> Database : creates
    Main ..> JdbcUserRepository : creates
    Main ..> JdbcFloorRepository : creates
    Main ..> JdbcLocationRepository : creates
    Main ..> JdbcReservationRepository : creates
    Main ..> JdbcRoomRepository : creates
    Main ..> AuthService : creates
    Main ..> StaffService : creates
    Main ..> JdbcRoomTypeRepository : creates
    Main ..> JdbcItemRepository : creates
    Main ..> LocationService : creates
    Main ..> RoomService : creates
    Main ..> StockService : creates
    Main ..> JdbcClientRepository : creates
    Main ..> ClientService : creates
    Main ..> HotelFacade : creates
    HotelApp ..> ScreenLoader : uses
    LoginController ..> ScreenLoader : opens main window
    LoginController ..> ScreenLoader : opens card-login.fxml
    CardLoginController ..> ScreenLoader : opens client-main.fxml or login.fxml
    ClientMainController ..> ScreenLoader : opens my-card.fxml, reservation-feedback.fxml, login.fxml on Sair
    ClientMainController ..> MyCardController : opens my-card.fxml
    ClientMainController ..> MainController : uses markSelected
    CardLoginController ..> HotelApp : sets currentCard
    ClientMainController ..> HotelApp : reads and clears currentCard
    MyCardController ..> HotelApp : reads currentCard
    FeedbackListController ..> HotelApp : reads currentCard
    MainController ..> ScreenLoader : opens login on logout or without session
    StaffController ..> MessageStyle : colours the message
    PriceController ..> MessageStyle : colours the message
    ReservationsController ..> CardCopy : adds the button Copiar
    MasterCardController ..> CardCopy : adds the button Copiar
    FloorController ..> MessageStyle : colours the message
    ScreenLoader ..> HotelFacade : gives to controllers

    %% ==========================================
    %% NOTE
    %% ==========================================
    note for HotelFacade "The business layer does not use JavaFX."
    note for FeedbackService "client may be null (anonymous feedback). Reception links only a complaint to a reservation (H4Y-192). The client card links both types (H4Y-216)."
    note for CardAccessRecord "Each record has a Room OR a Location, never both."
    note for ReservationService "addLocation and removeLocation accept only locations with guestCardAccess = true and requiresReservation = true. Allowed only before check-in."
    note for CardAccessService "Master card opens every room and every zone.<br/>Client card opens only its own room and zones with guestCardAccess = true. If requiresReservation = true, only zones included in its reservation.<br/>A blocked or inactive card opens nothing.<br/>Receptionist card opens only zones on floors 0 and 1 and no guest room.<br/>Restaurant staff card opens only the kitchen and the restaurant and no guest room.<br/>A staff card never opens a guest room. Only the master card does."
    note for MagneticCard "A card belongs to a Reservation OR a staff User, never both."
    note for StockService "importStock accepts all items from a valid Order XML or JSON file (H4Y-195).<br/>The file name gives StockFileFormat. The reader of that format uses OrderLineValidator to give the same StockFileLine rows (H4Y-84, Q-59, H4Y-195).<br/>Item lookup checks supplier_item_links by (supplierPartyId, supplierItemCode) first, then item name without case (v25, H4Y-195).<br/>Create missing catalogue items, save missing supplier links, add stock and ENTRY movements. A known item keeps its unit.<br/>A bad item refuses the whole file (H4Y-125, H4Y-126, H4Y-195).<br/>Save or undo items, links, import, movements and balances together (RF-28, Q-10, Q-38).<br/>prepareImport reads and checks the file and saves nothing (preview, UC-15). confirmImport checks again and saves the reviewed items; importStock = prepareImport then confirmImport.<br/>prepareImport, confirmImport, importStock, listImports and getImport need IMPORT_STOCK (receptionist and manager, RF-28).<br/>createItem, editItem and listItems need MANAGE_STOCK (manager only). A new item starts with stock 0. editItem keeps the stock (RF-28, RF-29, Q-38)."
    note for RoomService "MANAGE_ROOMS allows a manager to save a room.<br/>Constants enforce floors 2 and 3 with 10 rooms each, as stated in the course statement.<br/>Only the repository checks the room count, inside its save transaction.<br/>Q-01 targets 7/10/3 appear in the summary but are not enforced."
```

## H4Y-103 extra prices (RF-07, RF-09)

`ExtraPriceService` owns extra price rules. It replaces the planned `RoomService.setExtraPrice`.
`HotelFacade` receives this service as its eighth constructor parameter. `Main` wires the JDBC repository.
Only `Permission.MANAGE_EXTRA_PRICES` allows `listPrices` and `setPrice`; only the manager has it.
`ExtraService.price` is a fixed price per night. It is null until set. Zero is allowed.
SQL v14 adds nine initial items to `extra_prices`. The first four are ROOM_EXTRA:
sea view, mountain view, drinks and laundry. The other five are PAID_SERVICE:
food, cultural events, private pools, spa and conference rooms.
Amounts follow the base price rule: 0.00 to 999999.99 with at most two decimals.
`PriceRules.parse` accepts at most 12 characters after trimming, with a comma or a point. It rejects scientific notation and grouping marks.
RoomService.parsePrice delegates to it. Both price services use PriceRules.normalize for the same amount limits.
An invalid value, missing selection or unknown id does not update the catalogue.
H4Y-104 implements `ExtraPriceController` and `extra-prices.fxml`. MainController opens it with
`onExtraPricesClicked`. Its menu button checks MANAGE_EXTRA_PRICES.
The table shows the nine entries and their price per night; null shows as "Por definir".
The manager enters a price in an empty field. Saving uses HotelFacade.parsePrice and setExtraPrice.
The controller clears the field after saving and owns the success text. Errors come from the services.
A refresh failure after a successful save gives an explicit warning that the price was saved.
Access rules stay in ExtraPriceService; shared amount rules stay in PriceRules.

Created by: antonioprmartinho. Updated by: pedrocostaisep. AI use: Claude Code, claude-sonnet-5-5, 2026-10-16; doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-17; doc-updater, Claude Code (claude-haiku-5-5), 2026-10-17; doc-updater, Claude Code (claude-haiku-5-5), 2026-10-19; PR-20 import decision review by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; merge-conflict resolution by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; doc-updater, Claude Code (claude-opus-5-5), 2026-10-23; H4Y-27 staff account update, Claude Code (claude-opus-5-5), 2026-10-23; H4Y-28 floors view by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; first-manager removal by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; Floor record note by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; H4Y-28 zone merge by doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-26; H4Y-60 role permission rule, Claude Code (claude-opus-5-5), 2026-10-27; PR #33 review change, Claude Code (claude-opus-5-5), 2026-10-27; merge with main by Claude Code (claude-opus-5-5), 2026-10-27; H4Y-28 floors permission by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-27; H4Y-25 merge with latest main, OpenAI Codex (GPT-6), 2026-10-28; H4Y-25 review corrections, OpenAI Codex (gpt-6.1-sol), 2026-10-29; statement room constants review, OpenAI Codex (gpt-6.1-sol), 2026-10-29; room read permission and JDBC review, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-28 floors permission by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-27; H4Y-26 base price by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-26 review fix by pr-fixer, Claude Code (claude-opus-5-5), 2026-10-30; H4Y-25 room type integration, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-25 entity and room type integration review, OpenAI Codex (gpt-6.1-sol), 2026-10-30; prepare signature fix by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; review fixes by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-50 room list by doc-updater, Claude Code (claude-opus-5-5), 2026-10-29; H4Y-50 merge with main after H4Y-25 and H4Y-26 (room list) by Claude Code (claude-opus-5-5), 2026-10-30; Database.prepare with Object values by Claude Code (claude-opus-5-5), 2026-10-30; H4Y-61 role display name by main session, Claude Code (claude-opus-5-5), 2026-10-27; H4Y-61 main window header and no-session check by main session, Claude Code (claude-opus-5-5), 2026-10-27; H4Y-61 review fixes by main session, Claude Code (claude-opus-5-5), 2026-10-30; H4Y-50 merged rooms screen by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-50 room removal and clear by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-03; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-03; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-03; room-availability-implementation, OpenAI Codex (gpt-6.1-sol), 2026-11-03; merge with main after H4Y-72 by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-70 merge with main after H4Y-68 and H4Y-73 review by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-70 review fixes by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; H4Y-52 client CRUD (Q-54) by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-73 merge with main after H4Y-68 by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-73 v9 reservations and one-query search by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; H4Y-56 merge with H4Y-73 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-56 create reservation by Claude Code (claude-opus-5-5), 2026-11-06; PR #51 review fixes by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-73 merge with main after H4Y-52 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-56 merge with H4Y-73 after H4Y-52 by Claude Code (claude-opus-5-5), 2026-11-06; PR #51 review round 2 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-82 check-in and check-out by Claude Code (claude-opus-5-5), 2026-11-08; H4Y-82 PR #55 review fixes by Claude Code (claude-opus-5-5), 2026-11-08; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09 (sync with 6faf8f8); rename by general-purpose agent, Claude Code (claude-haiku-5-5), 2026-11-09; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09.; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-06; merge with main after H4Y-82 by Claude Code (claude-opus-5-5), 2026-11-09; screen rename to "Reservar quarto" by Claude Code (claude-opus-5-5), 2026-11-09; H4Y-85 edit staff account by Claude Code (claude-opus-5-5), 2026-11-09; H4Y-85 rebase on main after H4Y-82 and review fixes by Claude Code (claude-opus-5-5), 2026-11-10; H4Y-85 rebase on main after H4Y-80 and H4Y-81 by Claude Code (claude-opus-5-5), 2026-11-11; H4Y-57 delete reservation by Claude Code (claude-opus-5-5), 2026-11-12; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; Created by: antonioprmartinho. Updated by: antonioprmartinho. AI use: Claude Code, claude-sonnet-5-5, 2026-10-16; doc-updater, Claude Code (claude-sonnet-5-5), 2026-11-13; pr-fixer merge by Claude Code (claude-sonnet-5-5), 2026-11-13; docs, Claude Code (claude-haiku-5-5), 2026-11-13; docs, Claude Code (claude-haiku-5-5), 2026-11-17; H4Y-94 access rule by zone, Claude Code (claude-opus-5-5), 2026-11-18; H4Y-90 stock entry by Claude Code (claude-opus-5-5), 2026-11-16; H4Y-90 PR #65 review fixes by Claude Code (claude-opus-5-5), 2026-11-17; merge of main into H4Y-90 by Claude Code (claude-opus-5-5), 2026-11-19; H4Y-90 PR #65 second review fixes by Claude Code (claude-opus-5-5), 2026-11-19; H4Y-90 merge of main (H4Y-93) by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-89 find staff account by Claude Code (claude-opus-5-5), 2026-11-17; H4Y-89 review changes by Claude Code (claude-opus-5-5), 2026-11-19; H4Y-89 merge with main after H4Y-93 by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-89 merge with main after H4Y-90 by Claude Code (claude-opus-5-5), 2026-11-20; Created by: antonioprmartinho. Updated by: BorjaTiago. AI use: Claude Code, claude-sonnet-5-5, 2026-10-16; H4Y-92 restaurant and pool in a reservation, Claude Code (claude-opus-5-5), 2026-11-18; merge with main for H4Y-92 by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-92 zone id after review by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-92 review by antonioprmartinho by Claude Code (claude-opus-5-5), 2026-11-20; tdd-guide, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-132 card access service by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-133 card login by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-122 card screens by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-135 room rule by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-136 reserved zones by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-137 restricted places by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-152 master card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-150 passages by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-153 master card block by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-122 into H4Y-154 by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-154 new master card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-154 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-155 places of a card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-156 passes of a room by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-156 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-134 card at the check-in by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-151 card at the check-out by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-151 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-133 card login by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24.; H4Y-134 card at the check-in by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24.; H4Y-106 stock use and exit by Claude Code (claude-opus-5-5), 2026-11-22. Reviewed by: pending.
## H4Y-110 room service request (RF-15, Q-33)

The receptionist registers a room service request for a room with check-in. Staff need a manager master card to enter guest rooms (Q-08).
`RoomServiceType` holds the name of a request option from `extra_prices`. The request form lists the three initial options (Q-33) and any `ROOM_SERVICE` entries. The manager adds these entries in **Preços extra**, with a price per request.
`Permission.REGISTER_ROOM_SERVICE` allows the receptionist and the manager. The manager may use every function (H4Y-23 AC-1), so only restaurant staff and a user without login get "Não tem permissão para registar pedidos de serviço de quarto." (AC-4).
`RoomServiceRequestService.register(roomNumber, type, actor)` checks the permission first. Then it checks the room number and requires a service. Invalid data saves nothing.
`RoomServiceRequestRepository.save(roomNumber, type)` returns empty when the room has no reservation in the state CHECKED_IN. The service then throws `RoomNotOccupiedException` ("O quarto 202 não está ocupado. Só um quarto com check-in pode pedir serviço de quarto.", AC-2).
`JdbcRoomServiceRequestRepository.save` reads the `extra_prices` row and checks that the service is available for requests. One `INSERT ... OUTPUT ... SELECT TOP (1)` adds the request only for a `checked_in` reservation. `unit_price` copies the catalogue price and `used_at` records the request time. The request stays outside the nightly reservation price.
This service replaces the planned `ReservationService.addExtra` for RF-15. `addExtra` stays planned for the extras of a reservation (RF-07, RF-09).
`HotelFacade` takes `RoomServiceRequestService` as its eleventh constructor parameter, after `CardQueryService`, and has `registerRoomService(roomNumber, type, actor)`.
The screen "Serviço de quarto" (`room-service.fxml`, `RoomServiceController`) has the field "Número do quarto", the list "Tipo de serviço" and the button "Registar pedido". The menu button shows only for `REGISTER_ROOM_SERVICE`. After the save, the static `confirmationText(request)` shows "Pedido registado: Comida para o quarto 202, em 24/11/2026 às 21:05." and the form is cleared. Every runtime error shows in the message label, as in `StockController`.

Created by: antonioprmartinho. Updated by: jmbcruz. AI use: Claude Code, claude-sonnet-5-5, 2026-10-16; doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-17; doc-updater, Claude Code (claude-haiku-5-5), 2026-10-17; doc-updater, Claude Code (claude-haiku-5-5), 2026-10-19; PR-20 import decision review by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; merge-conflict resolution by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; doc-updater, Claude Code (claude-opus-5-5), 2026-10-23; H4Y-27 staff account update, Claude Code (claude-opus-5-5), 2026-10-23; H4Y-28 floors view by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; first-manager removal by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; Floor record note by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; H4Y-28 zone merge by doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-26; H4Y-60 role permission rule, Claude Code (claude-opus-5-5), 2026-10-27; PR #33 review change, Claude Code (claude-opus-5-5), 2026-10-27; merge with main by Claude Code (claude-opus-5-5), 2026-10-27; H4Y-28 floors permission by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-27; H4Y-25 merge with latest main, OpenAI Codex (GPT-6), 2026-10-28; H4Y-25 review corrections, OpenAI Codex (gpt-6.1-sol), 2026-10-29; statement room constants review, OpenAI Codex (gpt-6.1-sol), 2026-10-29; room read permission and JDBC review, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-26 base price by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-26 review fix by pr-fixer, Claude Code (claude-opus-5-5), 2026-10-30; H4Y-25 room type integration, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-25 entity and room type integration review, OpenAI Codex (gpt-6.1-sol), 2026-10-30; prepare signature fix by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; review fixes by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-50 room list by doc-updater, Claude Code (claude-opus-5-5), 2026-10-29; H4Y-50 merge with main after H4Y-25 and H4Y-26 (room list) by Claude Code (claude-opus-5-5), 2026-10-30; Database.prepare with Object values by Claude Code (claude-opus-5-5), 2026-10-30; H4Y-61 role display name by main session, Claude Code (claude-opus-5-5), 2026-10-27; H4Y-61 main window header and no-session check by main session, Claude Code (claude-opus-5-5), 2026-10-27; H4Y-61 review fixes by main session, Claude Code (claude-opus-5-5), 2026-10-30; H4Y-50 merged rooms screen by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-50 room removal and clear by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-03; room-availability-implementation, OpenAI Codex (gpt-6.1-sol), 2026-11-03; merge with main after H4Y-72 by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-70 merge with main after H4Y-68 and H4Y-73 review by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-70 review fixes by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; H4Y-52 client CRUD (Q-54) by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-73 merge with main after H4Y-68 by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-73 v9 reservations and one-query search by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; H4Y-56 merge with H4Y-73 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-56 create reservation by Claude Code (claude-opus-5-5), 2026-11-06; PR #51 review fixes by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-73 merge with main after H4Y-52 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-56 merge with H4Y-73 after H4Y-52 by Claude Code (claude-opus-5-5), 2026-11-06; PR #51 review round 2 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-82 check-in and check-out by Claude Code (claude-opus-5-5), 2026-11-08; H4Y-82 PR #55 review fixes by Claude Code (claude-opus-5-5), 2026-11-08; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09 (sync with 6faf8f8); rename by general-purpose agent, Claude Code (claude-haiku-5-5), 2026-11-09; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09.; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-06; merge with main after H4Y-82 by Claude Code (claude-opus-5-5), 2026-11-09; screen rename to "Reservar quarto" by Claude Code (claude-opus-5-5), 2026-11-09; H4Y-85 edit staff account by Claude Code (claude-opus-5-5), 2026-11-09; H4Y-85 rebase on main after H4Y-82 and review fixes by Claude Code (claude-opus-5-5), 2026-11-10; H4Y-85 rebase on main after H4Y-80 and H4Y-81 by Claude Code (claude-opus-5-5), 2026-11-11; H4Y-57 delete reservation by Claude Code (claude-opus-5-5), 2026-11-12; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; Created by: antonioprmartinho. Updated by: antonioprmartinho. AI use: Claude Code, claude-sonnet-5-5, 2026-10-16; doc-updater, Claude Code (claude-sonnet-5-5), 2026-11-13; pr-fixer merge by Claude Code (claude-sonnet-5-5), 2026-11-13; docs, Claude Code (claude-haiku-5-5), 2026-11-13; docs, Claude Code (claude-haiku-5-5), 2026-11-17; H4Y-94 access rule by zone, Claude Code (claude-opus-5-5), 2026-11-18; H4Y-90 stock entry by Claude Code (claude-opus-5-5), 2026-11-16; H4Y-90 PR #65 review fixes by Claude Code (claude-opus-5-5), 2026-11-17; merge of main into H4Y-90 by Claude Code (claude-opus-5-5), 2026-11-19; H4Y-90 PR #65 second review fixes by Claude Code (claude-opus-5-5), 2026-11-19; H4Y-90 merge of main (H4Y-93) by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-89 find staff account by Claude Code (claude-opus-5-5), 2026-11-17; H4Y-89 review changes by Claude Code (claude-opus-5-5), 2026-11-19; H4Y-89 merge with main after H4Y-93 by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-89 merge with main after H4Y-90 by Claude Code (claude-opus-5-5), 2026-11-20; Created by: antonioprmartinho. Updated by: lukassperandio. AI use: Claude Code, claude-sonnet-5-5, 2026-10-16; H4Y-92 restaurant and pool in a reservation, Claude Code (claude-opus-5-5), 2026-11-18; merge with main for H4Y-92 by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-92 zone id after review by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-92 review by antonioprmartinho by Claude Code (claude-opus-5-5), 2026-11-20; tdd-guide, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-132 card access service by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-133 card login by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-122 card screens by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-135 room rule by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-136 reserved zones by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-137 restricted places by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-152 master card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-150 passages by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-153 master card block by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-122 into H4Y-154 by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-154 new master card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-154 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-155 places of a card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-156 passes of a room by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-156 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-134 card at the check-in by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-151 card at the check-out by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-151 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-133 card login by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24.; H4Y-134 card at the check-in by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24.; H4Y-106 stock use and exit by Claude Code (claude-opus-5-5), 2026-11-22; H4Y-110 room service request by Claude Code (claude-opus-5-5), 2026-11-24; merge with main after H4Y-106 by Claude Code (claude-opus-5-5), 2026-11-25; H4Y-111 suggestion and complaint by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-111 merge of main by Claude Code (claude-opus-5-5), 2026-11-27; PR #90 merge of main, GitHub Copilot (claude-opus-5.5), 2026-11-27; H4Y-125 and H4Y-126 XML and JSON supplier import by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-127 to H4Y-129 import screens and report by Claude Code (claude-opus-5-5), 2026-11-29; H4Y-179 prod database on SQL Server 2016 by Claude Code (claude-opus-5-5), 2026-11-29; PR #97 review fixes (preview file check, catalogue unit), Claude Code (claude-opus-5-5), 2026-11-29; H4Y-187 menu mark and style, Claude Code (claude-opus-5-5), 2026-11-29; H4Y-187 screen flow fixes and MessageStyle, Claude Code (claude-opus-5-5), 2026-11-30; PR #99 merge conflict resolution, GitHub Copilot (Auto), 2026-12-09; H4Y-190 room items change the stock (Q-58), Claude Code (claude-opus-5-5), 2026-12-06; cherry-pick onto main, Claude Code (claude-opus-5-5), 2026-12-10; PR #100 review fixes (H4Y-190), Claude Code (claude-opus-5-5), 2026-12-10; H4Y-192 complaint linked to a reservation by Claude Code (claude-opus-5-5), 2026-12-09; H4Y-192 merge with main by Claude Code (claude-opus-5-5), 2026-12-10; H4Y-194 copy helper and PR review fixes by implementer, Claude Code (claude-sonnet-5-5), 2026-12-10; H4Y-194 footer fix (PR #101 review) by Claude Code (claude-opus-5-5), 2026-12-11.; H4Y-131 manager list of suggestions and complaints by Claude Code (claude-opus-5-5), 2026-11-27; PR #93 merge-conflict resolution by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-193 merge of the H4Y-131 manager list by Claude Code (claude-opus-5-5), 2026-12-09; H4Y-193 complaints and suggestions pages by Claude Code (claude-opus-5-5), 2026-12-09; H4Y-193 merge with main by Claude Code (claude-opus-5-5), 2026-12-10.; H4Y-193 PR #104 review fix (MainController and FeedbackListController members) by GitHub Copilot (Claude Sonnet 5.5), 2026-12-11.; H4Y-193 merge with main after H4Y-191 and H4Y-194 by GitHub Copilot (Claude Sonnet 5.5), 2026-12-11; docs, Copilot (gemini-4-neon), 2026-12-14; H4Y-202 list of all cards by Claude Code (claude-opus-5-5), 2026-12-13; H4Y-202 one query for the list of cards (PR #107 review) by Claude Code (claude-opus-5-5), 2026-12-15; H4Y-202 empty list text by type (PR #107 review) by Claude Code (claude-opus-5-5), 2026-12-16; H4Y-202 load error and onCardsClicked (PR #107 review) by Claude Code (claude-opus-5-5), 2026-12-17; merge with main after H4Y-195 by Claude Code (claude-opus-5-5), 2026-12-17; H4Y-203 import filter by supplier, Claude Code (claude-opus-5-5), 2026-12-17; merge with main after H4Y-202 by Claude Code (claude-opus-5-5), 2026-12-18; merge with main after H4Y-200 by Claude Code (claude-opus-5-5), 2026-12-18; H4Y-203 party id in the supplier column, Claude Code (claude-opus-5-5), 2026-12-18; H4Y-201 client side menu by Claude Code (claude-opus-5-5), 2026-12-16; merge-conflict resolution of PR #110 with main, Claude Code (claude-opus-5-5), 2026-12-17; PR #110 review fixes (pass order, zone reads, pass table height), Claude Code (claude-opus-5-5), 2026-12-18; PR #110 minor review fixes (new pass row, unsaved card, screen names), Claude Code (claude-opus-5-5), 2026-12-18; merge of main after H4Y-202 (PR #107), H4Y-200 (PR #108) and H4Y-203 (PR #111) into PR #110, Claude Code (claude-opus-5-5), 2026-12-18; H4Y-218 readable card access code by Claude Code (claude-opus-5-5), 2026-12-20; H4Y-218 master code hidden (PR #113 review) by Claude Code (claude-opus-5-5), 2026-12-29; H4Y-212 room free after check-out (Q-68), Claude Code (claude-opus-5-5), 2026-12-21; merge with main after H4Y-212 (PR #114) by Claude Code (claude-opus-5-5), 2026-12-30; H4Y-216 client records feedback of the reservation by Claude Code (claude-opus-5-6), 2026-12-30. Reviewed by: pending.
