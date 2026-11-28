package com.gym.model;

import com.gym.observer.BookingListener;

import java.util.ArrayList;
import java.util.List;

public class Trainer extends Person implements BookingListener {
    private final List<String> availability = new ArrayList<>();
    private final List<Session> assignedSessions = new ArrayList<>();
    private final List<String> notifications = new ArrayList<>();

    public Trainer(String id, String name, String email, String contactNumber) {
        super(id, name, email, contactNumber);
    }

    public List<String> getAvailability() { return availability; }
    public void addAvailability(String slot) {
        if (!availability.contains(slot)) {
            availability.add(slot);
        }
    }
    public void removeAvailability(String slot) { availability.remove(slot); }

    public List<Session> getAssignedSessions() { return assignedSessions; }
    public void assignSession(Session session) { assignedSessions.add(session); }

    public List<String> getNotifications() { return notifications; }

    public static String bookingMessage(Session session) {
        return "New booking: " + session.getMember().getName() + " on " + session.getSlot();
    }

    @Override
    public void onSessionBooked(Session session) {
        if (session.getTrainer() == this) {
            notifications.add(bookingMessage(session));
        }
    }

    @Override
    public String getRole() { return "Trainer"; }
}
