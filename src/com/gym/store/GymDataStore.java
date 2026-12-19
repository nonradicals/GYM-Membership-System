package com.gym.store;

import com.gym.core.GymSystem;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.Payment;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;

import java.util.List;

public interface GymDataStore {
    String getDescription();
    void loadInto(GymSystem system);

    void updateProfile(Member member);
    void saveNewMember(Member member);
    void savePayment(Member member, Payment payment);
    void deleteMember(Member member, List<Session> sessionsToRelease);

    void saveAttendance(AttendanceRecord record);

    void saveBooking(Session session);
    void updateSessionStatus(Session session, SessionStatus newStatus);

    void addSlot(Trainer trainer, String slot);
    void removeSlot(Trainer trainer, String slot);
    void saveNotification(Trainer trainer, String message);
}
