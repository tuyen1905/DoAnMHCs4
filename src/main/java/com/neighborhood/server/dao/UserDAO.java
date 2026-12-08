package com.neighborhood.server.dao;

import com.neighborhood.common.PacketProtocol;
import com.neighborhood.common.User;
import com.neighborhood.server.config.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public User login(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password_hash = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new User(
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("role"),
                        rs.getString("household_id"),
                        rs.getInt("is_banned") == 1
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public String register(String username, String password, String householdId) {
        String checkHouse = "SELECT household_id FROM households WHERE household_id = ?";
        String insertUser = "INSERT INTO users (username, password_hash, role, household_id, is_banned) VALUES (?, ?, 'RESIDENT', ?, 0)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement psCheck = conn.prepareStatement(checkHouse)) {
                psCheck.setString(1, householdId);
                if (!psCheck.executeQuery().next()) {
                    return "Mã hộ khẩu không tồn tại trong tổ dân phố!";
                }
            }
            try (PreparedStatement psInsert = conn.prepareStatement(insertUser)) {
                psInsert.setString(1, username);
                psInsert.setString(2, password);
                psInsert.setString(3, householdId);
                psInsert.executeUpdate();
                return "OK";
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            return "Tên đăng nhập đã được sử dụng!";
        } catch (SQLException e) {
            e.printStackTrace();
            return "Lỗi cơ sở dữ liệu: " + e.getMessage();
        }
    }

    public boolean setBanStatus(String username, boolean ban) {
        String sql = "UPDATE users SET is_banned = ? WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ban ? 1 : 0);
            ps.setString(2, username);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    public String searchUsersByKeyword(String keyword, String excludeUser) {
        String sql = "SELECT username, role, household_id FROM users WHERE username LIKE ? AND username <> ? AND is_banned = 0 ORDER BY username ASC LIMIT 30";
        List<String> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, excludeUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String uname = rs.getString("username");
                    String role = rs.getString("role");
                    String hk = rs.getString("household_id");
                    String desc = "LEADER".equalsIgnoreCase(role)
                            ? "Tổ trưởng dân phố"
                            : ("Hộ gia đình: " + (hk != null && !hk.isEmpty() ? hk : "Cư dân"));
                    rows.add(String.join(PacketProtocol.COL_SEP, uname, desc));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.join(PacketProtocol.ROW_SEP, rows);
    }
    public List<User> getAllUsers() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY user_id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new User(
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        "",
                        rs.getString("role"),
                        rs.getString("household_id"),
                        rs.getInt("is_banned") == 1
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}