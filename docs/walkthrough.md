# Gym Membership System presentation

## 1. Introduction

I'm Ashley C. Cabreros, a first-year Masters in Information Technology student. My project is a desktop Gym Membership System for members, trainers and front-desk staff.

## 2. Problem and scope

When attendance, payments and bookings live in separate logs, the front desk has to reconcile them before letting someone in. I'll follow one member from payment to check-in and booking, then show what the trainer and admin see. The app records payments for one gym. It does not charge a bank card.

## 3. Design

Show the [use cases, class diagram and database relationships](../README.md#uml-diagrams). Follow a booking from MemberView through GymFacade and BookingService to JdbcDataStore. Explain how saving the request and removing its slot in one transaction keeps the two records consistent. Show how the same payment method applies regular or discounted pricing.

## 4. Live demonstration

1. Check the data source on the login screen. Use fictional records. Enter a wrong password three times and explain the 30-second lock while showing the role selector and theme toggle.
2. Sign in as Juan. Show the current expiry, renew, save the receipt and open it. Compare the payment ID with the history row.
3. Check in under Gym access and point out the updated grid. Request an available session with Maria.
4. Sign in as Maria. Open Notifications and confirm the request under Bookings. Decline a second pending request and verify the slot reappears under Availability.
5. Sign in as admin. Find Juan, show the edit dialog, then open Payments. Select the payment and preview the receipt. Use Print to show the printer dialog and cancel unless a printout is needed. Export the CSV and compare totals.
6. Show Attendance logs and generate the report. Sign out and demonstrate invalid contact details before registering a fictional member.
7. In database mode, restart and find the new record. In offline mode, explain that only local logins persist and gym records reset.

## 5. Implementation

Show the JDK selection in run.bat, JavaFX styling in style.css and the interface shared by the JDBC and offline stores. Explain why local login files contain demo data only.

## 6. Repository walkthrough

Show installation, the six demo users, screenshots, diagrams, tests and limitations in the README. Keep private database settings off screen.

## 7. Challenges and lessons

Demonstrate how JAVA_HOME avoids starting Java 8 and how the data source indicator exposes offline fallback. Discuss one issue you encountered personally, how you diagnosed it and the check that confirmed the fix.

## 8. Conclusion

Return to the payment, attendance and booking records from the demonstration. Explain how they answer the front desk's original questions. Prioritize secure account storage, online payments and mobile booking as next steps.
