package com.gym.dao;

import com.gym.model.Admin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AdminDAO {

    public List<Admin> findAll(Connection conn) throws SQLException {
        List<Admin> admins = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT id, name, email, contact FROM admins ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                admins.add(new Admin(rs.getString("id"), rs.getString("name"),
                        rs.getString("email"), rs.getString("contact")));
            }
        }
        return admins;
    }
}
