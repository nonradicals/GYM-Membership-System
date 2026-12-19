package com.gym.dao;

import com.gym.factory.MembershipPlanFactory;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.MembershipStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MemberDAO {

    public void insert(Connection conn, Member member) throws SQLException {
        String sql = "INSERT INTO members (id, name, email, contact, plan_type, start_date, end_date, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            MembershipPlan plan = member.getMembershipPlan();
            ps.setString(1, member.getId());
            ps.setString(2, member.getName());
            ps.setString(3, member.getEmail());
            ps.setString(4, member.getContactNumber());
            ps.setString(5, plan.getPlanName());
            ps.setDate(6, toSqlDate(plan.getStartDate()));
            ps.setDate(7, toSqlDate(plan.getEndDate()));
            ps.setString(8, member.getStatus().name());
            ps.executeUpdate();
        }
    }

    public List<Member> findAll(Connection conn) throws SQLException {
        List<Member> members = new ArrayList<>();
        String sql = "SELECT id, name, email, contact, plan_type, start_date, end_date, status FROM members ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Member member = new Member(rs.getString("id"), rs.getString("name"),
                        rs.getString("email"), rs.getString("contact"));
                MembershipPlan plan = MembershipPlanFactory.createPlan(rs.getString("plan_type"));
                plan.restore(toLocalDate(rs.getDate("start_date")), toLocalDate(rs.getDate("end_date")));
                member.setMembershipPlan(plan);
                member.setStatus(MembershipStatus.valueOf(rs.getString("status")));
                members.add(member);
            }
        }
        return members;
    }

    public void updateProfile(Connection conn, Member member) throws SQLException {
        String sql = "UPDATE members SET name=?, email=?, contact=?, plan_type=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, member.getName());
            ps.setString(2, member.getEmail());
            ps.setString(3, member.getContactNumber());
            ps.setString(4, member.getMembershipPlan().getPlanName());
            ps.setString(5, member.getId());
            if (ps.executeUpdate() != 1) throw new SQLException("Member no longer exists.");
        }
    }

    public void updateMembership(Connection conn, Member member) throws SQLException {
        String sql = "UPDATE members SET plan_type = ?, start_date = ?, end_date = ?, status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            MembershipPlan plan = member.getMembershipPlan();
            ps.setString(1, plan.getPlanName());
            ps.setDate(2, toSqlDate(plan.getStartDate()));
            ps.setDate(3, toSqlDate(plan.getEndDate()));
            ps.setString(4, member.getStatus().name());
            ps.setString(5, member.getId());
            ps.executeUpdate();
        }
    }

    public void delete(Connection conn, String memberId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM members WHERE id = ?")) {
            ps.setString(1, memberId);
            ps.executeUpdate();
        }
    }

    static Date toSqlDate(LocalDate date) {
        return date == null ? null : Date.valueOf(date);
    }

    static LocalDate toLocalDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }
}
