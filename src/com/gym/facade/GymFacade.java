package com.gym.facade;

import com.gym.core.GymSystem;
import com.gym.exception.AuthenticationException;
import com.gym.exception.MembershipExpiredException;
import com.gym.exception.SlotUnavailableException;
import com.gym.factory.MembershipPlanFactory;
import com.gym.model.Admin;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.Payment;
import com.gym.model.Person;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;
import com.gym.pricing.PricingStrategy;
import com.gym.pricing.RegularPricing;
import com.gym.pricing.SeniorPricing;
import com.gym.pricing.StudentPricing;
import com.gym.service.AuthService;
import com.gym.service.ReportExportService;
import com.gym.service.ReportExportService.PaymentEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class GymFacade {
    private final GymSystem system = GymSystem.getInstance();
    private final AuthService auth = new AuthService();
    private final ReportExportService exports = new ReportExportService();

    /** Every payment in the gym, newest first, with the member who made it. */
    public List<PaymentEntry> getAllPayments() {
        List<PaymentEntry> all = new ArrayList<>();
        for (Member m : getMembers()) {
            for (Payment p : m.getPaymentHistory()) {
                all.add(new PaymentEntry(m, p));
            }
        }
        all.sort((a, b) -> b.payment().getDate().compareTo(a.payment().getDate()));
        return all;
    }

    public String exportMembersCsv() { return exports.membersCsv(getMembers(), this::isMembershipActive); }
    public String exportPaymentsCsv() { return exports.paymentsCsv(getAllPayments()); }
    public String exportAttendanceCsv() { return exports.attendanceCsv(getAllAttendance()); }
    public String receiptFor(Member member, Payment payment) { return exports.receipt(member, payment); }
    public String receiptFileName(Payment payment) { return exports.receiptFileName(payment); }


    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PH_MOBILE = Pattern.compile("^09\\d{9}$");
    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_.]{3,20}$");

    /** Checks the login and returns the matching member, trainer or admin. */
    public Person login(String role, String username, String password) throws AuthenticationException {
        String id = auth.authenticate(role, username, password);
        List<? extends Person> pool;
        switch (role) {
            case "Trainer": pool = getTrainers(); break;
            case "Admin":   pool = getAdmins(); break;
            default:        pool = getMembers(); break;
        }
        return pool.stream().filter(p -> p.getId().equals(id)).findFirst()
                .orElseThrow(() -> new AuthenticationException("Account " + id + " no longer exists. Ask the front desk.",
                        AuthenticationException.Field.NONE));
    }

    /**
     * Registers a member with a login after validating every field.
     * Throws IllegalArgumentException with a message naming the first problem found.
     */
    public Member registerMemberWithLogin(String name, String email, String contact, String planType,
                                          String username, String password, String confirm) {
        String digits = validateProfile(null, name, email, contact);
        if (username == null || !USERNAME.matcher(username.trim()).matches()) {
            throw new IllegalArgumentException("Username must be 3 to 20 letters, numbers, dots or underscores.");
        }
        if (auth.isUsernameTaken(username)) {
            throw new IllegalArgumentException("That username is taken.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        if (password.contains("|") || !password.equals(password.strip()) || password.lines().count() != 1) {
            throw new IllegalArgumentException("Avoid |, line breaks and spaces at the ends of your password.");
        }
        if (!password.equals(confirm)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        Member member = registerMember(name, email, digits, planType);
        auth.addAccount("Member", username, password, member.getId());
        return member;
    }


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
        // A deleted or offline member may still have a local login. Never reuse that ID.
        auth.getAccounts().forEach(account -> system.getIds().observe(account.accountId()));
        Member member = new Member(system.getIds().next("M"), name.trim(), email.trim(), contact.trim());
        MembershipPlan plan = MembershipPlanFactory.createPlan(planType);
        system.getMembershipService().registerMember(member, plan);
        system.addMember(member);
        return member;
    }

    private String validateProfile(Member current, String name, String email, String contact) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Enter a valid email address, like name@email.com.");
        }
        boolean emailUsed = getMembers().stream().anyMatch(m -> m != current && email.trim().equalsIgnoreCase(m.getEmail()));
        if (emailUsed) {
            throw new IllegalArgumentException("That email is already registered.");
        }
        String digits = contact == null ? "" : contact.replaceAll("[\\s-]", "");
        if (!PH_MOBILE.matcher(digits).matches()) {
            throw new IllegalArgumentException("Contact number must be an 11-digit mobile number starting with 09.");
        }
        if (name.trim().length() > 100 || email.trim().length() > 100) {
            throw new IllegalArgumentException("Name and email must each fit in 100 characters.");
        }
        return digits;
    }

    public void editMember(Member member, String name, String email, String contact, String planType) {
        String digits = validateProfile(member, name, email, contact);
        Member changes = new Member(member.getId(), name.trim(), email.trim(), digits);
        var plan = MembershipPlanFactory.createPlan(planType);
        var old = member.getMembershipPlan();
        plan.restore(old.getStartDate(), old.getEndDate());
        changes.setMembershipPlan(plan);
        system.getStore().updateProfile(changes);
        member.applyProfile(changes);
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

    public void declineSession(Session session) {
        system.getBookingService().declineSession(session);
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
            if (s.getStatus() != SessionStatus.CANCELLED && !clients.contains(s.getMember())) {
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
