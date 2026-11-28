package com.gym.observer;

import com.gym.exception.DataAccessException;
import com.gym.model.Session;
import com.gym.model.Trainer;
import com.gym.store.GymDataStore;

public class NotificationRecorder implements BookingListener {
    private final GymDataStore store;

    public NotificationRecorder(GymDataStore store) {
        this.store = store;
    }

    @Override
    public void onSessionBooked(Session session) {
        try {
            store.saveNotification(session.getTrainer(), Trainer.bookingMessage(session));
        } catch (DataAccessException e) {
            // The booking itself is already saved; a missing notification row shouldn't undo it.
            System.err.println("Notification not saved: " + e.getMessage());
        }
    }
}
