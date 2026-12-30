# UML - Class Guide

This file explains each class in the class diagram. Use it to defend the design. Diagram: [class-diagram.md](class-diagram.md). Classes: [classes.md](classes.md). Requirements: [traceability.md](traceability.md).

## Main ideas (read first)

1. One class per domain concept. `Room`, `Reservation` and `MagneticCard` each match one real thing in the hotel.
2. The business layer never uses JavaFX. Controllers call `HotelFacade`. Services and domain classes have no GUI code (RNF-07).
3. `ReservationPriceService.quote()` reads the room price, dates and saved extra charges. `ReservationPrice.total()` multiplies the nightly price by the stay length.
4. `ReservationExtra` keeps the price at that time (`unitPrice`). A later price change does not change old bills.
5. A card belongs to a reservation OR a staff user, never both. A card entry log has a room OR a location, never both.
6. Rules live in services. Data lives in domain classes.

## Layers

Interface (JavaFX controllers) calls Business (`HotelFacade`, then services). Services use Domain classes, Enums and the repository interfaces in Data. Calls go one way only.

## Interface

Each controller handles one screen group. Each controller calls only `HotelFacade`. JavaFX stays here (RNF-06, RNF-07).

### LoginController
- **What:** Login screen. Calls `login`.
- **Why:** RF-01. Staff log in with user name and password.
- **Why this way:** The screen only reads input and shows the result.
- **Other option:** Check the password in the controller. Not done: the GUI would hold security code.

### MainController
- **What:** Main window after login. Top: "Olá, <name> (<role>)" and Logout. The role name comes from `Role.displayName()`. Left: menu with the functions of the user. Centre: the open function. Logout clears `HotelApp.currentUser` and opens the login screen (`openLogin()`). The menu has only the "Reservas" list button for reservations. The "Reservar quarto" screen opens only from "+ Reservar quarto" in that list. Without a logged-in user, no button shows and the window opens the login screen (H4Y-23 AC-3, H4Y-61). The stock button shows only when `canUse(actor, MANAGE_STOCK)` allows it (H4Y-51). Each menu button opens its screen with `openScreen()`. It marks the button of the open screen with the style class `selected`, so the user sees where they are (H4Y-187, RNF-04).
- **Why:** RNF-06, RNF-07. Each user finds the functions of the role in one place.
- **Why this way:** The menu asks `HotelFacade.canUse(actor, permission)` which buttons to show. The screen has no role check of its own.
- **Other option:** A `Session` or `PermissionPolicy` class for the menu. Not done: the facade already holds the rules, and the extra class adds no value now.

### HotelApp
- **What:** The JavaFX application. It opens the login screen. It keeps the facade and the logged-in user. Without a logged-in user, the main window does not open (H4Y-24).
- **Why:** RNF-06. JavaFX needs one `Application` class.
- **Why this way:** `Main` sets the facade first. If the start failed, `HotelApp` shows the error in a popup.
- **Other option:** Let each screen read the settings. Not done: the screens would know the database.

### MessageStyle
- **What:** Gives a screen message the colour of its kind: red for an error (`message`), green for a success (`message-success`). StaffController and PriceController use it (H4Y-187).
- **Why:** RNF-04. Before, "Conta criada." and "Preço guardado." showed in red, like an error.
- **Why this way:** One small static method that works on the list of style classes, so a unit test can check it without JavaFX.
- **Other option:** Change every controller to one shared base class. Not done: too large a change before the delivery.

### ScreenLoader
- **What:** Opens a screen from an FXML file. It gives the `HotelFacade` to the controller.
- **Why:** RNF-06, RNF-07. All controllers get the facade in one way.
- **Why this way:** One class does the loading. A controller never creates services. The loader applies `style.css`, so each screen gets the same style from one place. A new FXML file needs no stylesheet line.
- **Other option:** Each screen loads its own FXML. Not done: the same code many times.

### RoomController
- **What:** The "Quartos" screen. A table with number, floor (number and description, for example "3 - Quartos"), type and base price per night, and a type filter ("Todos" shows all rooms). The registration form, the edit form and the room summary show only for the manager. The manager selects a row, the form fills, the manager changes number, floor or type and clicks "Guardar alterações". The screen asks for a confirmation, then calls `HotelFacade.editRoom`. The floor box is a `ComboBox<Floor>`. The manager selects a row and clicks "Remover quarto". The screen asks for a confirmation, then calls `HotelFacade.removeRoom`. "Limpar" empties the form, clears the table selection and clears the message. Layout, top to bottom: title, type filter, summary, table, form with the "Registar quarto" and "Guardar alterações" buttons, the "Remover quarto" and "Limpar" buttons, message. The "Itens do quarto" section shows for MANAGE_ROOMS only. Its table shows item and quantity. "Guardar item" adds an item or changes its quantity. "Remover item" asks for a confirmation (H4Y-91). Also room search, room save, room edit, room remove and form clear.
- **Why:** RF-04, RF-05, RF-06, RF-08 (H4Y-50). The receptionist tells the client which rooms exist and what they cost. The manager registers and edits rooms. The edit of number, floor and type is a user decision of 2026-10-30. It is not in the course statement.
- **Why this way:** One screen for one concept, the rooms. The form is hidden by permission: `canUse(actor, Permission.MANAGE_ROOMS)` decides if it shows. Floors 2 and 3 have the same description, so the floor shows the number too, and the manager can tell them apart. The table uses `listRoomSummaries`, which checks `LIST_ROOMS`. For the manager only, the screen also calls `listRooms` for the summary, which always counts all rooms. The controller only shows data. A type with no base price shows "—". An empty list shows "Não há quartos."
- **Other option:** Two screens, one for the list and one for the form. Not done: both show the same rooms, and the form is hidden by permission anyway.
- **Registration summary:** H4Y-64 requires counts by floor and type. The floor choices come from `HotelFacade.listFloors(actor)`, kept to the floors in `HotelFacade.roomFloorLimits()`. The denominators come from `roomFloorLimits()`. The screen counts the loaded rooms for display. It does not choose room floors or enforce limits. `roomTypeTargets()` supplies the stored names, plural labels and provisional 7/10/3 targets from one immutable constant in RoomService. The summary shows `Individuais x/7 · Duplos y/10 · Familiares z/3`. These targets are not enforced.
- **Other option:** One controller per action. Not done: more files for little gain.

### PriceController
- **What:** Show the room types with capacity and base price. Set the base price of the selected type with the price field and "Guardar" (H4Y-26).
- **Why:** RF-06. The manager sets one price for each room type.
- **Why this way:** Own screen with `prices.fxml`. One controller class cannot serve two FXML files with different fields, so `RoomController` cannot hold this screen. The controller has no price rule: `HotelFacade.parsePrice` and `setBasePrice` refuse a bad price and the screen shows the message (RNF-07).
- **Other option:** Put the prices in `RoomController`. Not done: `rooms.fxml` has other fields, and the price fields would be null on that screen.

### ClientController
- **What:** Client search, registration, edit and removal on one screen (H4Y-52).
- **Why:** RF-10.
- **Why this way:** A client has its own use case and screen. `client.fxml` follows `rooms.fxml`: a search box and the client table, and the form beside the table. A click on a row fills the form. The buttons are Registar, Guardar alterações, Remover (asks for a confirmation) and Limpar. The document type and the nationality use a `ComboBox` (the countries come from `Locale.getISOCountries()`, with the Portuguese name), and the birth date uses a `DatePicker` (dd/mm/aaaa). The client screen is tab "1. Cliente" of "Reservar quarto" (`client.fxml`), not a menu item. The search has a `ComboBox` with "Documento", "Nome" and "Telefone" (default "Documento"), and the text is searched in the chosen field. "Continuar com este cliente" gives the selected client to `ReservationController` through `setOnClientChosen`. Error messages come from the service. The controller marks in red (`field-error`) the field that the message names, and each label is linked to its field (`labelFor`).
- **Other option:** Put it in `ReservationController`. Not done: client work is not reservation work.

### ReservationController
- **What:** Create, cancel and delete a reservation. Add and remove an extra. Add and remove a zone (pool, restaurant).
- **Why:** RF-11, RF-12, RF-15, RF-18, RF-22.
- **Why this way:** Reception works on reservations here.
- **Tabs:** Tab "1. Cliente" includes `client.fxml` (`ClientController`). Tab "2. Quarto" includes `free-rooms.fxml` (`FreeRoomController`). Tab "3. Confirmar" shows the price summary, the total, "Confirmar reserva" and the client reservations. Tabs 2 and 3 open after a choice. The parent gives callbacks to the child controllers, so no static field keeps the choice. If the quote throws, the room tab shows the message.
- **Other option:** Put the delete button in the manager screen only. Not done: the role check is in the service, not the screen.

### FloorController
- **What:** Show the floors and their zones. Create, save and remove a zone with the form below the zone table (H4Y-28).
- **Why:** RF-03.
- **Why this way:** One screen for floors and zones. There is no `LocationController` for zone CRUD. The controller has no rules.
- **Other option:** A separate zone screen. Not done: the zones belong to the floor the manager is looking at.

### ReservationsController
- **What:** The main screen "Reservas" (H4Y-81). It lists the active reservations (RESERVED and CHECKED_IN) with the client, document, room, dates and state. It has the check-in and check-out buttons and the "+ Reservar quarto" button.
- **Why:** RF-11, RF-13, RF-14. The reception works from one list of the stays.
- **Why this way:** The static `canCheckIn` and `canCheckOut` decide which button is on for the chosen row. `statusText` gives the state in Portuguese. The static `filter` does the search and the quick filters. `ReservationsControllerTest` tests these static methods.
- **Other option:** A separate check-in and check-out screen (the H4Y-82 version). Not done: the reception needs the list and the buttons together.
- **Now (H4Y-81):** The file `reservations-list.fxml` replaces the H4Y-82 screen. The search matches the client name or the document, without case. The quick filters are "Todas ativas", "Chegam hoje" (reserved and starting today) and "Hospedados" (checked in). They are the nested enum `QuickFilter`, shown as radio buttons in one ToggleGroup, so one filter is always on. The room and the dates sort by value, and the dates show as dd/MM/yyyy (nested `DateCell`). The success message shows only if the list loads again. After each action the list loads again, so a checked-out stay leaves the list. "+ Reservar quarto" opens `reservations.fxml` in the same area. The return to the list after a save comes with PR #53 (H4Y-81 AC-9). The list button "Reservas" in the menu opens this screen. For a user with MANAGE_RESERVATIONS, it is the default screen after login.
### StaffController
- **What:** Create, edit, remove staff. Remove is refused if the account has records. List users. Now (H4Y-27) the screen creates accounts (name, username, password and type) and shows the list of staff accounts. It shows the service message on a refusal. The list loads when the screen opens and after each new account. The type of account shows `Role.displayName()` (H4Y-61). Now (H4Y-88) the manager selects an account and clicks "Remover conta", then confirms. The screen calls `HotelFacade.removeStaff` and shows the service message on a refusal. Above the list, a "Nome de utilizador" field and a "Consultar" button find one account (H4Y-89). The screen shows its name, username and type of account, or the service message in red. The result clears after a save, a remove or "Limpar". A receptionist who opens the screen sees "Só o gestor pode consultar contas." in red and an empty table. This is intended: only the manager can list accounts.
- **Why:** RF-26, RNF-01.
- **Why this way:** Staff admin is a manager task.
- **Other option:** Put it in `LoginController`. Not done: login and admin are different tasks.

### CardController
- **What:** Issue a card. Issue and block the master card. Show card places and room passes.
- **Why:** RF-16, RF-20, RF-21, RF-23, RF-30.
- **Why this way:** One screen group for cards and card reports.
- **Other option:** Separate report screens. Not done: few reports, one controller is enough.

### StockImportController and StockImportReportController
- **What:** Load a supplier file, XML or JSON ("Importar stock"): choose the file, read it, see the preview of the items, then confirm or cancel. See the saved import reports ("Relatórios de importação").
- **Why:** RF-28, UC-15 (preview with confirm and cancel, teacher feedback of 2026-10-30), H4Y-127 to H4Y-129.
- **Why this way:** Separate screens, because the receptionist may import (`IMPORT_STOCK`) but may not open the stock catalogue (`MANAGE_STOCK`). The controllers have no reading rule: the service reads, checks and saves. The preview is valid only for the file that it was read from: a new file choice drops it (`previewToConfirm`).
- **Other option:** A button on the stock screen. Not done: the receptionist cannot open that screen.
- **Supplier filter (H4Y-203):** The report screen has a choice box (`supplierChoice`) with "Todos" first, then each supplier with imports, by name (G18). The service filters by `StockImport.getSupplierKey()`: the `PartyIdentifier` of the file, because two suppliers can have the same name (G2). An import saved before v27 has no party id, so its key is the supplier name. When two suppliers have the same name, the box shows the party id after the name, for example "ProductHero (11PT920)", so the user can tell them apart. The "Fornecedor" column of the list uses the same rule (`supplierText`), so with "Todos" two imports of suppliers with the same name do not look the same. The refresh keeps the chosen supplier (`keepChoice`). Other option: filter in the controller or in SQL. Not done: the service filter is tested without JavaFX, and the list of imports is small.

### StockController
- **What:** Create an item (`onSaveItemClicked`). Edit the selected item (`onEditItemClicked`). Show the item table (`initialize`). Register a movement. The item form and table are for the manager only (`MANAGE_STOCK`, H4Y-51).
- **Why:** RF-28, RF-29.
- **Why this way:** One screen group for stock. The controller has no rules. The service refuses a user who is not a manager, even if the button shows by mistake.
- **Other option:** Separate import screen. Not done: same data and same user.

### FeedbackController
- **What:** Save a feedback.
- **Why:** RF-27.
- **Why this way:** Small screen for the reception and the manager.
- **Other option:** Put it in `ClientController`. Not done: feedback is not client data.

### FeedbackListController
- **What:** Shows the suggestions or the complaints to the manager (H4Y-131). Two pages use it: `suggestions.fxml` and `complaints.fxml` (H4Y-193).
- **Why:** RF-27. The manager receives the suggestions and complaints. The client asked to see the complaints on a page of their own (Sprint 7 review, H4Y-193).
- **Why this way:** One controller for both pages. The page root gives the type in `userData`. Both pages have the reservation column (H4Y-216). Two menu buttons, "Ver sugestões" and "Ver reclamações". Only the manager sees them (`VIEW_FEEDBACK`). The receptionist keeps the record screen only.
- **Other option:** One list with a type filter. Not done: the client asked for a separate page. Two controllers: not done, the two pages differ only in the type.
- **H4Y-201:** The client page `reservation-feedback.fxml` reuses it with `userData` RESERVATION. It shows the type, the date and time and the text of all feedback of the reservation of the card. No new controller: the page differs only in the source of the list and the columns.
- **H4Y-216:** The client page also has a form (type and text) above the list, so the client sees the new row at once. The other pages do not have the form fields.

### ClientMainController
- **What:** The client window after the card login (H4Y-201). The side menu has "Entradas" (`my-card.fxml`, the places and the passes of the card) and "Sugestões/Reclamações" (`reservation-feedback.fxml`).
- **Why:** RF-27, RF-19, Q-65. The teacher asked for a client side menu (sprint 8 feedback F8, F10).
- **Why this way:** A small window of its own, like `MainController`, with only two buttons. The card is the credential, so no staff `Permission` decides the menu. "Sair" moves here from `MyCardController`.
- **Other option:** Reuse `MainController`. Not done: it shows staff functions by `Permission`, and the client is not a `User`.

## Facade

### HotelFacade
- **What:** One entry point for the business layer. Each method is one use case.
- **Why:** Controllers need one place to call. The facade hides the services.
- **Why this way:** Controllers do not know which service does the work. Keeps the GUI simple.
- **Other option:** Controllers call services directly. Not done: GUI would know every service and their rules.
- **Note:** The business layer does not use JavaFX (RNF-07).
- **Permissions:** `canUse(actor, permission)` tells if the user may use a function. The GUI asks it to show or hide a menu button (H4Y-60).

## Services

Services hold the rules. Each service works on the domain classes.

### AuthService
- **What:** Find a user by name. Check the password. Hash the password.
- **Why:** RF-01, RNF-02. Passwords are never stored in plain text.
- **Why this way:** One place for login and hashing.
- **Rules:** `login` trims the username. The lookup ignores case (contract of `UserRepository.findByUsername`). An unknown user and a wrong password throw the same `LoginFailedException`.
- **Other option:** Hash in `User`. Not done: `User` holds data only. The password check is in `AuthService.matchesPassword`, because the domain uses no external library (BCrypt).

### ClientService
- **What:** Register, list, search, edit and remove clients (H4Y-52, Q-54).
- **Why:** RF-10. The document type and number must be unique (`customers`).
- **Why this way:** One place for the field rules and the duplicate check.
- **Rules:** Every method first checks that `Permission.MANAGE_CLIENTS` allows the actor (receptionist or manager, Q-13, Q-54, else `AccessDeniedException`, "Só o rececionista ou o gestor podem gerir clientes."). `register` and `editClient` trim the texts and check, in this order: name (required, at most 100), document type (required), document (required, at most 20), birth date (required, not in the future), phone (required, at most 20, digits, spaces and one leading '+'), nationality (required, ISO code from `Locale.getISOCountries()`, upper case), email (optional, at most 100, one '@' and a dot) and tax number (optional, 9 digits). A blank optional field is saved as NULL. The message names the field. No other client may have the same document type and number (else `ClientExistsException`, "O cliente já existe."); `editClient` ignores the client itself. If two users save the same document at the same time, the database refuses the second row, and `JdbcClientRepository.save` or `update` throws `ClientExistsException` too. `editClient` and `removeClient` throw `ClientNotFoundException` ("O cliente não existe.") for an unknown client. `removeClient` passes on `ClientInUseException` when the client has reservations (Q-36). `searchClients` with a blank text lists all clients.
- **Search:** `searchClients(field, text, actor)` takes a `ClientSearchField` (`DOCUMENT`, `NAME` or `PHONE`). A null field throws `IllegalArgumentException` ("Escolha o campo de pesquisa."). A blank text lists all clients. The repository searches only the chosen column.
- **Other option:** Let the database fail. Not done: the user gets no clear message.

### LocationService
- **What:** Create, edit and remove zones. Show floors and zones. Uses `FloorRepository` and `LocationRepository` (H4Y-28). It checks `Permission.MANAGE_FLOORS` and throws `AccessDeniedException` when it does not allow the actor.
- **Why:** RF-03, RF-18.
- **Why this way:** Zone rules (card access, reservation needed) stay in one place.
- **Rule:** Only a manager manages zones. The name is trimmed, required and has at most 50 characters. The name is unique per floor. Remove is refused with `LocationInUseException` when the delete fails because the zone has links (reservations, card passes). The system shows a clear error (Q-36).
- **Other option:** Put zones in `RoomService`. Not done: zones are not rooms.
- **Access rule (H4Y-87):** `canAccess(location, actor)` tells if a user may enter a zone. A receptionist enters only floors 0 and 1 (RF-24). A restaurant employee enters only "Cozinha" and "Restaurante" (RF-25). A manager enters every zone. Other roles do not log in (RF-01), so the rule refuses them. `Location` has no floor number, so the rule finds the floor of the zone by its id in `FloorRepository.findAll()`. The rule returns `false` and does not throw: the card stories call it as a yes or no check. No screen uses it yet.
- **Other option for the floor:** Add a floor number to `Location`. Not done: `Floor` already holds its zones, and the change would touch the record, the repositories and the screens.

### RoomService
- **What:** Save and list rooms. Return the room type names for the registration screen. Keep the other room, price and room item operations here.
- **Why:** RF-04 to RF-09. `Permission.MANAGE_ROOMS` allows only a manager to register rooms, list saved rooms and read the room type catalogue for registration. `listRooms(actor)` and `listRoomTypes(actor)` reject other staff and a null actor before reading the repository.
- **Why this way:** The controller collects fields and shows results. `RoomService` defines the statement rules as constants: floors 2 and 3, with 10 rooms each. Its `roomFloorLimits()` method supplies the same rules to the screen. `RoomService` checks the permission and the floor, then calls `save`. `save` runs in one transaction. It checks the floor, the type and the floor limit, and the database reports a duplicate number (errors 2601 and 2627). `RoomService.listRoomTypes` reads the types from `RoomTypeRepository`. No service monitor is needed.
- **Other option:** Put the validation in `RoomController` or only in SQL constraints. Not done: controllers hold no business rules, and a unique number constraint cannot enforce a per-floor count.
- **Example:** A manager saves room 202 on floor 2 as a double room. The service checks that floor 2 and the type exist, that room 202 is free, then the repository checks that floor 2 has fewer than 10 rooms inside the transaction. The repository saves the room with its floor and type foreign keys. The course statement sets the two room floors and the limit of 10 rooms per floor.
- **Q-01:** The test can register the proposed 7 individual, 10 double and 3 family rooms. The service does not enforce those type totals because the teacher has not confirmed them.
- **Integration:** H4Y-28 provides the `floors` table on `main`. PR #40 (H4Y-26) is now merged and provides `room_types`. Main constructs one RoomService with RoomRepository, RoomTypeRepository and the H4Y-72 ReservationRepository. Registration and price operations share the same database catalogue. Run v5 before v6.
- **Type names:** The chosen stored names are `individual`, `duplo`, `familiar` (user decision, 2026-10-30), as in the merged H4Y-26 script. The summary labels are Individuais, Duplos and Familiares; the type choices show the catalogue names. Tests and database documentation use the same names. The screen does not translate `single`, `double` or `family` as aliases. The existing v5 script supplies the types. No replacement table or migration is added here.
- **Prices:** Only a manager sets or lists base prices (`Permission.MANAGE_PRICES`, else `AccessDeniedException`). `setBasePrice` refuses a missing type, a price below 0 or above 999999.99, a price with more than 2 decimals, and an unknown type. `parsePrice` turns text such as `80,50` into a price.
- **Room items (H4Y-91):** `configureItem` adds a stock item to a room or changes its quantity (1 to 255). `removeItem` throws `RoomItemInUseException` when the item has links and the repository refuses the delete (SQL error 547, Q-36). `listRoomItems` gives the items of one room. `parseQuantity` accepts text of one to three digits and returns the number, so "0" gives 0. It refuses null, blank text and any other text, including a negative number, with "A quantidade é inválida.". `configureItem` refuses a quantity below 1 and above 255 with the same message. An item that is not in the catalogue gives "O item não existe no catálogo.". Only `MANAGE_ROOMS` may use these methods.
- **Room items and stock (H4Y-190, Q-58):** `configureItem` saves a `USE` movement with the difference when the quantity goes up and an `ENTRY` movement when it goes down. `removeItem` saves an `ENTRY` movement with the quantity of the room. The same quantity saves no movement. A difference above the stock is refused with "A quantidade é maior que o stock do item.".

### Room availability (H4Y-72, RF-05)
- **What:** RoomService searches one room type and one or more nights. Receptionists and managers use SEARCH_ROOMS. H4Y-73 adds the screen (see FreeRoomController below).
- **Why:** An occupied room must not be offered. A cancelled booking must not block a room. H4Y-212 (Q-68): a checked-out booking must not block it either.
- **Why this way:** Reservation.overlaps is the only executable overlap rule: requested arrival is before the existing departure, and requested departure is after the existing arrival. CANCELLED and CHECKED_OUT return false (H4Y-212, Q-68). Adjacent stays do not overlap. RoomService validates dates before reading the catalogue or reservations, then filters rooms by type and calls isAvailable. The read-only repository maps persisted dates and states; it does not repeat the overlap rule in SQL.
- **Query:** Search uses one query for all rooms of the type (ReservationRepository.findByRooms, `WHERE room_id IN (...)`). An empty room list runs no query.
- **Other option:** Put the date rule in the controller or copy it into each query. Rejected: future booking creation must use the same rule. Search is only an observation; booking creation must recheck under the room lock in its write transaction.
- **Example:** A reserved room from 10 to 12 November blocks a search from 11 to 13. It is free for a stay starting on 12 November. A cancelled booking never blocks it. A booking with check-out done on 11 November does not block it on 11 and 12 November (H4Y-212). A missing date produces "Escolha a data de entrada e a data de saída." A departure at or before arrival produces "A data de saída tem de ser depois da data de entrada." No rule refuses past dates because H4Y-54 does not require it.
- **API for H4Y-73:** HotelFacade.listSearchRoomTypes(actor) returns RoomType objects with base prices. HotelFacade.searchRooms(start, end, type, actor) returns List<Room>. HotelFacade.searchRoomsWithMessage uses the same search and returns immutable rooms plus "Não há quartos livres para estas datas." when empty, or an empty message otherwise. The controller shows the service message as it is. It does not map or change the message. No date rule belongs in the controller. Existing manager-only price and room-management APIs keep their permissions.
- **Persistence and planning:** Main injects JdbcReservationRepository as the third RoomService dependency. The team decided one SQL script per table, in merge order: v8-create-customers.sql (Lukas, H4Y-69) and v9-create-reservations.sql (H4Y-72). v9 defines only reservations and its index, checks prerequisites and preserves existing rows. It must run after v8. No customer table, client service or booking-write flow is implemented here. No SQL was applied to the local database.
- **Scope:** Only the booking fields required for availability are implemented. Creating, cancelling, checking in/out and deleting bookings remain separate tasks. Tests use their own active and cancelled fixtures. No reservation UI or test data is inserted into the user's database.

### Sprint 04 handoff and remaining work (H4Y-72)

- **Pedro's scope:** Read-only availability service, shared overlap rule, reservation repository, tests and the reservations section of the shared SQL script. H4Y-72 has an estimated 3 points in the work split.
- **Outside this task:** Lukas owns customer registration and lookup (H4Y-69/H4Y-71). Tiago owns the free-room screen (H4Y-73). António owns reservation creation and its screen (H4Y-75/H4Y-76). Their code and Jira states are not changed by this alignment.
- **Script order:** v8 (customers, H4Y-69) runs before v9 (reservations). Real database validation stays blocked until both are on main. This task does not copy or implement v8. In-memory tests and JDBC test doubles can run now.
- **Tiago handoff:** The facade APIs above are ready for H4Y-73. H4Y-72 added no menu, FXML file, screen controller, price calculation for display or room-selection workflow. H4Y-73 adds them (see FreeRoomController below).
- **António handoff:** Reuse Reservation.overlaps and RoomService.isAvailable for H4Y-75. Availability search does not create or hold a booking; creation must recheck under the room lock in its own transaction. No reservation-write method was implemented here.
- **Checkpoint:** The planning asks for H4Y-69, H4Y-72 and their SQL scripts (v8, v9) on main by 2026-11-03. Local tests do not prove that checkpoint. Pedro approved commits and a PR on 2026-11-03. The service PR does not establish that v8 and v9 are on main.
- **Planning source:** docs/scrum/sprint-04/planning.md on branch chore/H4Y-17-sprint-04-planning, Work split, Order inside the sprint and Risks; also docs/sprint-4/sprint-planning.html on branch docs.

### FreeRoomController (H4Y-73, RF-05)
- **What:** The room tab "2. Quarto" of the "Reservar quarto" screen (`free-rooms.fxml`, included by `reservations.fxml`). The user picks a type, the arrival and departure dates and clicks "Procurar". The table shows the free rooms with number, floor, type, price per night and total. "Escolher quarto" calls the callback set by `setOnRoomChosen` with a `Choice` (room, start, end). The parent screen then opens tab "3. Confirmar".
- **Why:** RF-05. The receptionist finds a free room for a client and passes it to the reservation screen (H4Y-76).
- **Why this way:** Own controller and own FXML file. One controller class cannot serve two FXML files with different fields, the same reason as `PriceController`. The screen has no date rule (RNF-07). It calls `HotelFacade.searchRoomsWithMessage` and shows the rooms and the message of the service, for example "Não há quartos livres para estas datas." If the service throws an exception, the screen shows its message.
- **Total:** The total comes from `RoomType.totalFor(start, end)`. It is the base price times the number of nights. It returns null when the base price is not set. It throws `IllegalArgumentException` for a missing date ("Escolha a data de entrada e a data de saída.") or a departure not after arrival ("A data de saída tem de ser depois da data de entrada."). The controller does no price math.
- **Menu:** None. The screen is inside "Reservar quarto". The service still checks `Permission.SEARCH_ROOMS`.
- **Choice for H4Y-76:** The room and the dates go to `ReservationController` by callback. `HotelApp` has no static fields for them, so no old choice can stay after a logout or a new search. If the callback throws (for example, the quote fails), this screen shows the message.
- **Other option:** Add `onSearchClicked` to `RoomController`. Not done: one controller class cannot serve two FXML files with different fields.
- **Date pickers:** The pickers are not editable (`editable="false"`). The receptionist picks dates from the calendar only, so a typed date that was not committed cannot be lost.
- **Example:** A receptionist picks type "duplo" and two nights. The screen shows the free rooms and their totals. The receptionist selects a room and clicks "Escolher quarto". The reservation screen then opens tab "3. Confirmar" with that room and the dates.

### ReservationService
- **What:** Create, cancel, delete a reservation. Add and remove an extra. Add and remove a zone. Check-in and check-out.
- **Why:** RF-05, RF-11 to RF-15, RF-18, RF-22.
- **Why this way:** Main transaction logic. `create` checks the overlap with `Reservation.overlaps()`. Delete only works for a manager and before check-in.
- **Rules:** `addExtra` refuses a second view (sea or mountain, Q-37). `removeExtra` works only before check-in (Q-40). `addLocation` and `removeLocation` accept only zones with `guestCardAccess = true` and `requiresReservation = true`, and only before check-in. `checkOut` sets `MagneticCard.active = false` (Q-30).
- **Other option:** Put the logic only in `Reservation`. Not done: one reservation cannot see the others.
- **Now (H4Y-82):** `checkIn` and `checkOut` take the reservation id. The service reads the booking, `Reservation.checkCanCheckIn(today)` or `checkCanCheckOut()` checks the state (these methods do not change the booking), then the repository saves with one UPDATE that changes the row only if the old state is still the same. So two receptionists cannot check in the same booking twice. Check-in is also refused before the start date and on or after the end date (Q-61, team decision). The card part of check-out (Q-30) comes with the card stories.

### StaffService
- **What:** Create, edit, remove staff. Remove is refused if the account has records. List users.
- **Why:** RF-26, RNF-01.
- **Why this way:** Staff admin rules in one place.
- **Rules:** Only a manager can create accounts. `Permission.MANAGE_STAFF` holds this rule. `createStaff` checks, in this order: the actor is a manager (else `AccessDeniedException`), no field is blank, the name has at most 100 and the username at most 50 characters (the `users` columns), the role is receptionist, restaurant staff or manager, and the username is free. It trims the name and the username and saves the bcrypt hash (H4Y-27). `listUsers(actor)` returns all staff accounts from `UserRepository.findAll`. Only a manager may list (else `AccessDeniedException`, H4Y-89). Rows of roles without an account (client, supplier) are skipped. `editStaff` changes the name, the username and the role of an account (H4Y-85). It checks, in this order: the actor is a manager (else `AccessDeniedException`), the same field rules as `createStaff`, the account exists (else `StaffNotFoundException`), and no other account uses the username (else `UsernameTakenException`). The account keeps its own username, also with other case. The password does not change. The new role applies at the next login. `removeStaff(id, actor)` (H4Y-88) checks, in this order: the actor is a manager (else `AccessDeniedException`, "Só o gestor pode remover contas."), the actor is not the account itself (else `AccessDeniedException`, "Não pode remover a sua própria conta."), the account exists (else `StaffNotFoundException`), and then `UserRepository.delete(id)` runs. If it returns false because a reservation uses the account, the service throws `StaffInUseException` ("A conta tem registos associados e não pode ser removida."). Only reservations count as records. A removed account cannot log in: its row is gone, so `AuthService.login` throws the same `LoginFailedException` as for a wrong password. `findUser(username, actor)` finds one account by its login name (H4Y-89). It checks, in this order: the actor is a manager (else `AccessDeniedException`), the username is not blank and an account uses it, after a trim (else `StaffNotFoundException`). The screen never shows the password hash.
- **Other option:** Put them in `AuthService`. Not done: login and admin are different.

### CardAccessService
- **What:** Issue a card. Activate, deactivate and block a card. Issue and replace the master card. Check if a card opens a location (`canOpen`) or a room (`canOpenRoom`). Log an entry. Give the reports.
- **Why:** RF-16 to RF-25, RF-30.
- **Why this way:** The access check needs the card, the zone and the reservation. Only a service has all three.
- **Rules:** The access rules are in the table in the MagneticCard section. The old master card is blocked first (sets `blockedAt`). Then the new one is issued (Q-31, Q-26). `replaceMasterCard` refuses while the old master card is not blocked (`MasterCardActiveException`). A client card is issued only for a reservation in state RESERVED or CHECKED_IN, one card per reservation (`CardAlreadyIssuedException`). A client card opens a door only after the check-in. Each issue returns an `IssuedCard` with a 6-character access code. The code is shown in the new card dialog. H4Y-132 saved only its BCrypt hash. H4Y-218 (Q-67) also saves the readable code (`accessCode`, SQL v28), so the manager sees the number and the code of each card on the screen "Cartões" (column "Código"). A card issued before v28 has only the hash: the list shows "—" and the login checks the hash. The team accepts this risk, against the spirit of RNF-02, only for the card code. `register` saves only an allowed entry. A refused entry throws `EntryRefusedException` (a subclass of `AccessDeniedException`, message "Entrada recusada.") with the reason in `getReason()`, and saves nothing (H4Y-135). `register` reads the card again by its number, so an unknown card ("Cartão desconhecido.") and a card that was blocked or deactivated after the login are refused. A client card opens only the room of its reservation, after the check-in ("A reserva do cartão não tem check-in.", "Este quarto não é o da sua reserva."). A zone marked "requires reservation" (restaurant, pool) opens only when the reservation includes it; otherwise the reason is "A sua reserva não inclui este local." (H4Y-136). A place without guest card access (bar, conference rooms, garage, storage, private pools, spa) is refused for a client card with "Este local não é para clientes." (H4Y-137). An active master card opens every room and every zone of a floor; a zone that is no longer on a floor is refused with "Este local já não existe." (H4Y-152). Only entries are saved, no exits (H4Y-109). `login(number, code)` is the card reader (H4Y-133, Q-13): the client and the manager log in with the card number and the access code, and get the card back. An unknown card, a card without code and a wrong code give one message ("Número do cartão ou código errado."). The code is checked first. Then a blocked card and an inactive card are refused with their own message. The first master card of v16 has no access code (v17 leaves `access_code_hash` NULL), so nobody can log in with it. To get a master card for the login, block it and issue a new one with `replaceMasterCard`. `listMasterCards` and `blockMasterCard` (H4Y-153) need `MANAGE_CARDS`. On the screen "Cartões mestre", "Novo cartão mestre" (H4Y-154) calls `HotelFacade.replaceMasterCard` and shows the new number and code once. `blockMasterCard` accepts only a master card (else `CardNotFoundException`) and refuses a second block ("O cartão já está bloqueado."). The block sets `active` to false and `blockedAt` to now, so the card opens no door and cannot log in. The manager blocks it on the screen "Cartões mestre" after a confirm.
- **Screens (H4Y-122):** `listPlaces(card)` gives the places of "O meu cartão": the rooms first (the reservation room for a client card, every room for the master card, none for a staff card), then every zone in floor order. Each `CardPlace` has `allowed` from `canOpenRoom` or `canOpen`. `enter(card, place)` calls `register`, so the rule is checked again on the click. A locked place stays clickable: it shows "Entrada recusada: <place>. <reason>" and saves nothing (H4Y-135). Only entries are saved; a new entry means the client left the last place.
- **Other option:** Put `canOpen` in `MagneticCard`. Not done: `MagneticCard` would need reservation and location data.

### StockService
- **What:** Import the supplier file (XML or JSON). Create and edit items. Register and apply a movement. Each movement takes an exit reason (`ExitReason`) and the user.
- **Rules (H4Y-51):** Only a manager (`Permission.MANAGE_STOCK`) creates, edits or lists items. Other users get `AccessDeniedException`. The name and the unit are trimmed and required. The name has at most 100 characters and the unit at most 20 (the `items` columns). A name that another item uses throws `StockItemNameTakenException`. If the database `UNIQUE` refuses the name at save time, the repository throws `DuplicateItemException` and the service throws `StockItemNameTakenException`. If `update` changes no row, `editItem` throws `StockItemNotFoundException`. A new item starts with stock 0. `editItem` changes the name and the unit only, so the stock and the movements stay. An unknown item throws `StockItemNotFoundException`. No item is removed (Q-38).
- **Rules (H4Y-90, H4Y-106):** Only a manager records a movement. `registerMovement(item, type, quantity, exitReason, user)` records an entry, a use or an exit with the time of now. The quantity is from 1 to 32767. An exit needs a reason (`ExitReason`). An entry or a use has no reason. The service reads the saved item first. A use or an exit larger than that stock is refused ("A quantidade é maior que o stock do item."). When another user lowers the stock at the same time, the database CHECK `stock_quantity >= 0` refuses the save, the repository throws `NotEnoughStockException`, and the user sees the same message.
- **Why:** RF-28, RF-29.
- **Why this way:** Import every item from a valid Order XML or JSON file (H4Y-195). `StockFileFormat.fromFileName` finds the format. Each `StockFileReader` (`XmlStockFileReader`, `JsonStockFileReader`) reads the file into the internal `OrderDocument` and validates each line with `OrderLineValidator` to produce the same `StockFileLine` rows, so validation and import rules are written once. A new format needs only a new reader (statement update 2026-11-06, H4Y-84, Q-59). Item lookup checks `supplier_item_links` by `(supplierPartyId, supplierItemCode)` via `ItemRepository.findBySupplierItem` first, then `findByName` without case (H4Y-195, v25). Create missing catalogue items as part of the import (Q-10, Q-38; PR #20 decision, 2026-10-21). One transaction covers those items, supplier links, the import, ENTRY movements and balances. A failure undoes all of them. `prepareImport` builds a preview and `confirmImport` saves it (UC-15).
- **Other option:** Put the import in `StockImport`. Not done: the import has many items and rules.

### FeedbackService
- **What:** Save and list feedback.
- **Why:** RF-27.
- **Why this way:** Small service. Keeps the pattern of the other services.
- **Other option:** Save in `Feedback` only. Not done: no place for the list query.
- **H4Y-201:** `listByCard(card)` lists the feedback of the reservation of the card for the client. It checks the card, not a staff `Permission`: a card without a reservation is refused.
- **H4Y-216:** `saveByCard(card, type, description)` records the feedback of the client. The reservation and the client come from the card, not from the screen. The insert checks that the card is still active, because the check-out can come after the login. Other option: give the client the permission `REGISTER_FEEDBACK`. Not done: the client is not a `User`, and that permission opens the reception screen.

### LoginFailedException
- **What:** Signals a failed login. One fixed message for an unknown user and a wrong password.
- **Why:** RF-01. The message does not tell which part was wrong.

### UsernameTakenException
- **What:** Signals that a login name is already in use.
- **Why:** RF-26. The caller gets a clear error before the save.

### StaffNotFoundException
- **What:** Signals that a staff account does not exist. Message: "A conta não existe."
- **Why:** RF-26, H4Y-85 AC-3, H4Y-89 AC-4.

### StaffInUseException
- **What:** Signals that a staff account has records and cannot be removed. Message: "A conta tem registos associados e não pode ser removida."
- **Why:** RF-26, Q-36 (H4Y-88). The database keeps the reservations, so the account stays.

### AccessDeniedException
- **What:** Signals that the logged-in user may not do the action. `StaffService.createStaff` and `StaffService.removeStaff` throw it when `Permission.MANAGE_STAFF` does not allow the actor. `LocationService` throws it when `Permission.MANAGE_FLOORS` does not allow the actor (H4Y-28).
- **Why:** RF-26. The service refuses the request even if the screen shows the button by mistake.

## Config

### AppConfig
- **What:** A record with the settings from `application.properties`: database url, user and password.
- **Why:** RNF-12. Passwords stay out of the code and out of Git.
- **Why this way:** `load(file)` reads the file once. `toString()` hides the passwords.
- **Other option:** Environment variables. Not done: the team uses one settings file.

### Main
- **What:** Starts the application. Reads `AppConfig`. Creates `Database`, `JdbcUserRepository`, `AuthService`, `StaffService`, `JdbcFloorRepository`, `JdbcLocationRepository`, `LocationService`, `JdbcRoomTypeRepository`, `JdbcItemRepository`, `RoomService`, `StockService` and `HotelFacade`. Then it starts `HotelApp`.
- **Why:** RF-01, RNF-12. One place builds the objects.

## Data

Data holds the storage interfaces and the SQL Server version. Services use the interfaces.

### UserRepository
- **What:** Interface for user storage. Finds a user by login name or by id, checks if a login name or a role exists, saves a user, updates the name, login name and role of a user (H4Y-85), and deletes an account by id (H4Y-88).
- **Why:** RNF-08. Services depend on this interface, not on SQL. `JdbcUserRepository` is the SQL Server version. `delete` returns false when a reservation uses the account (SQL Server error 547), the same idea as `LocationRepository.delete`. `StaffService.removeStaff` then throws `StaffInUseException`.

### Database
- **What:** Opens connections to SQL Server with the settings from `AppConfig`. `connect` opens a connection. `check` opens and closes one to test that the database works. `prepare` (static) fills the `?` values of a SQL text.
- **Why:** RNF-12. One place holds the connection code.
- **Why this way:** The values go in with `prepare`, not in the SQL text. It uses `setInt` for integers, `setLong` for long identifiers and `setString` for text. This stops SQL injection.
- **Other option:** Each repository opens its own connection. Not done: the same code many times.

### JdbcUserRepository
- **What:** Implements `UserRepository` with SQL on the tables `users` and `roles`.
- **Why:** RNF-01, RNF-12. Users are saved in SQL Server.
- **Why this way:** It gives domain objects to the services. Services never see SQL.
- **Other option:** SQL inside `AuthService`. Not done: rules and SQL would mix.

### JdbcRoomRepository
- **What:** Read the catalogues and save rooms in SQL Server. For room items (H4Y-91), `saveItem` runs one MERGE statement that updates the quantity or inserts the item, and `deleteItem` returns false when SQL Server refuses the delete (error 547). Since H4Y-190 both take the stock movement of the change and save it in the same transaction (`JdbcItemRepository.applyMovement`). `deleteItem` saves the movement only when the DELETE removes a row.
- **Why:** RF-04 and RNF-12. Room numbers must be unique and a full floor must reject new rooms.
- **Why this way:** `save(room, floorLimit)` opens one transaction. It locks the floor row with `UPDLOCK, HOLDLOCK`, reads the count, inserts with `OUTPUT INSERTED.id` and commits. SQL and runtime errors roll back. A rollback error is kept as a suppressed error. Each statement and result closes with a resource block. Small helper methods avoid nested resource blocks.
- **Other option:** Check the limit only in the service. This cannot protect two application instances that save at the same time.
- **Example:** Two requests see nine rooms on a floor with a limit of ten. Only one holds the floor lock. After it commits, the next request sees ten rooms and rolls back without inserting.

### ItemRepository
- **What:** Interface for the stock catalogue and imports. Finds an item by id, by name or by supplier link (`findBySupplierItem`, H4Y-195), lists all items, saves and updates items, adds movements and saves or lists supplier imports.
- **Why:** RF-28, RF-29 (H4Y-51, H4Y-195). Services depend on this interface, not on SQL. `JdbcItemRepository` is the SQL Server version.
- **Why this way:** The service checks the name with `findByName` before the save, so the user gets a clear message. The `UNIQUE` on `items.name` stays as the last check. The repository turns that database error into `DuplicateItemException`, and the service turns it into `StockItemNameTakenException`.
- **Other option:** Let the database refuse a repeated name only. Not done: the user gets a database error, not a clear message.

### ClientRepository
- **What:** Interface for the clients. Finds a client by id or by document type and number, lists all clients, searches by part of the name or document, saves, updates and deletes a client (H4Y-52).
- **Why:** RF-10, RNF-12. Services depend on this interface, not on SQL. `JdbcClientRepository` is the SQL Server version. `InMemoryClientRepository` (in `src/test`) is a test helper.
- **Why this way:** `search` uses `LIKE ?` with a parameter, and the wildcards (`%`, `_`, `[`) in the text are escaped, so the text matches as plain text. The matches are not case sensitive (CI_AS collation from v1). The `UNIQUE (document_type, document)` stays as the last check: errors 2601 and 2627 become `ClientExistsException`. `delete` turns SQL error 547 (a reservation uses the client) into `ClientInUseException`, the same idea as `JdbcRoomRepository` and `RoomInUseException`.
- **Other option:** Search in Java after `findAll`. Not done: the database filters faster when the list grows.

### JdbcItemRepository
- **What:** Implements `ItemRepository` with SQL on `items`, `stock_movements`, `stock_imports` and `supplier_item_links` (v25, H4Y-195).
- **Why:** RF-28, RF-29, RNF-12. Stock items, movements, imports and supplier item code links are saved in SQL Server.
- **Why this way:** It gives `StockItem` objects to the service. Services never see SQL.
- **Other option:** SQL inside `StockService`. Not done: rules and SQL would mix.

## Users

`User` is the base for staff. `Client` is a guest. Guests do not log in (RF-01).

### User (abstract)
- **What:** Staff account: name, username, password hash, role.
- **Why:** RF-01, RF-02, RNF-02. Login data is the same for all staff.
- **Why this way:** One base class for login fields.
- **Other option:** One table or class per staff type. Not done: the DB has one `users` table with `role_id`.

### Receptionist
- **What:** Reception staff. Access to floors 0 and 1.
- **Why:** RF-02, RF-24.
- **Why this way:** The class makes the type visible in the code.
- **Other option:** Use only the `Role` value and `if` checks. Not done: the rules are spread over many places.

### Manager
- **What:** Manager. Has the master card. Manages staff. Deletes reservations.
- **Why:** RF-02, RF-23, RF-26, RF-30.
- **Why this way:** Same reason as `Receptionist`.
- **Other option:** Role checks only. Not done: as above.

### RestaurantStaff
- **What:** External restaurant staff. Access to kitchen and restaurant only.
- **Why:** RF-02, RF-25.
- **Why this way:** Same reason as `Receptionist`.
- **Other option:** Role checks only. Not done: as above.

### Client
- **What:** Hotel guest: name, document type (`DocumentType`: CC, PASSPORT, OTHER) and number, birth date, phone, nationality (ISO code), and optional email and tax number (Q-54).
- **Why:** RF-10, RF-02. A client makes reservations and may leave feedback.
- **Why this way:** Clients have no password. A separate class is clearer than a `User` with no login.
- **Other option:** `Client` as a `User` subclass. Not done: clients do not log in.

## Hotel

### Floor
- **What:** A floor number (-1 to 3) and description.
- **Why:** RF-03. Floors decide staff access (floors 0 and 1).
- **Why this way:** Rooms and zones both link to a floor. The floors are fixed, so `Floor` is a record.
- **Other option:** Store the number on each `Location`. Not done: the floor is shared by many places.

### LocationRepository and JdbcLocationRepository
- **What:** Find a zone by id or by floor and name. Save, update and delete a zone.
- **Why:** RF-03 (H4Y-28).
- **Why this way:** `delete` returns false when SQL Server refuses it because other rows use the zone (error 547). The service then throws `LocationInUseException`.
- **Other option:** Count the links before the delete. Not done: the database already knows them.

### Location
- **What:** A zone with a card reader (pool, restaurant, bar). Flags: `guestCardAccess`, `requiresReservation`.
- **Why:** RF-03, RF-18.
- **Why this way:** The two flags say if a client card opens the zone. The manager changes zones, so `Location` is a class.
- **Other option:** Fixed list of zone names in code. Not done: the manager adds and removes zones.

### Room
- **What:** A room with a number. Links to a floor and a type.
- **Why:** RF-04, RF-05. Rooms are reserved.
- **Why this way:** A room is a real object. A reservation points to it.
- **Other option:** Room type as text. Not done: the type has a capacity and a price.

### RoomTypeTarget (fixed summary record)
- **What:** An immutable name, Portuguese label and provisional target from RoomService.
- **Why:** H4Y-64 needs type counts with targets.
- **Why this way:** The controller reads fixed display data without repeating catalogue names or choosing limits. This record is fixed data; Room is an entity class with getters. Room validates numbers from 1 to MAX_NUMBER (SQL SMALLINT) and refuses blank types.
- **Other option:** A switch in the controller. Rejected: it repeats the service configuration.

### RoomType
- **What:** A type (`individual`, `duplo`, `familiar`) with capacity and `basePrice`. These are the stored names in the database schema.
- **Why:** RF-04, RF-06.
- **Why this way:** The manager sets the price once for each type.
- **Other option:** Price on each `Room`. Not done: many rooms share one price.

### JdbcRoomTypeRepository
- **What:** Implements `RoomTypeRepository` with SQL on the table `room_types`. Reads all types and updates `base_price`.
- **Why:** RF-06, RNF-12. Room types and prices are saved in SQL Server.
- **Why this way:** It gives `RoomType` objects to `RoomService`. A NULL price becomes `null` in Java. `updateBasePrice` returns false when no row has the id.
- **Other option:** SQL inside `RoomService`. Not done: rules and SQL would mix.

### RoomItem
- **What:** How many units of one stock item a room has. A room item holds the stock item and the quantity, from 1 to 255 (H4Y-91).
- **Why:** RF-08.
- **Why this way:** Each room can have its own items.
- **Other option:** Items per room type. Not done: the manager wants per room control.

## Reservations and extras

### Reservation
- **What:** A stay of one client in one room. Dates, status, real check-in and check-out times.
- **Why:** RF-05, RF-11 to RF-14, RF-22.
- **Why this way:** One reservation is one stay. Methods: `checkIn`, `checkOut`, `cancel`, `overlaps`, `calculateTotal`. A reservation has zero or one `MagneticCard` (`0..1`).
- **Other option:** A separate `Stay` class. Not done: the DB has no stay table. The reservation holds the times.

### ReservationExtra
- **What:** An extra on a reservation: quantity, `unitPrice`, `usedAt`.
- **Why:** RF-07, RF-09, RF-15.
- **Why this way:** The price is copied at that time (`unitPrice`).
- **Other option:** Read the price from `ExtraService` each time. Not done: old bills would change.

### ExtraService
- **What:** Catalogue item (spa, laundry, sea view). Has a `price`.
- **Why:** RF-07, RF-09.
- **Why this way:** The manager sets one price for each service.
- **Other option:** Text on the reservation. Not done: no price, no catalogue.

## Cards and access

### MagneticCard
- **What:** A card with a number, a type (client or master), an active flag and `blockedAt` (time of a block).
- **Why:** RF-16, RF-17, RF-18, RF-23, RF-24, RF-25, RF-30.
- **Why this way:** One class for all cards. `blockedAt` keeps the time a master card was blocked (RF-30).
- **Owner:** A client card belongs to a `Reservation` (`0..1`). A master card or a staff card belongs to a `User` (`0..1`). A card has a reservation OR a user, never both (XOR).
- **Other option:** Separate classes for client and master cards. Not done: same fields, one class is simpler.

**Access rules by card:**

| Card (owner) | Opens | Does not open |
|--------------|-------|---------------|
| Master (Manager) | All rooms and all zones | - |
| Client (Reservation) | Its own room. Zones with `guestCardAccess = true`. If `requiresReservation = true`, only zones in its reservation. | Other rooms. Zones with `guestCardAccess = false`. |
| Receptionist (User) | Zones on floors 0 and 1 | Any guest room. Zones on other floors. |
| Restaurant staff (User) | Kitchen and restaurant | Any guest room. Other zones. |
| Blocked or inactive (any) | Nothing | Everything |

A staff card never opens a guest room. Only the master card does.

### CardAccessRecord
- **What:** One entry in the card log. Time and a room OR a location.
- **Why:** RF-19 to RF-21.
- **Why this way:** A log row is never changed. Reports read these rows.
- **Other option:** Text file log. Not done: reports need queries.

## Stock

### StockItem
- **What:** A stock item with a name, a unit and `stockQuantity`. `id` is null until the item is saved. A new item starts with stock 0 (H4Y-51).
- **Why:** RF-28, RF-29.
- **Why this way:** The balance is kept on the item. It is not summed each time.
- **Other option:** Sum all movements each time. Not done: slower, and the DB keeps `stock_quantity` with a check `>= 0`.

### StockMovement
- **What:** One change: entry, use or exit. Quantity, time, optional `exitReason` and optional `supplierItemCode` (H4Y-195).
- **Why:** RF-28, RF-29.
- **Why this way:** Keeps the history of each change and carries the supplier item code during an import.
- **Other option:** Change the quantity only. Not done: no history.

### StockImport
- **What:** One supplier file load (XML or JSON) with supplier, optional `supplierPartyId` (H4Y-195), time and file format. Its movements identify the imported items and quantities.
- **Why:** RF-28. The report records the delivery and who loaded it through the existing user association.
- **Why this way:** Each movement from the file points to its import.
- **Other option:** No import record. Not done: the manager needs the report.

## Feedback

### Feedback
- **What:** A suggestion or a complaint: type, text, time.
- **Why:** RF-27.
- **Why this way:** The client may be null: anonymous feedback (`customer_id` NULL in the DB). Feedback from a known guest links to a `Client` (`0..1` to `*`). A complaint may also link to one reservation of that client (`ClientReservation`, `0..1`, H4Y-192), so the manager knows which stay it is about. A suggestion has a reservation only when the client records it with the card (H4Y-216, Q-65).
- **Other option:** Send by email. Not done: the manager reads it in the app.

## Enums

Enums have fixed values. They stop typing errors.

### Role
- **What:** CLIENT, RECEPTIONIST, MANAGER, RESTAURANT, SUPPLIER.
- **Why:** RF-02. The five actor types.
- **Why this way:** Fixed list in code. The DB has a `roles` table with the same five names.
- **Other option:** Only the `roles` table. Not done: code needs a type-safe value.
- **Name on the screen:** `displayName()` gives the name in Portuguese ("Cliente", "Rececionista", "Gestor", "Funcionário do restaurante", "Fornecedor"). The main window and the staff screen use it. So each role has one name in the whole application (H4Y-61).

### Permission
- **What:** One value for each function of the application. Each value keeps the roles that may use it (`allowedRoles`). `allows(actor)` returns true only when the actor is logged in and has one of these roles.
- **Why:** RF-02. Each role uses only its own functions (H4Y-23, H4Y-60).
- **Why this way:** Before, each function needed its own method, for example `canCreateStaff`. Each new function (floors, rooms, prices) would add one more small method with the same check. Now the rule is in one list. To add a function, add one value. The GUI asks `HotelFacade.canUse(actor, permission)` and the service uses the same value to refuse the action. So the menu and the service never disagree.
- **Other option:** A `PermissionService` with a map from role to functions. Not done: one more class, and the enum already keeps the roles next to each function.
- **Roles and functions (only the functions that exist in the code):**

| Permission | Function | Manager | Receptionist | Restaurant staff |
|------------|----------|---------|--------------|------------------|
| MANAGE_STAFF | Create and list staff accounts (H4Y-27) | yes | no | no |
| MANAGE_FLOORS | View the floors and create, edit and remove zones (H4Y-28) | yes | no | no |
| MANAGE_ROOMS | Register, edit and remove rooms, see the room summary and read the type catalogue, on the "Quartos" screen (H4Y-25), and set the items of a room (H4Y-91) | yes | no | no |
| MANAGE_PRICES | View and set the base price of the room types (H4Y-26) | yes | no | no |
| LIST_ROOMS | See the rooms table with type, floor and base price, on the "Quartos" screen (H4Y-50) | yes | yes | no |
| MANAGE_STOCK | Create, edit and list stock items on the stock screen (H4Y-51), and record stock entries (H4Y-90), uses and exits (H4Y-106) | yes | no | no |
| MANAGE_CLIENTS | Register, list, search, edit and remove clients in tab "1. Cliente" of the "Reservar quarto" screen, which opens from "+ Reservar quarto" in the "Reservas" list (H4Y-52, Q-54) | yes | yes | no |
| MANAGE_CARDS | Issue, replace and block the master card, and see the entries by card and by room (H4Y-132) | yes | no | no |
| MANAGE_RESERVATIONS | Create reservations and list the reservations of a client (H4Y-56). On the "Reservas" list screen, list the active reservations and run check-in and check-out (H4Y-81, H4Y-82). The create screen opens from "+ Reservar quarto" in that list | yes | yes | no |

Without a logged-in user, no function is allowed. The restaurant staff has no function in the application yet.

Each story that adds a function adds its value to `Permission`, a test, and a row to this table, in the same PR.

Note on H4Y-23 AC-1 ("the receptionist can use the functions of the role"): today the receptionist has no function, so only the manager part of AC-1 has a test. The receptionist part is covered when H4Y-50 (list rooms) adds its permission and its test, with `@Tag("H4Y-23-AC-1")`. H4Y-23 is not done before that test exists (PR #33 review, 2026-10-27).

### ReservationStatus
- **What:** RESERVED, CANCELLED, CHECKED_IN, CHECKED_OUT.
- **Why:** RF-12 to RF-14.
- **Why this way:** A cancel is a state change, not a delete (RF-12).
- **Other option:** Text status. Not done: typing errors.

### CardType
- **What:** CLIENT, MASTER.
- **Why:** RF-16, RF-23.
- **Why this way:** A master card opens all rooms and zones.
- **Other option:** A boolean `isMaster`. Not done: the enum is clearer.

### FeedbackType
- **What:** SUGGESTION, COMPLAINT.
- **Why:** RF-27.
- **Why this way:** Two fixed types.
- **Other option:** Text. Not done: typing errors.

### MovementType
- **What:** ENTRY, USE, EXIT. The DB stores `in`, `use`, `out`.
- **Why:** RF-29.
- **Why this way:** Fixed set of movements.
- **Other option:** Sign of the quantity. Not done: less clear.

### ExitReason
- **What:** DISCARD, RETURN, LOSS. Only for an EXIT. The DB stores `discard`, `return`, `loss` (v15, H4Y-106). The screen shows "Descarte", "Devolução", "Perda".
- **Why:** RF-29, Q-34.
- **Why this way:** Explains each exit.
- **Other option:** Text. Not done: typing errors.

## Key flows

Java style. Names come from the diagram. Variables are examples.

### 1. Create a reservation and read the total
```java
Client client = hotelFacade.searchClients(ClientSearchField.DOCUMENT, "12345678", user).get(0);
Room room = hotelFacade.searchRooms(start, end, doubleType, user).get(0);
ReservationQuote quote = hotelFacade.quoteReservation(room, start, end, user); // base price per night
Reservation res = hotelFacade.createReservation(client, room, start, end, locationIds, user); // RoomService.isAvailable
hotelFacade.addExtra(res, seaView, 1);                                     // ReservationExtra copies the price
BigDecimal total = res.calculateTotal();                                   // derived, not stored
```

### 2. Check-in issues a card
```java
IssuedCard issued = hotelFacade.checkIn(res.getId(), user); // status CHECKED_IN, then one card for the stay
// show issued.card().getNumber() and issued.accessCode() once (ReservationsController.issuedCardText)
```
Order (H4Y-134): the facade refuses a reservation that already has a card, then does the check-in, then issues the card (RF-13, RF-16, RF-17).

### 3. Supplier stock file import (XML or JSON)
```java
StockImport report = hotelFacade.importStock("delivery-0412.xml", user);
StockImport other = hotelFacade.importStock("delivery-0413.json", user);
// Every item in a valid XML or JSON file enters stock. Create missing catalogue items.
// StockMovement with type ENTRY links each item's quantity to the import.
```

## H4Y-72 verification (2026-11-03)

- Tests were added first. Focused test runs first failed to compile because the reservation domain and availability APIs were missing. Those same tests passed after implementation. After Pedro approved commits on 2026-11-03, test commit 26e7af6 was created before the implementation commit.
- Final command: `mvnw.cmd -q -o verify javadoc:javadoc`. Build and Javadoc passed. The run reports 334 tests, zero failures, zero errors and zero skipped tests. This includes the existing room and price regression tests.
- ReservationTest covers overlapping and adjacent periods, cancelled and other states, and invalid dates. RoomAvailabilityTest covers all five H4Y-54 criteria at service level. RoomAvailabilityFacadeTest checks the screen-facing API. JdbcReservationRepositoryTest checks typed parameters, row mapping, immutable results, read errors and resource closure with JDBC doubles.
- Mermaid CLI rendered the changed class diagram to a temporary SVG. Static checks matched implemented method owners/names to the diagram, found AC-1 through AC-5 tags, checked local documentation links and attribution footers, and confirmed that SQL does not repeat the overlap rule. `git diff --check` passed.
- No JavaFX screen or application was launched. No SQL script was run and no stored data changed. Real SQL Server validation waits for v8 (customers) and v9 (reservations) on main. Human review and real database validation remain pending. The service work is ready for review, not full-story Done.


## H4Y-56 verification (2026-11-06)

- The UML change came first (commit "add reservation create to the class diagram"). Then the tests. The tests failed to compile because `ReservationService`, `ClientReservation`, `ReservationQuote`, `RoomNotAvailableException` and the new repository methods were missing. The test commits come before the code commits.
- `ReservationServiceTest` covers AC-1 to AC-4 at service level: the saved state `RESERVED`, the client and the creator (`created_by_user_id`), the room leaves the free-room search, overlap refused with no second row, adjacent and cancelled periods allowed, all missing fields named in one message, the base price per night and the number of nights, and the role check. `JdbcReservationSaveTest` checks the insert, the bound values, the client query with the room number, and the closed JDBC resources. `HotelFacadeTest` checks the facade path. `PermissionTest` checks `MANAGE_RESERVATIONS`.
- The manager also has `MANAGE_RESERVATIONS`. The H4Y-76 card says that H4Y-77 gives the manager access, but H4Y-23 AC-1 says that the manager can use every function, and its test checks every `Permission` value.
- Final command: `mvnw -q -o verify javadoc:javadoc`. Build and Javadoc passed: 557 tests, zero failures, zero errors, zero skipped.
- Checked on 2026-11-06 on a new SQL Server 2022 in Docker, with the scripts v1 to v10, through `HotelFacade` and `JdbcReservationRepository`. AC-1 to AC-5 behave as the tests say. The SQL alone refuses an overlap, also without the service check. A cancelled booking does not block. In a race of 30 threads that save overlapping nights of one room, each of 20 rounds saved one row and gave no deadlock. The old check-then-insert code saved more than one row in 20 of 20 rounds. The screens "Reservas" and "Quartos livres" were loaded from the real FXML files and driven in code: messages, summary, refresh of the table, and the choice from "Quartos livres". Manual check still pending: a person clicks the screen once. PR #51 review fix: `JdbcReservationRepository.save` runs the overlap check and the insert in one statement with `UPDLOCK, HOLDLOCK`. Two receptionists who reserve the same room at the same moment cannot both succeed. When the insert adds no row, `save` throws `RoomNotAvailableException`. The exception moved to the data package. The screen does not read the price again after the save. The summary shows it before the confirmation (AC-4).
- Not in scope: the "Usar na reserva" button on the client screen. The reservation screen finds the client by document.
- PR #51 review round 2 (2026-11-06): Q-55 is answered. `ReservationService.create` refuses an arrival date before today ("A data de entrada não pode ser antes de hoje.", AC-5). Today is allowed. The free-room search gets the same rule in a separate change. The service tests now use dates relative to today, so the new rule does not break them later. The controller uses early returns, plain loops and anonymous `StringConverter` classes, as the other controllers do. `ReservationController.summaryText` builds the price summary, and `ReservationControllerTest` tests it.

## H4Y-103: fixed extra prices per night

**What:** The manager lists the nine extras and sets each price per night.
**Why:** RF-07 and RF-09 require extra costs. Q-11 assigns their prices to the manager.
**Why this way:** ExtraPriceService checks permission and validates amounts before one repository update.
It uses ExtraService, the domain class already planned for extras. ExtraType separates room extras from paid services.
Null means not set; zero means no extra charge. A failed validation keeps the earlier price.
The JDBC repository uses extra_prices; the in-memory repository keeps unit tests independent of SQL Server.
**Other option:** Add extra prices to RoomService. A separate service keeps the extra catalogue independent of room types.
**Example:** The manager sets Vista mar to 15.00 per night and Spa to 40.00. A receptionist cannot change either.
H4Y-104 supplies extra-prices.fxml and ExtraPriceController, with the shared stylesheet.
The manager opens "Preços extra", selects an entry, enters the amount and clicks "Guardar preço".
The field clears after a save. "Por definir" distinguishes an unset price from zero.
The controller parses text through HotelFacade.parsePrice and shows its own success text.
RoomService and ExtraPriceService share PriceRules for text parsing (maximum 12 characters after trimming),
amount limits and decimal scale. ExtraPriceService checks the actor.
If saving succeeds but refreshing fails, the screen says that the price was saved and the list could not be refreshed.
The menu uses MANAGE_EXTRA_PRICES, and the service checks it again for every read and write.
Reservation price snapshots and totals belong to later stories.

Created by: antonioprmartinho. Updated by: jmbcruz. AI use: Claude Code, claude-haiku-5-5, 2026-10-16; edited by Claude Code, claude-haiku-5-5, 2026-10-16; doc-updater, Claude Code (claude-haiku-5-5), 2026-10-17; doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-17; doc-updater, Claude Code (claude-haiku-5-5), 2026-10-19; PR-20 import decision review by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; merge-conflict resolution by sequence-diagram-editor, OpenAI Codex (GPT-6), 2026-10-22; doc-updater, Claude Code (claude-opus-5-5), 2026-10-23; H4Y-27 staff account update, Claude Code (claude-opus-5-5), 2026-10-23; first-manager removal by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; Floor record note by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-26; H4Y-28 zone merge by doc-updater, Claude Code (claude-sonnet-5-5), 2026-10-26; H4Y-60 role permission rule, Claude Code (claude-opus-5-5), 2026-10-27; PR #33 review change, Claude Code (claude-opus-5-5), 2026-10-27; merge with main by Claude Code (claude-opus-5-5), 2026-10-27; H4Y-28 floors permission by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-27; H4Y-25 merge with latest main, OpenAI Codex (GPT-6), 2026-10-28; H4Y-25 review corrections, OpenAI Codex (gpt-6.1-sol), 2026-10-29; statement room constants review, OpenAI Codex (gpt-6.1-sol), 2026-10-29; room read permission and JDBC review, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-26 room type name alignment, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-26 base price by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-26 review fix by pr-fixer, Claude Code (claude-opus-5-5), 2026-10-30; H4Y-25 room type integration, OpenAI Codex (gpt-6.1-sol), 2026-10-30; H4Y-25 entity and room type integration review, OpenAI Codex (gpt-6.1-sol), 2026-10-30; review fixes by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-50 room list by doc-updater, Claude Code (claude-opus-5-5), 2026-10-29; H4Y-50 merge with main after H4Y-25 and H4Y-26 (room list) by Claude Code (claude-opus-5-5), 2026-10-30; H4Y-61 role display name by main session, Claude Code (claude-opus-5-5), 2026-10-27; H4Y-61 main window header and no-session check by main session, Claude Code (claude-opus-5-5), 2026-10-27; H4Y-50 merged rooms screen by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; H4Y-50 room removal and clear by doc-updater, Claude Code (claude-haiku-5-5), 2026-10-30; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-03; room-availability-implementation, OpenAI Codex (gpt-6.1-sol), 2026-11-03; H4Y-72 Sprint 04 scope alignment, OpenAI Codex (gpt-6.1-sol), 2026-11-03; merge with main after H4Y-72 by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-70 merge with main after H4Y-68 and H4Y-73 review by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-70 review fixes by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; H4Y-52 client CRUD (Q-54) by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-73 merge with main after H4Y-68 by Claude Code (claude-opus-5-5), 2026-11-04; H4Y-73 v9 reservations and one-query search by ecc:doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; PR #49 review fixes by pr-fixer, Claude Code (claude-opus-5-5), 2026-11-04; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-04; H4Y-56 merge with H4Y-73 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-56 create reservation by Claude Code (claude-opus-5-5), 2026-11-06; PR #51 review fixes by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-73 merge with main after H4Y-52 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-56 merge with H4Y-73 after H4Y-52 by Claude Code (claude-opus-5-5), 2026-11-06; PR #51 review round 2 by Claude Code (claude-opus-5-5), 2026-11-06; H4Y-82 check-in and check-out by Claude Code (claude-opus-5-5), 2026-11-08; H4Y-82 PR #55 review fixes by Claude Code (claude-opus-5-5), 2026-11-08; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09 (sync with 6faf8f8); doc-updater, Claude Code (claude-haiku-5-5), 2026-11-09.; doc-updater, Claude Code (claude-haiku-5-5), 2026-11-06; merge with main after H4Y-82 by Claude Code (claude-opus-5-5), 2026-11-09; screen rename to "Reservar quarto" by Claude Code (claude-opus-5-5), 2026-11-09; H4Y-85 edit staff account by Claude Code (claude-opus-5-5), 2026-11-09; H4Y-85 rebase on main after H4Y-82 and review fixes by Claude Code (claude-opus-5-5), 2026-11-10; H4Y-85 rebase on main after H4Y-80 and H4Y-81 by Claude Code (claude-opus-5-5), 2026-11-11; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; docs, Claude Code (claude-haiku-5-5), 2026-11-17; H4Y-94 access rule by zone, Claude Code (claude-opus-5-5), 2026-11-18; H4Y-89 find staff account by Claude Code (claude-opus-5-5), 2026-11-17; H4Y-89 review changes by Claude Code (claude-opus-5-5), 2026-11-19; H4Y-89 merge with main after H4Y-93 by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-92 restaurant and pool in a reservation, Claude Code (claude-opus-5-5), 2026-11-18; merge with main for H4Y-92 by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-92 zone id after review by Claude Code (claude-opus-5-5), 2026-11-20; H4Y-132 card access service by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-133 card login by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-122 card screens by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-135 room rule by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-136 reserved zones by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-137 restricted places by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-152 master card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-153 master card block by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-122 into H4Y-154 by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-154 new master card by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-154 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-134 card at the check-in by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; merge of H4Y-151 into the card test branch by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24; H4Y-133 card login by doc-updater, GitHub Copilot (claude-opus-5.5), 2026-11-24.; H4Y-106 stock use and exit by Claude Code (claude-opus-5-5), 2026-11-22; H4Y-109 review notes by code-reviewer, GitHub Copilot (claude-opus-5.5), 2026-11-26; H4Y-127 to H4Y-129 import screens and report by Claude Code (claude-opus-5-5), 2026-11-29; PR #97 review fixes (preview file check, catalogue unit), Claude Code (claude-opus-5-5), 2026-11-29; H4Y-187 menu mark and style, Claude Code (claude-opus-5-5), 2026-11-29; H4Y-187 screen flow fixes and MessageStyle, Claude Code (claude-opus-5-5), 2026-11-30; PR #99 merge conflict resolution, GitHub Copilot (Auto), 2026-12-09; H4Y-190 room items change the stock (Q-58), Claude Code (claude-opus-5-5), 2026-12-06; cherry-pick onto main, Claude Code (claude-opus-5-5), 2026-12-10; PR #100 review fixes (H4Y-190), Claude Code (claude-opus-5-5), 2026-12-10; H4Y-192 complaint linked to a reservation by Claude Code (claude-opus-5-5), 2026-12-09; H4Y-192 merge with main by Claude Code (claude-opus-5-5), 2026-12-10; H4Y-131 manager list of suggestions and complaints by Claude Code (claude-opus-5-5), 2026-11-27; PR #93 merge-conflict resolution by Claude Code (claude-opus-5-5), 2026-11-27; H4Y-193 merge of the H4Y-131 manager list by Claude Code (claude-opus-5-5), 2026-12-09; H4Y-193 complaints and suggestions pages by Claude Code (claude-opus-5-5), 2026-12-09; H4Y-193 merge with main by Claude Code (claude-opus-5-5), 2026-12-10; docs, Copilot (gemini-4-neon), 2026-12-14; H4Y-203 import filter by supplier, Claude Code (claude-opus-5-5), 2026-12-17; H4Y-203 party id in the supplier column, Claude Code (claude-opus-5-5), 2026-12-18; H4Y-201 client side menu by Claude Code (claude-opus-5-5), 2026-12-16; merge-conflict resolution of PR #110 with main, Claude Code (claude-opus-5-5), 2026-12-17; merge of main after H4Y-202 (PR #107), H4Y-200 (PR #108) and H4Y-203 (PR #111) into PR #110, Claude Code (claude-opus-5-5), 2026-12-18; H4Y-218 readable card access code by Claude Code (claude-opus-5-5), 2026-12-20; H4Y-212 room free after check-out (Q-68), Claude Code (claude-opus-5-5), 2026-12-21; merge with main after H4Y-212 (PR #114) by Claude Code (claude-opus-5-5), 2026-12-30; H4Y-216 client records feedback of the reservation by Claude Code (claude-opus-5-6), 2026-12-30. Reviewed by: pending.
