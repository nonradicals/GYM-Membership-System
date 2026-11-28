# Gym Membership System

## Project Description
This is my capstone project, a Gym Membership System based on gyms like Anytime Fitness. Right now most small gyms handle memberships, payments, and attendance manually, through spreadsheets, paper logs, or just remembering who paid. That gets messy fast and makes it hard to tell who's actually allowed in the gym or who still owes a renewal. This system puts membership, payments, gym access, attendance, and trainer bookings in one place instead.

Who uses it:
- **Members** sign up, pay, renew when their plan expires, get access to the gym, and book sessions with a trainer.
- **Trainers** set their available time slots, confirm bookings, and check attendance for their own clients.
- **Admins** keep an eye on attendance across all members and pull reports.

## Objectives
- Let members register for a plan, pay, and renew it.
- Check membership status automatically before letting someone into the gym.
- Let members book sessions with a trainer based on real availability.
- Keep a record of member attendance over time.
- Give admins a way to see attendance data and generate reports.

## Key Features
- Membership registration and payment, which activates the plan.
- Three plan types (Monthly, Quarterly, Annual) and three pricing options (Regular, Student, Senior).
- Membership validation on gym entry. Expired members get denied and have to renew.
- Attendance logging every time a member checks in.
- Session booking between members and trainers. The trainer gets notified and confirms it.
- Attendance reports for admins, and per-client attendance views for trainers.

## Technology Stack
- Java 21, OOP
- JavaFX 21 for the GUI (jars are in `lib/javafx`, so nothing else to install)
- CSS for styling the JavaFX screens
- Diagrams done in Mermaid (Use Case, Class) and draw.io (Sequence, Activity)

## Design Patterns Used
| Pattern | Class(es) | What it does in the system |
|---|---|---|
| Singleton | `GymSystem` | Only one instance holds all the members, trainers and services, so every screen sees the same data. |
| Factory | `MembershipPlanFactory` | Creates a `MonthlyPlan`, `QuarterlyPlan` or `AnnualPlan` from a plan name, so the UI never uses `new` on a plan directly. |
| Strategy | `PricingStrategy`, `RegularPricing`, `StudentPricing`, `SeniorPricing` | The discount is picked at payment time without changing the payment code. |
| Observer | `BookingListener`, `BookingService`, `Trainer` | When a member books, `BookingService` notifies its listeners and the right trainer gets a notification. |
| Facade | `GymFacade` | The JavaFX screens only talk to this one class instead of all the services. |

## Project Structure
```
GYM Membership System/
├── README.md
├── run.bat                     # Builds and runs the app (Windows)
├── .gitignore
├── lib/javafx/                 # JavaFX 21 jars
├── src/com/gym/
│   ├── Main.java               # Entry point, launches the JavaFX app
│   ├── model/                  # Person, Member, Trainer, Admin, plans, Session, Payment, AttendanceRecord
│   ├── service/                # MembershipService, BookingService, AttendanceService
│   ├── core/                   # GymSystem (Singleton), IdGenerator
│   ├── facade/                 # GymFacade
│   ├── factory/                # MembershipPlanFactory
│   ├── pricing/                # PricingStrategy + implementations
│   ├── observer/               # BookingListener
│   ├── exception/              # MembershipExpiredException, SlotUnavailableException
│   └── ui/                     # JavaFX screens + style.css
└── docs/
    ├── project-brief.png
    ├── reports/                # Weekly progress reports (PDF)
    ├── screenshots/            # Screenshots of the app
    └── uml/                    # UML diagram files
```

## Setup / Execution Instructions
You need a JDK 21 installed. JavaFX is already included in `lib/javafx`.

**Easiest way (Windows):** double-click `run.bat`. It compiles everything into `bin/` and opens the app.

**Manual way:**
```bash
# compile
javac --module-path lib/javafx --add-modules javafx.controls -d bin $(find src -name "*.java")
cp src/com/gym/ui/style.css bin/com/gym/ui/

# run
java --module-path lib/javafx --add-modules javafx.controls -cp bin com.gym.Main
```

The app starts with some sample data so you can try it right away:
- **Juan Dela Cruz** has an active Quarterly plan.
- **Ana Lim** has an expired Monthly plan, which is useful for testing the "access denied, please renew" flow.
- Trainers **Maria Santos** and **Carlo Reyes** already have open slots.

## Progress
**Update 1 (Oct 24 - Nov 6):** JavaFX GUI with separate Member, Trainer and Admin dashboards. Applied the Singleton, Factory, Strategy, Observer and Facade patterns. Added custom exceptions for expired memberships and taken slots. Data is still in memory for now.

**Update 2 (Nov 7 - Nov 13):** Connecting to a database through JDBC (planned).

## Screenshots
| | |
|---|---|
| ![Login](docs/screenshots/update1/01-login.png) | ![Member](docs/screenshots/update1/02-member-membership.png) |
| ![Access denied](docs/screenshots/update1/03-access-denied.png) | ![Trainer notifications](docs/screenshots/update1/07-trainer-notifications.png) |

## UML Diagrams

### Use Case Diagram
Actors are Member, Trainer, and Admin. Covers registering a membership, paying, renewing, getting gym access, booking a session, setting availability, confirming a session, and tracking/monitoring attendance plus reports.

```mermaid
flowchart LR
    Member([Member])
    Trainer([Trainer])
    Admin([Admin])

    subgraph System["Gym Membership System"]
        UC1(["Register Membership"])
        UC2(["Make Payment"])
        UC3(["Renew Membership Plan"])
        UC4(["Request Gym Access"])
        UC5(["Book Training Session"])
        UC6(["Set Availability"])
        UC7(["Confirm Session"])
        UC8(["View Client Attendance"])
        UC9(["Track Attendance"])
        UC10(["Monitor Attendance Logs"])
        UC11(["Generate Reports"])
    end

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

    UC1 -. includes .-> UC2
    UC3 -. includes .-> UC2
    UC5 -. includes .-> UC7
```
Source file: [docs/uml/use-case-diagram.mmd](docs/uml/use-case-diagram.mmd)

### Class Diagram
Updated for Update 1. `Member`, `Trainer` and `Admin` extend an abstract `Person`, and the three plan types extend an abstract `MembershipPlan`. The design patterns are marked with stereotypes.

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
    class GymFacade {
        <<Facade>>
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
        +requestBooking(member, trainer, slot) Session
    }
    class AttendanceService {
        +recordAttendance(member) AttendanceRecord
        +generateReport(members) String
    }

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
