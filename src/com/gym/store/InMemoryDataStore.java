package com.gym.store;

import com.gym.core.GymSystem;
import com.gym.factory.MembershipPlanFactory;
import com.gym.model.Admin;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.MembershipStatus;
import com.gym.model.Payment;
import com.gym.model.PaymentStatus;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Null Object: used when no database is configured. Saves do nothing and the app runs on sample data.
public class InMemoryDataStore implements GymDataStore {

    @Override
    public String getDescription() { return "Offline mode (sample data, not saved)"; }

    @Override
    public void loadInto(GymSystem system) {
        system.getAdmins().add(new Admin("A001", "Front Desk Admin", "admin@gym.local", "0917-000-0001"));
        system.getAdmins().add(new Admin("A002", "Operations Admin", "ops@gym.local", "0917-000-0002"));

        Trainer maria = new Trainer("T001", "Maria Santos", "maria@gym.local", "0917-111-1111");
        maria.addAvailability("Mon 6:00 AM");
        maria.addAvailability("Wed 6:00 AM");
        maria.addAvailability("Fri 6:00 AM");
        system.addTrainer(maria);

        Trainer carlo = new Trainer("T002", "Carlo Reyes", "carlo@gym.local", "0917-222-2222");
        carlo.addAvailability("Tue 5:00 PM");
        carlo.addAvailability("Thu 5:00 PM");
        carlo.addAvailability("Sat 9:00 AM");
        system.addTrainer(carlo);

        Member juan = new Member("M001", "Juan Dela Cruz", "juan@mail.com", "0918-123-4567");
        MembershipPlan juanPlan = MembershipPlanFactory.createPlan("Quarterly");
        juanPlan.activate(LocalDate.now().minusDays(20));
        juan.setMembershipPlan(juanPlan);
        juan.setStatus(MembershipStatus.ACTIVE);
        juan.addPayment(new Payment("PAY001", 4000.00, "Regular", LocalDate.now().minusDays(20), PaymentStatus.COMPLETED));
        system.addMember(juan);

        Member ana = new Member("M002", "Ana Lim", "ana@mail.com", "0919-765-4321");
        MembershipPlan anaPlan = MembershipPlanFactory.createPlan("Monthly");
        anaPlan.activate(LocalDate.now().minusMonths(2));
        ana.setMembershipPlan(anaPlan);
        ana.setStatus(MembershipStatus.EXPIRED);
        ana.addPayment(new Payment("PAY002", 1275.00, "Student (15% off)", LocalDate.now().minusMonths(2), PaymentStatus.COMPLETED));
        system.addMember(ana);

        system.restoreAttendance(new AttendanceRecord("ATT001", juan, LocalDateTime.now().minusDays(3).withHour(7).withMinute(15)));
        system.restoreAttendance(new AttendanceRecord("ATT002", juan, LocalDateTime.now().minusDays(1).withHour(18).withMinute(40)));
        system.restoreAttendance(new AttendanceRecord("ATT003", ana, LocalDateTime.now().minusDays(40).withHour(6).withMinute(5)));
    }

    @Override public void updateProfile(Member member) { }
    @Override public void saveNewMember(Member member) { }
    @Override public void savePayment(Member member, Payment payment) { }
    @Override public void deleteMember(Member member, List<Session> sessionsToRelease) { }
    @Override public void saveAttendance(AttendanceRecord record) { }
    @Override public void saveBooking(Session session) { }
    @Override public void updateSessionStatus(Session session, SessionStatus newStatus) { }
    @Override public void addSlot(Trainer trainer, String slot) { }
    @Override public void removeSlot(Trainer trainer, String slot) { }
    @Override public void saveNotification(Trainer trainer, String message) { }
}
