package com.gym.dao;

import com.gym.model.Member;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SessionDAO {

    public void insert(Connection conn, Session session) throws SQLException {
        String sql = "INSERT INTO sessions (id, member_id, trainer_id, slot, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, session.getSessionId());
            ps.setString(2, session.getMember().getId());
            ps.setString(3, session.getTrainer().getId());
            ps.setString(4, session.getSlot());
            ps.setString(5, session.getStatus().name());
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection conn, String sessionId, SessionStatus status) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE sessions SET status = ? WHERE id = ? AND status = 'REQUESTED'")) {
            ps.setString(1, status.name());
            ps.setString(2, sessionId);
            if (ps.executeUpdate() != 1) throw new SQLException("Request no longer available.");
        }
    }

    public List<Session> findAll(Connection conn, Map<String, Member> members, Map<String, Trainer> trainers)
            throws SQLException {
        List<Session> sessions = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id, member_id, trainer_id, slot, status FROM sessions ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Member member = members.get(rs.getString("member_id"));
                Trainer trainer = trainers.get(rs.getString("trainer_id"));
                if (member == null || trainer == null) {
                    continue;
                }
                Session session = new Session(rs.getString("id"), member, trainer, rs.getString("slot"));
                SessionStatus status = SessionStatus.valueOf(rs.getString("status"));
                if (status == SessionStatus.CONFIRMED) {
                    session.confirm();
                } else if (status == SessionStatus.CANCELLED) {
                    session.cancel();
                }
                sessions.add(session);
            }
        }
        return sessions;
    }
}
