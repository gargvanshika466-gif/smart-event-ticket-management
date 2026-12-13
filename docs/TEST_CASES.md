# Test Cases

Smart Event & Ticket Management System

**How to use this file:** run the program (`Main`), perform each test, compare with the expected output, then fill in the **Result** column (Pass or Fail) and save a screenshot of the console in `docs/screenshots/` with the file name given in the last column.

Before testing, start MySQL, load `docs/schema.sql`, and set `DB_PASSWORD`. For a clean run, empty the tables first or use a fresh database.

Test data used below: event `E1`, venue `Hall` / `Delhi` / capacity 100, date `2030-12-25`, category `VIP` (1 seat, price 500) and `GEN` (10 seats, price 100), users `U1`, `U2`, `U3`.

## A. Admin: events and categories

| ID | Test | Input | Expected output | Result | Screenshot |
|---|---|---|---|---|---|
| A1 | Create a valid event | Admin menu, option 1: `E1`, `Concert`, `Hall`, `Delhi`, `100`, `2030-12-25` | `[Success] Event created successfully!` | | A1.png |
| A2 | Duplicate event ID | Create `E1` again | `[Error] Event ID already exists: E1` | | A2.png |
| A3 | Event ID with a space | `E 2` | `[Error] Event ID can contain only letters, digits, '-' and '_' (no spaces)` | | A3.png |
| A4 | Empty event ID | (press Enter) | `[Error] Event ID cannot be empty` | | A4.png |
| A5 | Wrong date format | `25-12-2030` | `[Error] Date must be in YYYY-MM-DD format (example: 2026-12-25)` | | A5.png |
| A6 | Date in the past | `2020-01-01` | `[Error] Event date cannot be in the past` | | A6.png |
| A7 | Venue capacity 0 | `0` | `[Error] Capacity must be greater than 0` | | A7.png |
| A8 | Empty venue name | (press Enter) | `[Error] Venue name cannot be empty` | | A8.png |
| A9 | Letters instead of a number | Capacity `abc` | `[Input Error] Please enter a valid number.` and the question is asked again | | A9.png |
| A10 | Add a valid category | Option 2: `E1`, `VIP`, `500`, `1` | `[Success] Ticket category added successfully! Category ID: E1-VIP` | | A10.png |
| A11 | Duplicate category | `E1`, `VIP` again | `[Error] Category already exists: E1-VIP` | | A11.png |
| A12 | Price 0 | `E1`, `GEN`, `0`, `10` | `[Error] Ticket price must be greater than 0` | | A12.png |
| A13 | Seats 0 | `E1`, `GEN`, `100`, `0` | `[Error] Seat count must be greater than 0` | | A13.png |
| A14 | Seats more than venue capacity | `E1`, `GEN`, `100`, `150` | `[Error] Total seats (151) cannot exceed venue capacity (100)` | | A14.png |
| A15 | Category for an unknown event | Event ID `NOPE` | `[Error] Event not found: NOPE` | | A15.png |
| A16 | Category name with a space | `Gold Plus` | `[Error] Category name can contain only letters, digits, '-' and '_' (no spaces)` | | A16.png |
| A17 | View all events | Option 3 | Events `E1` (with its categories) are listed | | A17.png |
| A18 | Wrong menu number | `9` | `[Warning] Please choose a valid option (1-4).` | | A18.png |

## B. Attendee: registration and search

| ID | Test | Input | Expected output | Result | Screenshot |
|---|---|---|---|---|---|
| B1 | Register a user | `U1`, `Aman`, `aman@x.com` | `[Success] Attendee registered successfully!` | | B1.png |
| B2 | Duplicate user ID | `U1` again | `[Error] User ID already exists: U1` | | B2.png |
| B3 | Invalid email | `not-an-email` | `[Error] Email must have text before '@'` | | B3.png |
| B4 | Empty name | (press Enter) | `[Error] Name cannot be empty` | | B4.png |
| B5 | Duplicate email (database rule) | New ID with an email already used | `[Database Error] This data already exists or breaks a database rule.` The program continues | | B5.png |
| B6 | Search with a match | `concert` | Event `E1` is shown | | B6.png |
| B7 | Search with no match | `zzz` | `No events found.` | | B7.png |
| B8 | Upcoming events | Option 4 | Active future events are shown | | B8.png |
| B9 | Sort by date | Option 5 | Earliest event first | | B9.png |
| B10 | Sort by ticket price | Option 6 | Cheapest event first | | B10.png |

## C. Booking, waiting list and cancellation

The category `E1-VIP` has 1 seat.

| ID | Test | Input | Expected output | Result | Screenshot |
|---|---|---|---|---|---|
| C1 | Book the last seat | `U1`, `E1`, `E1-VIP` | `Booking Successful!`, `Status: CONFIRMED`, a ticket code like `TKT-E1-B-...` | | C1.png |
| C2 | Duplicate booking | `U1`, `E1`, `E1-GEN` | `[Error] User U1 already has an active/waitlisted booking for event E1` | | C2.png |
| C3 | Seats full: waiting list | `U2`, `E1`, `E1-VIP` | `Status: WAITLISTED` and `No seats left, so you are on the waiting list.` | | C3.png |
| C4 | Second user on the waiting list | `U3`, `E1`, `E1-VIP` | `Status: WAITLISTED` | | C4.png |
| C5 | Unknown user | `GHOST` | `[Error] User not found: GHOST` | | C5.png |
| C6 | Unknown event | `NOPE` | `[Error] Event not found: NOPE` | | C6.png |
| C7 | Unknown category | `U3`, `E1`, `E1-ZZZ` | `[Error] Category not found: E1-ZZZ` | | C7.png |
| C8 | Event with no categories | An event without categories | `[Error] This event has no ticket categories yet.` | | C8.png |
| C9 | Empty attendee ID | (press Enter) | `[Error] User ID cannot be empty` | | C9.png |
| C10 | Empty event ID | `U1`, then Enter | `[Error] Event ID cannot be empty` | | C10.png |
| C11 | Cancel a confirmed booking | Option 8 with `U1`'s booking ID | `Booking cancelled successfully!` | | C11.png |
| C12 | Waiting list promotion (first in, first out) | View bookings of `U2` | `U2` is now `CONFIRMED` with a ticket code | | C12.png |
| C13 | Next user still waiting | View bookings of `U3` | `U3` is still `WAITLISTED` | | C13.png |
| C14 | Cancel the same booking twice | `U1`'s booking ID again | `[Error] Booking already cancelled: <id>` | | C14.png |
| C15 | Cancel an unknown booking | `B-NOPE` | `[Error] Booking not found: B-NOPE` | | C15.png |
| C16 | Cancel with an empty ID | (press Enter) | `[Error] Booking id cannot be empty` | | C16.png |
| C17 | Book again after cancelling | `U1`, `E1`, `E1-VIP` | Booking accepted (`WAITLISTED`, because the seat is taken by `U2`) | | C17.png |
| C18 | User with no bookings | View bookings of a new user | `No bookings found.` | | C18.png |
| C19 | View bookings of an unknown user | `GHOST` | `[Error] User not found: GHOST` | | C19.png |

## D. Concurrency demo (Main menu, option 3)

| ID | Test | Expected output | Result | Screenshot |
|---|---|---|---|---|
| D1 | Part 1, without `synchronized` | Tickets sold is more than 5, then `RESULT: OVERBOOKING! More tickets sold than seats (race condition).` (if the race does not show, run it again) | | D1.png |
| D2 | Part 2, with `synchronized` and a transaction | `Confirmed (DB): 5`, `Waitlisted (DB): 10`, `Seats left (DB): 0`, `RESULT: No overbooking...` | | D2.png |
| D3 | Run the demo a second time | Same result, no "already exists" error | | D3.png |
| D4 | Demo does not change real data | After the demo, event `E1` and its bookings are still there | | D4.png |

## E. Database errors

Stop the MySQL server (or set a wrong `DB_PASSWORD`), then:

| ID | Test | Expected output | Result | Screenshot |
|---|---|---|---|---|
| E1 | View all events while MySQL is stopped | `[Database Error] Database error while fetching all events`, `Check that MySQL is running and DB_PASSWORD is set.`, `Returning to the menu...` The program does not crash | | E1.png |
| E2 | Create an event while MySQL is stopped | `[Database Error] ...` and the menu is shown again | | E2.png |
| E3 | Exit after a database error | `System is shutting down. Thank you!` | | E3.png |

## F. Restart check (persistence)

| ID | Test | Expected output | Result | Screenshot |
|---|---|---|---|---|
| F1 | Close the program, start it again, open View All Events | Event `E1` and its categories are still listed | | F1.png |
| F2 | After the restart, view bookings of `U2` | The same bookings and statuses as before | | F2.png |