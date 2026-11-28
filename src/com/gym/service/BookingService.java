package com.gym.service;

import com.gym.core.IdGenerator;
import com.gym.exception.SlotUnavailableException;
import com.gym.model.Member;
import com.gym.model.Session;
import com.gym.model.Trainer;
import com.gym.observer.BookingListener;

import java.util.ArrayList;
import java.util.List;

public class BookingService {
    private final IdGenerator ids;
    private final List<BookingListener> listeners = new ArrayList<>();
    private final List<Session> sessions = new ArrayList<>();

    public BookingService(IdGenerator ids) {
        this.ids = ids;
    }

    public void addListener(BookingListener listener) { listeners.add(listener); }
    public void removeListener(BookingListener listener) { listeners.remove(listener); }

    private void notifyListeners(Session session) {
        for (BookingListener listener : listeners) {
            listener.onSessionBooked(session);
        }
    }

    public boolean checkSlotAvailability(Trainer trainer, String slot) {
        return trainer.getAvailability().contains(slot);
    }

    public Session requestBooking(Member member, Trainer trainer, String slot) throws SlotUnavailableException {
        if (!checkSlotAvailability(trainer, slot)) {
            throw new SlotUnavailableException(slot + " is no longer available for " + trainer.getName() + ".");
        }
        Session session = new Session(ids.next("S"), member, trainer, slot);
        trainer.assignSession(session);
        trainer.removeAvailability(slot);
        sessions.add(session);
        notifyListeners(session);
        return session;
    }

    public void confirmSession(Session session) {
        session.confirm();
    }

    public List<Session> getSessions() { return sessions; }
}
