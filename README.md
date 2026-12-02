# Railway Reservation Application

Console-based railway reservation simulator built in core Java.
Evaluation 1 uses in-memory storage; Evaluation 2 adds JDBC persistence, transactions,
and waiting-list promotion. Requires JDK 8 or newer.

## Run

### Windows (this machine)

Double-click `run.bat`, or from PowerShell / Command Prompt in the project folder:

```bat
.\run.bat
```

Or manually:

```bat
dir /s /b src\*.java > sources.txt
javac -cp "out;lib\*" -d out @sources.txt
java -cp "out;lib\*" railway.Main
```

`run.ps1` does the same thing in PowerShell (`.\run.ps1`). If PowerShell blocks it, run
`powershell -ExecutionPolicy Bypass -File .\run.ps1` or just use `run.bat`.

### Git Bash / macOS / Linux

```bash
bash run.sh
```

Both launchers compile everything with `lib/*` on the classpath and start `railway.Main`.
Both JDBC driver jars are included:

- `lib/mysql-connector-j-8.4.0.jar`
- `lib/h2-2.2.224.jar` (zero-server local testing)

## Storage selection

`db.properties` at the project root controls the backend. The default is H2 in-memory,
which needs no server and no password:

```properties
storage=jdbc
db.driver=org.h2.Driver
db.url=jdbc:h2:mem:railway;MODE=MySQL;DB_CLOSE_DELAY=-1
db.user=sa
db.password=
```

To use MySQL instead (with a real, persistent database), comment the H2 lines and enable
the MySQL block in `db.properties`:

```properties
storage=jdbc
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/railway_reservation?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&createDatabaseIfNotExists=true
db.user=root
db.password=<your-password>
```

Set `storage=memory` to run the Evaluation 1 build with no database.
If JDBC startup fails (bad password, server down), `Main` prints the reason and falls back
to in-memory storage automatically, so the app always starts.

A different config file can be selected without editing `db.properties`:

```bash
java -Drailway.config=/path/to/other.properties -cp "out:lib/*" railway.Main
```

## MySQL setup

1. Install MySQL Server 8+ and start it.
2. Create a user and grant rights, or use `root` with its password:

   ```sql
   CREATE USER 'railuser'@'localhost' IDENTIFIED BY 'railpass';
   GRANT ALL PRIVILEGES ON railway_reservation.* TO 'railuser'@'localhost';
   FLUSH PRIVILEGES;
   ```

3. Put that user and password in `db.properties`.
4. On first run, `DatabaseManager.initializeSchema()` creates the four tables and
   `seedTrainsIfEmpty()` inserts the ten trains. `schema.sql` has the same DDL for reference.

## Database design

| Table | Purpose |
|---|---|
| `trains` | Train master plus `available_seats` counter |
| `tickets` | PNR, train FK, ticket type, status, fare, booking time, WL position |
| `passengers` | Passenger rows keyed by `(pnr, passenger_index)` with type discriminator |
| `berth_allocations` | One row per occupied berth, keyed by `(train_no, berth)` |

Foreign keys cascade deletes from `tickets` to `passengers` and `berth_allocations`.

## Transaction design

`JdbcReservationService.bookTicket` and `cancelTicket` run inside one transaction each:

1. `SELECT ... FROM trains WHERE train_no = ? FOR UPDATE` locks the train row.
2. Booking inserts the ticket, then berths, then passengers, then decrements `available_seats`.
3. Cancellation releases berths, increments `available_seats`, marks the ticket cancelled,
   then promotes waiting tickets in FIFO order and renumbers remaining WL positions.
4. `commit` on success, `rollback` on any `SQLException`, connection closed in `finally`.

The row lock prevents two concurrent bookings from handing out the same seat or leaving
the seat counter inconsistent. `available_seats` also has a `CHECK (>= 0)` constraint.

## Feature map

| Requirement | Implementation |
|---|---|
| Train search | `TrainDAO.searchByRoute` / `searchByKeyword`, sorted by departure |
| Seat availability | `trains.available_seats` + `berth_allocations` |
| Passenger details | `PassengerDAO` persists Adult / Child / Senior subtypes |
| Booking | 9-digit PNR, preference-aware berth allocation |
| Cancellation | Releases berths, restores seats, auto-promotes WL |
| Booking reference / history | `tickets.pnr` PK, `TicketDAO.findAll` newest-first |
| JDBC CRUD + transactions | All DAO classes under `src/railway/db/` |
| SQL joins / relational mapping | `tickets -> trains`, `passengers -> tickets`, `berth_allocations -> tickets` |

## OOP / DSA mapping

- Encapsulation: private fields across `model`, `db`, and `service`.
- Inheritance: `Passenger` -> Adult / Child / Senior; `Ticket` -> Confirmed / WaitingList.
- Polymorphism: `getFareMultiplier()`, `getTicketSummary()`.
- Abstraction: `ReservationService` interface with in-memory and JDBC implementations.
- Collections: `LinkedHashMap` (in-memory), `ArrayList`, `ArrayDeque` waiting list.
- Queue FIFO promotion, preference matching, searching and sorting in both backends.

## Verification performed

- `javac -Xlint:all` clean across all sources.
- 26 assertions against `InMemoryReservationService`.
- 40 assertions against `JdbcReservationService` on H2, covering persistence across
  reconnects, WL promotion and renumbering, fare multipliers, subtype round-trips,
  cancelled state, orphan-row checks, and rejection paths.
- Full UI smoke test under both backends, plus the automatic fallback path.

## Web UI

A pure HTML/CSS/JavaScript frontend lives in `web/` and is served by an embedded
HTTP server on port 8080. Start the app normally (`run.bat`) and open
`http://localhost:8080` in a browser. The console menu still works in the same
process and both UIs share the same backend.

For a web-only run (no console menu):

```bat
java -cp "out;lib\*" railway.Main --web
```
