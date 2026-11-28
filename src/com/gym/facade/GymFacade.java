package com.gym.facade;

import com.gym.core.GymSystem;
import com.gym.exception.MembershipExpiredException;
import com.gym.exception.SlotUnavailableException;
import com.gym.factory.MembershipPlanFactory;
import com.gym.model.Admin;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.Payment;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;
import com.gym.pricing.PricingStrategy;
import com.gym.pricing.RegularPricing;
import com.gym.pricing.SeniorPricing;
import com.gym.pricing.StudentPricing;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class GymFacade {
    private final GymSystem system = GymSystem.getInstance();

    public List<Member> getMembers() { return system.getMembers(); }
    public List<Trainer> getTrainers() { return system.getTrainers(); }
    public List<Admin> getAdmins() { return system.getAdmins(); }

    public List<String> getPlanTypes() { return MembershipPlanFactory.PLAN_TYPES; }

    public double getPlanPrice(String planType) {
        return MembershipPlanFactory.createPlan(planType).getPrice();
    }

    public List<PricingStrategy> getPricingOptions() {
        return List.of(new RegularPricing(), new StudentPricing(), new SeniorPricing());
    }

    public Member registerMember(String name, String email, String contact, String planType) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required.");
        }
        Member member = new Member(system.getIds().next("M"), name.trim(), email.trim(), contact.trim());
        MembershipPlan plan = MembershipPlanFactory.createPlan(planType);
        system.getMembershipService().registerMember(member, plan);
        system.addMember(member);
        return member;
    }

    public void deleteMember(Member member) {
        List<Session> theirSessions = new ArrayList<>(getSessionsOf(member));
        List<Session> toRelease = theirSessions.stream()
                .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                .collect(Collectors.toList());
        system.getStore().deleteMember(member, toRelease);

        for (Session s : theirSessions) {
            s.getTrainer().getAssignedSessions().remove(s);
            system.getBookingService().getSessions().remove(s);
        }
        for (Session s : toRelease) {
            s.getTrainer().addAvailability(s.getSlot());
        }
        system.getAttendanceService().getAllRecords().removeIf(r -> r.getMember() == member);
        system.getMembers().remove(member);
    }

    public void addSlot(Trainer trainer, String slot) {
        if (trainer.getAvailability().contains(slot)) {
            return;
        }
        system.getStore().addSlot(trainer, slot);
        trainer.addAvailability(slot);
    }

    public void removeSlot(Trainer trainer, String slot) {
        system.getStore().removeSlot(trainer, slot);
        trainer.removeAvailability(slot);
    }

    public String getDataSourceStatus() {
        return system.getStore().getDescription();
    }

    public String getStartupWarning() {
        return system.getStartupWarning();
    }

    public void changePlan(Member member, String planType) {
        member.setMembershipPlan(MembershipPlanFactory.createPlan(planType));
    }

    public Payment payMembership(Member member, PricingStrategy pricing) {
        return system.getMembershipService().payForPlan(member, pricing);
    }

    public boolean isMembershipActive(Member member) {
        return system.getMembershipService().validateMembership(member);
    }

    public AttendanceRecord checkIn(Member member) throws MembershipExpiredException {
        system.getMembershipService().checkAccess(member);
        return system.getAttendanceService().recordAttendance(member);
    }

    public Session bookSession(Member member, Trainer trainer, String slot)
            throws MembershipExpiredException, SlotUnavailableException {
        system.getMembershipService().checkAccess(member);
        return system.getBookingService().requestBooking(member, trainer, slot);
    }

    public void confirmSession(Session session) {
        system.getBookingService().confirmSession(session);
    }

    public List<Session> getSessionsOf(Member member) {
        return system.getBookingService().getSessions().stream()
                .filter(s -> s.getMember() == member)
                .collect(Collectors.toList());
    }

    public List<AttendanceRecord> getClientAttendance(Trainer trainer) {
        List<Member> clients = new ArrayList<>();
        for (Session s : trainer.getAssignedSessions()) {
            if (!clients.contains(s.getMember())) {
                clients.add(s.getMember());
            }
        }
        List<AttendanceRecord> records = new ArrayList<>();
        for (Member client : clients) {
            records.addAll(client.getAttendanceRecords());
        }
        return records;
    }

    public List<AttendanceRecord> getAllAttendance() {
        return system.getAttendanceService().getAllRecords();
    }

    public String generateReport() {
        return system.getAttendanceService().generateReport(system.getMembers());
    }
}
