package com.neighborhood.server.dao;

import com.neighborhood.common.AccessLog;
import com.neighborhood.server.config.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AccessLogDAO {

    public int recordLogin(int userId, String ip, int port) {
        String sql = "INSERT INTO access_logs (user_id, ip_address, client_port, login_time) VALUES (?, ?, ?, NOW())";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, ip);
            ps.setInt(3, port);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public void recordLogout(int logId) {
        if (logId <= 0) return;
        String sql = "UPDATE access_logs SET logout_time = NOW() WHERE log_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, logId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<AccessLog> getRecentLogs() {
        List<AccessLog> list = new ArrayList<>();
        String sql = """
            SELECT l.log_id, l.user_id, u.username, l.ip_address, l.client_port, l.login_time, l.logout_time
            FROM access_logs l JOIN users u ON l.user_id = u.user_id
            ORDER BY l.log_id DESC LIMIT 100
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Timestamp out = rs.getTimestamp("logout_time");
                list.add(new AccessLog(
                        rs.getInt("log_id"),
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("ip_address"),
                        rs.getInt("client_port"),
                        rs.getTimestamp("login_time").toString(),
                        out != null ? out.toString() : "Đang hoạt động"
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}