package com.gym.dao;

import com.gym.model.Member;
import com.gym.model.Payment;
import com.gym.model.PaymentStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

public class PaymentDAO {

    public void insert(Connection conn, String memberId, Payment payment) throws SQLException {
        String sql = "INSERT INTO payments (id, member_id, amount, pricing_type, paid_on, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, payment.getPaymentId());
            ps.setString(2, memberId);
            ps.setBigDecimal(3, BigDecimal.valueOf(payment.getAmount()));
            ps.setString(4, payment.getPricingType());
            ps.setDate(5, MemberDAO.toSqlDate(payment.getDate()));
            ps.setString(6, payment.getStatus().name());
            ps.executeUpdate();
        }
    }

    public void loadInto(Connection conn, Map<String, Member> members) throws SQLException {
        String sql = "SELECT id, member_id, amount, pricing_type, paid_on, status FROM payments ORDER BY paid_on, id";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Member member = members.get(rs.getString("member_id"));
                if (member != null) {
                    member.addPayment(new Payment(rs.getString("id"), rs.getBigDecimal("amount").doubleValue(),
                            rs.getString("pricing_type"), MemberDAO.toLocalDate(rs.getDate("paid_on")),
                            PaymentStatus.valueOf(rs.getString("status"))));
                }
            }
        }
    }
}
