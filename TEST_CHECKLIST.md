# 26-Point Verification Checklist

**Railway Reservation System — manual test checklist (companion to slide 14)**

*Study/demo notes. Not part of the submitted report.*

## How to run it

1. Double-click `run.bat` (default config: H2 via JDBC).
2. Work down the list, ticking each box.
3. Keep the default JDBC setting for the whole run. Do **not** switch to `storage=memory`
   before check 24 — waiting positions are only renumbered on the JDBC backend.

Say this if asked: *"These are the 26 manual checks from Evaluation 1, grouped into build,
menu walkthrough, booking and fare, cancellation, waiting-list promotion, and PNR/berth
safety. Evaluation 2 added 40 more checks against the JDBC backend on H2."*

---

## A. Build and startup (4)

- [ ] **1.** Compile all sources with warnings enabled.
  `javac -Xlint:all -cp "lib/*" -d out (all src files)` → **0 errors, 0 warnings**

- [ ] **2.** Start the application with the default `db.properties`.
  → Prints `Storage: JDBC -> jdbc:h2:mem:railway;...` and the banner

- [ ] **3.** Check the main menu.
  → Options 1–7 and 0 are listed exactly once, with the banner above

- [ ] **4.** Type `abc` at `Enter your choice`.
  → "Please enter a whole number." and the prompt repeats; no crash

## B. Menu walkthrough (5)

- [ ] **5.** Option `2` — View all trains.
  → 10 trains, every one shows availability = capacity (e.g. `48/48`) and `WL 0`

- [ ] **6.** Option `1` → `1` → `Mumbai Central` / `New Delhi`.
  → Exactly 1 result: `12951 Mumbai Rajdhani`

- [ ] **7.** Option `1` → `2` → keyword `rajdhani`.
  → 4 results (12951, 12952, 12301, 12302)

- [ ] **8.** Option `3` → `12951`.
  → Total 48, Available 48, Booked 0, Waiting list 0, Base fare Rs. 2350.00

- [ ] **9.** Option `0`.
  → "Session ended. Goodbye!" and the program exits cleanly

## C. Booking and fare rules (7)

- [ ] **10.** Option `4` → `12951` → 1 passenger → name `Test`, age `30`, gender `1`, berth `1` → confirm `y`.
  → `SUCCESS: Ticket CONFIRMED` with a 9-digit PNR, berth `1L`, fare `Rs. 2350.00`

- [ ] **11.** Adult fare check.
  → Age 30 pays **100%** (2350 on 12951)

- [ ] **12.** Child fare check: age `8` on a second booking.
  → Type shown as **Child**, fare **50%** (1175 on 12951)

- [ ] **13.** Senior fare check: age `65` on a third booking.
  → Type shown as **Senior Citizen**, fare **70%** (1645 on 12951)

- [ ] **14.** Multi-passenger booking: adult + child + senior on one ticket.
  → One PNR, each passenger gets a separate berth, total = 2350 + 1175 + 1645 = **5170.00**

- [ ] **15.** Berth preference honoured: request berth `1` (Lower) on an empty train.
  → Assigned berth ends in `L` (e.g. `1L`)

- [ ] **16.** Attempt to book 7 passengers on one ticket.
  → Rejected with "Maximum 6 passengers per ticket." and no booking is created

## D. Cancellation (5)

- [ ] **17.** Option `5` → enter a confirmed PNR → `y`.
  → "cancelled successfully"; option `3` on that train shows the seat count restored

- [ ] **18.** Option `5` → enter a PNR that does not exist (e.g. `000000000`).
  → "No ticket found for PNR 000000000." and return to menu; no crash

- [ ] **19.** Option `5` → cancel the same PNR a second time.
  → Rejected with "Ticket ... is already cancelled."

- [ ] **20.** Option `6` → enter the cancelled PNR.
  → Ticket details shown with status **Cancelled**

- [ ] **21.** Option `7` — booking history.
  → All bookings listed, newest first, with PNR, train, status, passenger count, fare, time

## E. Waiting-list promotion (3)

*Setup: use train `12009` (40 seats) and book 6 passengers per booking. After 6 bookings
(36 seats) there are 4 left, so the 7th booking of 6 goes to the waiting list.*

- [ ] **22.** 7th booking of 6 passengers on a full train.
  → "No seats available. Added to WAITING LIST at position WL 1"; availability unchanged

- [ ] **23.** 8th booking of 6 passengers.
  → "WAITING LIST at position WL 2"

- [ ] **24.** Cancel the *first* confirmed 6-passenger PNR (option `5`) while on the default JDBC config.
  → Message names an auto-promoted PNR; lookup of that PNR shows **Confirmed** with berths;
  the second waiting ticket now reports **WL 1**

## F. PNR and berth safety (2)

- [ ] **25.** Compare PNRs from two different bookings and look each one up (option `6`).
  → Both are 9 digits, different from each other, and each lookup returns its own ticket

- [ ] **26.** Berth safety: after N confirmed passengers on one train, check option `3`.
  → Available = capacity − N (no seat lost or double-counted), and no two ticket summaries
  show the same berth on that train

---

## Mapping to slide 14

| Slide 14 bullet | Checklist items | Count |
|---|---|---|
| Clean compile with no warnings | 1 | 1 |
| Full terminal menu walkthrough | 2, 3, 4, 5, 6, 7, 8, 9 | 8 |
| Booking and fare rules | 10, 11, 12, 13, 14, 15, 16 | 7 |
| Cancellation, wrong PNR, double cancellation | 17, 18, 19, 20, 21 | 5 |
| FIFO waiting-list promotion | 22, 23, 24 | 3 |
| Unique 9-digit PNR, no double berth | 25, 26 | 2 |
| **Total** | | **26** |

## Practical notes

- The H2 database is recreated on every start, so trains and PNRs reset each run — re-book
  before demonstrating cancellation.
- Checks 22–24 need about 8 bookings; type short names (`A`, `B`, `C`…) to move quickly.
- If you run short on time, demonstrate 17–24 and state that 1–16 were covered earlier.
