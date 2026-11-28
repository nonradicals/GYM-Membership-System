package com.gym.service;

import com.gym.core.IdGenerator;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.store.GymDataStore;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AttendanceService {
    private final IdGenerator ids;
    private final GymDataStore store;
    private final List<AttendanceRecord> allRecords = new ArrayList<>();

    public AttendanceService(IdGenerator ids, GymDataStore store) {
        this.ids = ids;
        this.store = store;
    }

    public AttendanceRecord recordAttendance(Member member) {
        AttendanceRecord record = new AttendanceRecord(ids.next("ATT"), member, LocalDateTime.now().withNano(0));
        store.saveAttendance(record);
        member.addAttendanceRecord(record);
        allRecords.add(record);
        return record;
    }

    public void restore(AttendanceRecord record) {
        record.getMember().addAttendanceRecord(record);
        allRecords.add(record);
    }

    public List<AttendanceRecord> getAllRecords() { return allRecords; }

    public String generateReport(List<Member> members) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-8s %-22s %-10s %-9s %s%n", "ID", "Name", "Plan", "Status", "Visits"));
        sb.append("-".repeat(60)).append(System.lineSeparator());
        int total = 0;
        for (Member m : members) {
            int visits = m.getAttendanceRecords().size();
            total += visits;
            String plan = m.getMembershipPlan() == null ? "-" : m.getMembershipPlan().getPlanName();
            sb.append(String.format("%-8s %-22s %-10s %-9s %d%n", m.getId(), m.getName(), plan, m.getStatus(), visits));
        }
        sb.append("-".repeat(60)).append(System.lineSeparator());
        sb.append("Total members: ").append(members.size()).append("    Total visits: ").append(total);
        return sb.toString();
    }
}
