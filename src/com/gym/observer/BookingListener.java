package com.gym.observer;

import com.gym.model.Session;

public interface BookingListener {
    void onSessionBooked(Session session);
}
