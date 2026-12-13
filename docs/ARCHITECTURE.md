# Architecture and Design

Smart Event & Ticket Management System

## 1. Layers

The project follows a layered design. Each layer talks only to the layer below it.

```mermaid
flowchart TD
    A["Main (console menu)"] --> B["Service layer<br/>UserService, VenueService, EventService,<br/>BookingService, WaitingListService"]
    A --> I["InputValidator (rules for input)"]
    B --> I
    B --> C["DAO layer<br/>UserDAO, VenueDAO, EventDAO,<br/>TicketCategoryDAO, BookingDAO"]
    C --> D["DBConnection (JDBC)"]
    D --> E[("MySQL: smart_event_db")]
    B --> M["Model classes and enums"]
    C --> M
```

| Layer | Package | Responsibility |
|---|---|---|
| UI | `Main` | Shows menus, reads input, prints results and error messages |
| Validation | `util` | `InputValidator`: IDs, dates, capacity, price, seats, email |
| Service | `service` | Business rules: duplicate check, seat check, waiting list, search and sort |
| DAO | `dao` | Only SQL: insert, select, update, delete using `PreparedStatement` |
| Database | `database` | `DBConnection.getConnection()` (password from environment variable `DB_PASSWORD`) |
| Model | `model`, `enums` | Plain data classes and fixed value lists |
| Exceptions | `exception` | Custom exceptions for expected problems |
| Demo | `demo` | `ConcurrentBookingDemo` |

## 2. Class Overview

```mermaid
classDiagram
    class User {
        <<abstract>>
        -String id
        -String name
        -String email
        -Role role
    }
    class Admin
    class Organizer
    class Attendee
    class Venue {
        -int id
        -String name
        -String city
        -int capacity
    }
    class Event {
        -String id
        -String title
        -Venue venue
        -String date
        -EventStatus status
        -List~TicketCategory~ ticketCategories
    }
    class TicketCategory {
        -String id
        -String name
        -double price
        -int totalSeats
        -int availableSeats
    }
    class Booking {
        -String bookingId
        -User user
        -Event event
        -TicketCategory category
        -BookingStatus status
        -String ticketCode
    }
    User <|-- Admin
    User <|-- Organizer
    User <|-- Attendee
    Event "1" *-- "many" TicketCategory
    Event --> Venue
    Booking --> User
    Booking --> Event
    Booking --> TicketCategory
```

Enums: `Role` (ADMIN, ORGANIZER, ATTENDEE), `EventStatus` (ACTIVE, CANCELLED, COMPLETED), `BookingStatus` (CONFIRMED, WAITLISTED, CANCELLED).

## 3. Database Design

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : makes
    VENUES ||--o{ EVENTS : hosts
    EVENTS ||--o{ TICKET_CATEGORIES : has
    TICKET_CATEGORIES ||--o{ BOOKINGS : "is booked in"

    USERS {
        varchar user_id PK
        varchar name
        varchar email UK
        enum role
    }
    VENUES {
        int venue_id PK
        varchar name
        varchar city
        int capacity
    }
    EVENTS {
        varchar event_id PK
        varchar title
        int venue_id FK
        date event_date
        enum status
    }
    TICKET_CATEGORIES {
        varchar event_id PK
        varchar category_id PK
        varchar name
        decimal price
        int total_seats
        int available_seats
    }
    BOOKINGS {
        varchar booking_id PK
        varchar user_id FK
        varchar event_id FK
        varchar category_id FK
        enum status
        varchar ticket_code UK
        timestamp created_at
    }
```

Design points:

- `ticket_categories` uses a **composite primary key** `(event_id, category_id)`. Because of this, every category method needs both IDs.
- `CHECK` rules protect the data: `capacity > 0`, `price >= 0`, `total_seats > 0`, `available_seats >= 0` and `available_seats <= total_seats`.
- `bookings.created_at` has microsecond precision and an index `(event_id, category_id, status, created_at, booking_id)`. The waiting list is read in this order, which gives strict first in, first out.
- `users.email` and `bookings.ticket_code` are `UNIQUE`.

## 4. Booking Flow

```mermaid
sequenceDiagram
    participant U as Attendee
    participant M as Main
    participant B as BookingService
    participant DB as MySQL
    U->>M: Book ticket (user, event, category)
    M->>B: bookTicket(...)  [synchronized]
    B->>DB: check user, event, category
    B->>DB: begin transaction
    B->>DB: duplicate booking? (same user + event, not cancelled)
    B->>DB: SELECT available_seats ... FOR UPDATE (row lock)
    alt seats left
        B->>DB: seats - 1, insert booking CONFIRMED + ticket code
    else no seats and waiting list on
        B->>DB: insert booking WAITLISTED
    else no seats and waiting list off
        B-->>M: SeatNotAvailableException
    end
    B->>DB: commit (rollback on any error)
    B-->>M: Booking
    M-->>U: status and ticket code
```

## 5. Cancel Flow

1. Find the booking (row lock). If it does not exist or is already cancelled, throw `InvalidInputException`.
2. Mark it `CANCELLED` and clear the ticket code.
3. If the booking was `CONFIRMED`:
    - If someone is waiting, the first waiting booking (oldest `created_at`) becomes `CONFIRMED` with a new ticket code. The seat count does not change, because the seat moves directly to that person.
    - If nobody is waiting, `available_seats` goes up by 1.
4. If the booking was only `WAITLISTED`, it just leaves the queue.
5. Commit the transaction (rollback on any error).

## 6. Concurrency Design

Two protections work together:

1. **`synchronized`** on `bookTicket` and `cancelBooking`: inside one running program, only one thread can run these methods at a time.
2. **Database transaction with `SELECT ... FOR UPDATE`**: the seat row is locked until the commit. Even if two programs used the same database, they could not take the same seat.

`ConcurrentBookingDemo` shows the difference:

| Part | Method | Result with 15 threads and 5 seats |
|---|---|---|
| 1 | `tryBookSeatUnsafe` (no lock, pause between read and write) | More tickets sold than seats (overbooking) |
| 2 | `bookTicket` (`synchronized` + transaction) | 5 confirmed, 10 waitlisted, no overbooking |

It uses `ExecutorService` (thread pool), a `Runnable` lambda for each user, `AtomicInteger` counters, `shutdown()` and `awaitTermination()`. It creates its own demo rows (`DEMO-E1`, `DEMO-E2`, `DEMO-U1` ...) and deletes them afterwards, so it can be run again and again.

## 7. Error Handling Strategy

- **Expected problems** (bad input, unknown event, duplicate booking, no seats) are **checked custom exceptions**. The caller must handle them, and `Main` prints the message.
- **Database problems** (`SQLException`) are wrapped by the services into a `RuntimeException` with a clear message. `Main` catches these in each menu loop, prints `[Database Error]` and returns to the menu.
- A duplicate email or ID in the database (`SQLIntegrityConstraintViolationException`) gets its own friendly message.
- Input is validated in `Main` (as soon as the user types it) and again in the services, so wrong data cannot reach the database.

## 8. Design Decisions (viva points)

| Question | Answer |
|---|---|
| Why DAO classes? | SQL stays in one layer. Services and `Main` do not contain SQL. |
| Why does `BookingService` contain its own SQL? | A booking changes several rows (seats, booking). They must succeed or fail together, so they run on one connection in one transaction. DAO methods open their own connection each time, which cannot be rolled back together. |
| Why `PreparedStatement`? | It prevents SQL injection and handles quotes and types safely. |
| Why try-with-resources? | Connections, statements and result sets close automatically, even when an error happens. |
| Why is the password in an environment variable? | Passwords must never be committed to GitHub. |
| Why random booking IDs like `B-1A2B3C4D`? | IDs stay unique after a restart. A counter that starts from 1 again would repeat old IDs. |
| Why does the waiting list use the database? | It survives a restart, and `ORDER BY created_at` keeps it first in, first out. |
| Why a venue table separate from events? | Many events can use the same venue. `VenueService` reuses a venue with the same name, city and capacity. |

## 9. Limitations

- No login or role checks.
- One ticket per booking, and one active booking per user per event.
- No payment, email or SMS.