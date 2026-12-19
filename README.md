# Gym Membership System

## Student Information

**Ashley C. Cabreros**

Masters in Information Technology, Year 1

## Project Overview

Small gyms often keep payments, attendance and bookings in separate spreadsheets or paper logs. At the front desk, that makes it difficult to tell whether a member has paid or whether a trainer is available. This desktop application brings those records together and checks membership validity before recording a visit.

- **Members** register, pay for a plan, renew, check in and request training sessions.
- **Trainers** publish available slots, review requests and check client attendance.
- **Front-desk admins** manage members, review payments and export attendance reports.

[Presentation walkthrough](docs/walkthrough.md)

## Project Objectives
- Let members register for a plan, pay, and renew it.
- Check membership status automatically before letting someone into the gym.
- Let members book sessions with a trainer based on real availability.
- Keep a record of member attendance over time.
- Give admins a way to see attendance data and generate reports.

## Features

- Registration checks for duplicate emails and usernames, validates Philippine mobile numbers and requires matching passwords. Three incorrect login attempts trigger a 30-second lockout.
- Members can save a plain-text receipt after payment or from payment history. The gym access page shows a 16-week check-in grid and weekly streak.
- Admins can search, edit and delete members. Changing a plan preserves the paid period. The new plan applies to the next payment.
- Admins can print receipts, review payment totals and export members, payments and attendance as CSV. The dashboard charts the last seven days of visits.
- Sign in as a member, trainer, or admin with a username and password. New members can create an account from the login screen.
- Switch between light and dark mode with the sun or moon button. The app remembers your choice across sessions.
- Membership registration and payment, which activates the plan.
- Three plan types (Monthly, Quarterly, Annual) and three pricing options (Regular, Student, Senior).
- Membership validation on gym entry. Expired members get denied and have to renew.
- Attendance logging every time a member checks in.
- Session booking between members and trainers. Trainers can confirm or decline requests. A decline reopens the slot.
- Attendance reports for admins, and per-client attendance views for trainers.

## Technologies Used
- Java 17 or later, OOP
- JavaFX 21 for the GUI (jars are in `lib/javafx`, so nothing else to install)
- CSS for styling the JavaFX screens
- PostgreSQL database hosted on Supabase
- JDBC with the PostgreSQL driver (`lib/postgresql-42.7.4.jar`)
- Diagrams done in Mermaid (Use Case, Class, ERD) and draw.io (Sequence, Activity)

## Software Design

JavaFX views call `GymFacade`, which coordinates membership, attendance, booking and reporting services. The services use the `GymDataStore` interface. In database mode, `JdbcDataStore` calls the DAO classes, which execute SQL against PostgreSQL. In offline mode, `InMemoryDataStore` supplies sample records. `AuthService` reads local login files in both modes.

### Object-oriented principles

| Principle | Example |
|---|---|
| Encapsulation | `MembershipPlan` keeps dates private and updates them through methods such as `activate()` and `extend()`. |
| Inheritance | `Member`, `Trainer` and `Admin` inherit identity and contact fields from `Person`. |
| Abstraction | `MembershipPlan` defines the price, duration and perks each plan must provide. |
| Polymorphism | `MembershipService` calls `PricingStrategy.apply()` for any discount type. Each plan supplies its own price through `getPrice()`. |

### Design patterns

| Pattern | Class(es) | What it does in the system |
|---|---|---|
| Singleton | `GymSystem` | Only one instance holds all the members, trainers and services, so every screen sees the same data. |
| Factory | `MembershipPlanFactory` | Creates a `MonthlyPlan`, `QuarterlyPlan` or `AnnualPlan` from a plan name, so the UI never uses `new` on a plan directly. |
| Strategy | `PricingStrategy`, `RegularPricing`, `StudentPricing`, `SeniorPricing` | The discount is picked at payment time without changing the payment code. |
| Observer | `BookingListener`, `BookingService`, `Trainer`, `NotificationRecorder` | When a member books, `BookingService` notifies its listeners and the right trainer gets a notification. |
| Facade | `GymFacade` | The JavaFX screens only talk to this one class instead of all the services. |
| Singleton | `DatabaseConnection` | One shared JDBC connection, read from `db.properties`. |
| Null Object | `InMemoryDataStore` | If there's no database configured, the app uses this store. Its save methods do nothing, so the rest of the code doesn't need `if (database != null)` checks everywhere. |

The data access objects (DAOs) separate SQL from business logic. Each `...DAO` class has the SQL (CRUD with `PreparedStatement`) for one table. `JdbcDataStore` uses the DAOs and wraps the operations that touch more than one table (payment + membership update, booking + removing the slot, deleting a member) in a **transaction** with `commit()` / `rollback()`.

## Project Structure
```
GYM Membership System/
├── README.md
├── run.bat                     # Builds and runs the app (Windows)
├── db.properties.example       # Template for the database login (copy to db.properties)
├── .gitignore
├── database/
│   ├── schema.sql              # Tables (created automatically on first run)
│   └── seed.sql                # Sample data (inserted when the tables are empty)
├── lib/
│   ├── javafx/                 # JavaFX 21 Windows jars
│   └── postgresql-42.7.4.jar   # JDBC driver
├── src/com/gym/
│   ├── Main.java               # Entry point, launches the JavaFX app
│   ├── model/                  # Person, Member, Trainer, Admin, plans, Session, Payment, AttendanceRecord
│   ├── service/                # AuthService, ReportExportService, MembershipService, BookingService, AttendanceService
│   ├── core/                   # GymSystem (Singleton), IdGenerator
│   ├── facade/                 # GymFacade
│   ├── factory/                # MembershipPlanFactory
│   ├── pricing/                # PricingStrategy + implementations
│   ├── observer/               # BookingListener
│   ├── exception/              # AuthenticationException, MembershipExpiredException, SlotUnavailableException, DataAccessException
│   ├── db/                     # DatabaseConnection (Singleton), DatabaseInitializer
│   ├── dao/                    # MemberDAO, PaymentDAO, SessionDAO, AttendanceDAO, TrainerDAO, AdminDAO
│   ├── store/                  # GymDataStore + JdbcDataStore / InMemoryDataStore
│   └── ui/                     # LoginView, DashboardShell, Exports, role views, Theme, Icons, Moments, style.css
└── docs/
    ├── project-brief.png
    ├── reports/                # Weekly progress reports (PDF)
    ├── screenshots/            # Screenshots of the app
    └── uml/                    # UML diagram files
```

## Installation and Setup

```powershell
git clone https://github.com/nonradicals/GYM-Membership-System.git
cd GYM-Membership-System
```

Install JDK 17 or later. On Windows, set `JAVA_HOME` to your JDK folder if you have multiple Java versions installed. JavaFX and the PostgreSQL driver are already included in `lib/`.

**1. Database (optional).** Copy `db.properties.example` to `db.properties` and fill in your Supabase details (Supabase dashboard, then **Connect**, then **Session pooler**). On the first run the app creates the tables from `database/schema.sql` and adds the sample data by itself. If there's no `db.properties` or the database can't be reached, the app still runs in **offline mode** with sample data, but changes to gym records are lost on exit. Local login credentials persist separately. The login screen shows which mode it's in.

For manual initialization, run [schema.sql](database/schema.sql) in the Supabase SQL editor before startup. The app runs this script automatically and loads [seed.sql](database/seed.sql) only when the members table is empty. If an older demo database lacks account A002, run [add-operations-admin.sql](database/add-operations-admin.sql) once and restart the app. Keep `db.properties` private.

**2. Run it.** The easiest way on Windows is to double-click `run.bat`. It compiles everything into `bin/` and opens the app.

**3. Check the build.** From PowerShell, run `.\tests\run.ps1` to compile and exercise the offline workflows in a temporary directory. The checks use fictional accounts and leave your database and local logins untouched.

**Manual build with Bash** (use JavaFX libraries for your platform, as the bundled jars target Windows)
```bash
# compile
javac -encoding UTF-8 --module-path lib/javafx --add-modules javafx.controls -cp lib/postgresql-42.7.4.jar -d bin $(find src -name "*.java")
cp src/com/gym/ui/style.css bin/com/gym/ui/

# run (on Windows use ; instead of : in the -cp list)
java --module-path lib/javafx --add-modules javafx.controls -cp "bin:lib/postgresql-42.7.4.jar" com.gym.Main
```

### Demo accounts

Select the matching role, enter the username and password, then click **Log in**.

| Role | Username | Password | Try this |
|---|---|---|---|
| Member | `juan` | `juan123` | Check in and book a training session. |
| Member | `ana` | `ana123` | Try entering with an expired plan, then renew. |
| Trainer | `maria` | `maria123` | Review bookings and notifications. |
| Trainer | `carlo` | `carlo123` | Add an available time slot. |
| Admin | `admin` | `admin123` | Review member records and attendance logs. |
| Admin | `ops` | `ops123` | Generate an attendance report. |

> **Demo only.** `AuthService` creates `demo-accounts.txt` in the working directory if it is missing. The repository includes only the six fictional accounts above. New logins go into Git-ignored `local-accounts.txt`. Both files use plain text, so use fictional passwords only. In offline mode, a saved login can outlast its associated member record.

With fresh sample data:
- **Juan Dela Cruz** has an active Quarterly plan.
- **Ana Lim** has an expired Monthly plan, which is useful for testing the "access denied, please renew" flow.
- Trainers **Maria Santos** and **Carlo Reyes** already have open slots.

## Progress
**Update 1 (Oct 24 - Nov 6):** JavaFX GUI with separate Member, Trainer and Admin dashboards. Applied the Singleton, Factory, Strategy, Observer and Facade patterns. Added custom exceptions for expired memberships and taken slots. This version stored data in memory.

**Update 2 (Nov 7 - Nov 13):** Connected the system to a PostgreSQL database on Supabase through JDBC. Added DAO classes with CRUD, transactions for multi-step saves, automatic table creation, admin member delete, and an offline fallback (Null Object) for when there's no database.

**Update 3** added receipts, CSV exports, member editing, booking declines, role-based sign-in, member registration with login credentials, and a shared dashboard layout with sidebar navigation. The Windows launcher now checks `JAVA_HOME` before using Java from the system path.

## Screenshots

These screens use offline sample data. Select an image for the full-size view.

| Workflow | Dark mode | Light mode |
|---|---|---|
| Sign in | ![Sign in in dark mode](docs/screenshots/update3/login-dark.png) | ![Sign in in light mode](docs/screenshots/update3/login-light.png) |
| Membership and payments | ![Membership and payments in dark mode](docs/screenshots/update3/member-dark.png) | ![Membership and payments in light mode](docs/screenshots/update3/member-light.png) |
| Gym access | ![Gym access in dark mode](docs/screenshots/update3/access-dark.png) | ![Gym access in light mode](docs/screenshots/update3/access-light.png) |
| Request a session | ![Request a session in dark mode](docs/screenshots/update3/booking-dark.png) | ![Request a session in light mode](docs/screenshots/update3/booking-light.png) |
| Trainer bookings | ![Trainer bookings in dark mode](docs/screenshots/update3/trainer-dark.png) | ![Trainer bookings in light mode](docs/screenshots/update3/trainer-light.png) |
| Manage members | ![Manage members in dark mode](docs/screenshots/update3/admin-dark.png) | ![Manage members in light mode](docs/screenshots/update3/admin-light.png) |
| Payment ledger | ![Payment ledger in dark mode](docs/screenshots/update3/payments-dark.png) | ![Payment ledger in light mode](docs/screenshots/update3/payments-light.png) |
| Attendance report | ![Attendance report in dark mode](docs/screenshots/update3/reports-dark.png) | ![Attendance report in light mode](docs/screenshots/update3/reports-light.png) |

## UML Diagrams

### Use Case Diagram
Actors are Member, Trainer, and Admin. Covers registering a membership, paying, renewing, getting gym access, booking a session, setting availability, confirming a session, and tracking/monitoring attendance plus reports.

```mermaid
flowchart LR
    Member([Member])
    Trainer([Trainer])
    Admin([Admin])

    subgraph System["Gym Membership System"]
        Login(["Sign in with role, username and password"])
        UC1(["Register Membership"])
        UC2(["Make Payment"])
        UC3(["Renew Membership Plan"])
        UC4(["Request Gym Access"])
        UC5(["Book Training Session"])
        UC6(["Set Availability"])
        UC7(["Confirm or Decline Session"])
        UC8(["View Client Attendance"])
        UC9(["Track Attendance"])
        UC10(["Monitor Attendance Logs"])
        UC11(["Generate Reports"])
        Edit(["Manage members"])
        Export(["Export CSV"])
        Receipt(["Save receipt"])
        Print(["Print receipt"])
    end

    Member --> Login
    Trainer --> Login
    Admin --> Login
    Member --> UC1
    Member --> UC3
    Member --> UC4
    Member --> UC5
    Member --> UC9

    Trainer --> UC6
    Trainer --> UC7
    Trainer --> UC8

    Admin --> UC10
    Admin --> UC11
    Admin --> Edit
    Admin --> Export
    Admin --> Print
    Member --> Receipt
    Member --> UC2

    UC3 -. includes .-> UC2
    UC5 -. sends request .-> UC7
```
Source file: [docs/uml/use-case-diagram.mmd](docs/uml/use-case-diagram.mmd)

### Class Diagram
`Member`, `Trainer` and `Admin` extend an abstract `Person`, and the three plan types extend an abstract `MembershipPlan`. The design patterns are marked with stereotypes. The database layer (`GymDataStore`, `JdbcDataStore`, the DAOs and `DatabaseConnection`) was added in Update 2.

```mermaid
classDiagram
    class Person {
        <<abstract>>
        -String id
        -String name
        -String email
        -String contactNumber
        +getRole()* String
    }
    class Member {
        -MembershipStatus status
        +hasActiveMembership() boolean
        +addPayment(payment) void
        +addAttendanceRecord(record) void
    }
    class Trainer {
        -List~String~ availability
        -List~String~ notifications
        +addAvailability(slot) void
        +onSessionBooked(session) void
    }
    class Admin

    class MembershipPlan {
        <<abstract>>
        -LocalDate startDate
        -LocalDate endDate
        +getPlanName()* String
        +getDurationMonths()* int
        +getPrice()* double
        +activate(date) void
        +extend() void
        +isActive() boolean
    }
    class MonthlyPlan
    class QuarterlyPlan
    class AnnualPlan

    class MembershipPlanFactory {
        <<Factory>>
        +createPlan(type)$ MembershipPlan
    }

    class PricingStrategy {
        <<interface>>
        +apply(basePrice) double
        +getName() String
    }
    class RegularPricing
    class StudentPricing
    class SeniorPricing

    class BookingListener {
        <<interface>>
        +onSessionBooked(session) void
    }

    class Session {
        -String sessionId
        -String slot
        -SessionStatus status
        +confirm() void
    }
    class Payment {
        -String paymentId
        -double amount
        -String pricingType
        +process() boolean
    }
    class AttendanceRecord {
        -String recordId
        -LocalDateTime timestamp
    }

    class GymSystem {
        <<Singleton>>
        -GymSystem instance$
        +getInstance()$ GymSystem
    }
    class AuthenticationException
    class ReportExportService {
        +membersCsv(members, isActive) String
        +paymentsCsv(payments) String
        +attendanceCsv(records) String
        +receipt(member, payment) String
    }
    class DashboardShell
    class Theme
    class Exports
    DashboardShell ..> Theme
    AdminView --> DashboardShell
    TrainerView --> DashboardShell
    MemberView --> DashboardShell
    AdminView ..> Exports
    MemberView ..> Exports
    GymFacade --> ReportExportService
    AuthService ..> AuthenticationException
    class AuthService {
        +authenticate(role, username, password) String
        +isUsernameTaken(username) boolean
        +addAccount(role, username, password, accountId)
    }
    GymFacade --> AuthService : verifies credentials
    class GymFacade {
        <<Facade>>
        +editMember(member, name, email, contact, planType) void
        +login(role, username, password) Person
        +registerMemberWithLogin(...) Member
        +registerMember(...) Member
        +payMembership(member, pricing) Payment
        +checkIn(member) AttendanceRecord
        +bookSession(member, trainer, slot) Session
        +generateReport() String
    }
    class MembershipService {
        +payForPlan(member, pricing) Payment
        +checkAccess(member) void
    }
    class BookingService {
        -List~BookingListener~ listeners
        +addListener(listener) void
        +declineSession(session) void
        +requestBooking(member, trainer, slot) Session
    }
    class AttendanceService {
        +recordAttendance(member) AttendanceRecord
        +generateReport(members) String
    }

    class GymDataStore {
        <<interface>>
        +loadInto(system) void
        +updateProfile(member) void
        +saveNewMember(member) void
        +savePayment(member, payment) void
        +saveBooking(session) void
        +saveAttendance(record) void
        +deleteMember(member, sessions) void
    }
    class JdbcDataStore {
        -inTransaction(action, work) void
    }
    class InMemoryDataStore {
        <<Null Object>>
    }
    class DatabaseConnection {
        <<Singleton>>
        -Connection connection
        +getInstance()$ DatabaseConnection
        +getConnection() Connection
    }
    class MemberDAO {
        +insert(conn, member) void
        +findAll(conn) List~Member~
        +updateMembership(conn, member) void
        +delete(conn, id) void
    }
    class PaymentDAO
    class SessionDAO
    class AttendanceDAO
    class TrainerDAO
    class AdminDAO
    class NotificationRecorder

    GymDataStore <|.. JdbcDataStore
    GymDataStore <|.. InMemoryDataStore
    GymSystem --> GymDataStore : store
    JdbcDataStore --> DatabaseConnection
    JdbcDataStore --> MemberDAO
    JdbcDataStore --> PaymentDAO
    JdbcDataStore --> SessionDAO
    JdbcDataStore --> AttendanceDAO
    JdbcDataStore --> TrainerDAO
    JdbcDataStore --> AdminDAO
    BookingListener <|.. NotificationRecorder
    NotificationRecorder --> GymDataStore : saves to

    Person <|-- Member
    Person <|-- Trainer
    Person <|-- Admin
    BookingListener <|.. Trainer

    MembershipPlan <|-- MonthlyPlan
    MembershipPlan <|-- QuarterlyPlan
    MembershipPlan <|-- AnnualPlan
    MembershipPlanFactory ..> MembershipPlan : creates

    PricingStrategy <|.. RegularPricing
    PricingStrategy <|.. StudentPricing
    PricingStrategy <|.. SeniorPricing

    Member "1" --> "1" MembershipPlan : has
    Member "1" *-- "*" Payment : makes
    Member "1" *-- "*" AttendanceRecord : logs
    Trainer "1" --> "*" Session : conducts
    Session --> Member : bookedBy

    GymFacade --> GymSystem : uses
    GymSystem *-- MembershipService
    GymSystem *-- BookingService
    GymSystem *-- AttendanceService
    BookingService o-- BookingListener : notifies
    MembershipService ..> PricingStrategy : uses
```
Source file: [docs/uml/class-diagram.mmd](docs/uml/class-diagram.mmd)

### Sequence Diagram
Walks through the main flow: sign-up, payment, access validation, attendance logging, session booking, and reporting.

![Sequence Diagram](docs/uml/sequence-diagram.png)

### Activity Diagram
Shows the workflow across Member, System, Trainer, and Admin, including the decision point for granting/denying gym access and the renewal path when a membership has expired.

![Activity Diagram](docs/uml/activity-diagram.png)

### Entity Relationship Diagram

The [database schema](database/schema.sql) defines eight tables. Admins have no foreign keys. Login credentials are stored outside PostgreSQL. See the [diagram source](docs/uml/erd.mmd).

```mermaid
erDiagram
    members ||--o{ payments : makes
    members ||--o{ attendance : records
    members ||--o{ sessions : requests
    trainers ||--o{ sessions : handles
    trainers ||--o{ trainer_slots : offers
    trainers ||--o{ notifications : receives
    admins {
        varchar id PK
        varchar name
        varchar email
        varchar contact
    }
    trainers {
        varchar id PK
        varchar name
        varchar email
        varchar contact
    }
    trainer_slots {
        varchar trainer_id PK, FK
        varchar slot PK
    }
    members {
        varchar id PK
        varchar name
        varchar email
        varchar contact
        varchar plan_type
        date start_date
        date end_date
        varchar status
    }
    payments {
        varchar id PK
        varchar member_id FK
        numeric amount
        varchar pricing_type
        date paid_on
        varchar status
    }
    sessions {
        varchar id PK
        varchar member_id FK
        varchar trainer_id FK
        varchar slot
        varchar status
    }
    attendance {
        varchar id PK
        varchar member_id FK
        timestamp checked_in_at
    }
    notifications {
        serial id PK
        varchar trainer_id FK
        varchar message
        timestamp created_at
    }
```

## Known Limitations

- This is a single-gym demo. The app records payments without processing real transactions.
- Passwords are plain text. Offline gym records reset on exit while local login files persist. An offline registration can therefore lose its member record.
- Sample data loads only when the members table is empty. Existing databases may lack newer demo records.
- Receipts are plain text. Reprints show the original payment amount and date alongside current member and plan details. Printing requires a configured printer.
- Deleting a member also deletes their payments, attendance and bookings.

## Future Improvements

- Store credentials with salted password hashes and link account changes to database transactions.
- Add online payments, emailed receipts and a permanent snapshot of each purchase.
- Offer mobile booking and support multiple gym locations.
