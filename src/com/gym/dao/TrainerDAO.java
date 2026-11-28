package com.gym.dao;

import com.gym.model.Trainer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TrainerDAO {

    public List<Trainer> findAll(Connection conn) throws SQLException {
        Map<String, Trainer> trainers = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT id, name, email, contact FROM trainers ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                trainers.put(rs.getString("id"), new Trainer(rs.getString("id"), rs.getString("name"),
                        rs.getString("email"), rs.getString("contact")));
            }
        }

        try (PreparedStatement ps = conn.prepareStatement("SELECT trainer_id, slot FROM trainer_slots");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Trainer t = trainers.get(rs.getString("trainer_id"));
                if (t != null) {
                    t.addAvailability(rs.getString("slot"));
                }
            }
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT trainer_id, message FROM notifications ORDER BY created_at, id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Trainer t = trainers.get(rs.getString("trainer_id"));
                if (t != null) {
                    t.getNotifications().add(rs.getString("message"));
                }
            }
        }
        return new ArrayList<>(trainers.values());
    }

    public void insertSlot(Connection conn, String trainerId, String slot) throws SQLException {
        String sql = "INSERT INTO trainer_slots (trainer_id, slot) VALUES (?, ?) ON CONFLICT DO NOTHING";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trainerId);
            ps.setString(2, slot);
            ps.executeUpdate();
        }
    }

    public void deleteSlot(Connection conn, String trainerId, String slot) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM trainer_slots WHERE trainer_id = ? AND slot = ?")) {
            ps.setString(1, trainerId);
            ps.setString(2, slot);
            ps.executeUpdate();
        }
    }

    public void insertNotification(Connection conn, String trainerId, String message) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO notifications (trainer_id, message) VALUES (?, ?)")) {
            ps.setString(1, trainerId);
            ps.setString(2, message);
            ps.executeUpdate();
        }
    }
}
