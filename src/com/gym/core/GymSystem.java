package com.gym.core;

import com.gym.db.DatabaseConnection;
import com.gym.exception.DataAccessException;
import com.gym.model.Admin;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.Session;
import com.gym.model.Trainer;
import com.gym.observer.NotificationRecorder;
import com.gym.service.AttendanceService;
import com.gym.service.BookingService;
import com.gym.service.MembershipService;
import com.gym.store.GymDataStore;
import com.gym.store.InMemoryDataStore;
import com.gym.store.JdbcDataStore;

import java.util.ArrayList;
import java.util.List;

public class GymSystem {
    private static GymSystem instance;

    private final List<Member> members = new ArrayList<>();
    private final List<Trainer> trainers = new ArrayList<>();
    private final List<Admin> admins = new ArrayList<>();

    private IdGenerator ids;
    private GymDataStore store;
    private MembershipService membershipService;
    private BookingService bookingService;
    private AttendanceService attendanceService;
    private String startupWarning;

    private GymSystem() {
        if (DatabaseConnection.isConfigured()) {
            try {
                init(new JdbcDataStore());
                return;
            } catch (DataAccessException e) {
                startupWarning = "Database unavailable, running offline. " + e.getMessage();
            }
        }
        init(new InMemoryDataStore());
    }

    public static GymSystem getInstance() {
        if (instance == null) {
            instance = new GymSystem();
        }
        return instance;
    }

    private void init(GymDataStore dataStore) {
        members.clear();
        trainers.clear();
        admins.clear();
        ids = new IdGenerator();
        store = dataStore;
        membershipService = new MembershipService(ids, store);
        bookingService = new BookingService(ids, store);
        attendanceService = new AttendanceService(ids, store);
        bookingService.addListener(new NotificationRecorder(store));

        store.loadInto(this);
        admins.forEach(a -> ids.observe(a.getId()));
        bookingService.getSessions().forEach(s -> ids.observe(s.getSessionId()));
        attendanceService.getAllRecords().forEach(r -> ids.observe(r.getRecordId()));
        members.forEach(m -> m.getPaymentHistory().forEach(p -> ids.observe(p.getPaymentId())));
    }

    public IdGenerator getIds() { return ids; }
    public GymDataStore getStore() { return store; }
    public String getStartupWarning() { return startupWarning; }
    public List<Member> getMembers() { return members; }
    public List<Trainer> getTrainers() { return trainers; }
    public List<Admin> getAdmins() { return admins; }
    public MembershipService getMembershipService() { return membershipService; }
    public BookingService getBookingService() { return bookingService; }
    public AttendanceService getAttendanceService() { return attendanceService; }

    public void addMember(Member member) {
        members.add(member);
        ids.observe(member.getId());
    }

    public void addTrainer(Trainer trainer) {
        trainers.add(trainer);
        ids.observe(trainer.getId());
        bookingService.addListener(trainer);
    }

    public void restoreSession(Session session) { bookingService.restore(session); }
    public void restoreAttendance(AttendanceRecord record) { attendanceService.restore(record); }
}
