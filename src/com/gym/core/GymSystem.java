package com.gym.core;

import com.gym.factory.MembershipPlanFactory;
import com.gym.model.Admin;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.MembershipStatus;
import com.gym.model.Trainer;
import com.gym.service.AttendanceService;
import com.gym.service.BookingService;
import com.gym.service.MembershipService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class GymSystem {
    private static GymSystem instance;

    private final IdGenerator ids = new IdGenerator();
    private final List<Member> members = new ArrayList<>();
    private final List<Trainer> trainers = new ArrayList<>();
    private final List<Admin> admins = new ArrayList<>();

    private final MembershipService membershipService = new MembershipService(ids);
    private final BookingService bookingService = new BookingService(ids);
    private final AttendanceService attendanceService = new AttendanceService(ids);

    private GymSystem() {
        loadSampleData();
    }

    public static GymSystem getInstance() {
        if (instance == null) {
            instance = new GymSystem();
        }
        return instance;
    }

    public IdGenerator getIds() { return ids; }
    public List<Member> getMembers() { return members; }
    public List<Trainer> getTrainers() { return trainers; }
    public List<Admin> getAdmins() { return admins; }
    public MembershipService getMembershipService() { return membershipService; }
    public BookingService getBookingService() { return bookingService; }
    public AttendanceService getAttendanceService() { return attendanceService; }

    public void addMember(Member member) { members.add(member); }

    public void addTrainer(Trainer trainer) {
        trainers.add(trainer);
        bookingService.addListener(trainer);
    }

    private void loadSampleData() {
        admins.add(new Admin(ids.next("A"), "Front Desk Admin", "admin@gym.local", "0917-000-0001"));

        Trainer maria = new Trainer(ids.next("T"), "Maria Santos", "maria@gym.local", "0917-111-1111");
        maria.addAvailability("Mon 6:00 AM");
        maria.addAvailability("Wed 6:00 AM");
        maria.addAvailability("Fri 6:00 AM");
        addTrainer(maria);

        Trainer carlo = new Trainer(ids.next("T"), "Carlo Reyes", "carlo@gym.local", "0917-222-2222");
        carlo.addAvailability("Tue 5:00 PM");
        carlo.addAvailability("Thu 5:00 PM");
        carlo.addAvailability("Sat 9:00 AM");
        addTrainer(carlo);

        Member juan = new Member(ids.next("M"), "Juan Dela Cruz", "juan@mail.com", "0918-123-4567");
        MembershipPlan juanPlan = MembershipPlanFactory.createPlan("Quarterly");
        juan.setMembershipPlan(juanPlan);
        juanPlan.activate(LocalDate.now().minusDays(20));
        juan.setStatus(MembershipStatus.ACTIVE);
        addMember(juan);
        attendanceService.addHistoricalRecord(juan, LocalDateTime.now().minusDays(3).withHour(7).withMinute(15));
        attendanceService.addHistoricalRecord(juan, LocalDateTime.now().minusDays(1).withHour(18).withMinute(40));

        // Expired on purpose so the "access denied, renew" path can be tried.
        Member ana = new Member(ids.next("M"), "Ana Lim", "ana@mail.com", "0919-765-4321");
        MembershipPlan anaPlan = MembershipPlanFactory.createPlan("Monthly");
        ana.setMembershipPlan(anaPlan);
        anaPlan.activate(LocalDate.now().minusMonths(2));
        ana.setStatus(MembershipStatus.EXPIRED);
        addMember(ana);
        attendanceService.addHistoricalRecord(ana, LocalDateTime.now().minusDays(40).withHour(6).withMinute(5));
    }
}
