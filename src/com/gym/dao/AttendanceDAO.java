package com.gym.dao;

import com.gym.model.AttendanceRecord;
import com.gym.model.Member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AttendanceDAO {

    public void insert(Connection conn, AttendanceRecord record) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO attendance (id, member_id, checked_in_at) VALUES (?, ?, ?)")) {
            ps.setString(1, record.getRecordId());
            ps.setString(2, record.getMember().getId());
            ps.setTimestamp(3, Timestamp.valueOf(record.getTimestamp()));
            ps.executeUpdate();
        }
    }

    public List<AttendanceRecord> findAll(Connection conn, Map<String, Member> members) throws SQLException {
        List<AttendanceRecord> records = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id, member_id, checked_in_at FROM attendance ORDER BY checked_in_at");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Member member = members.get(rs.getString("member_id"));
                if (member != null) {
                    records.add(new AttendanceRecord(rs.getString("id"), member,
                            rs.getTimestamp("checked_in_at").toLocalDateTime()));
                }
            }
        }
        return records;
    }
}
