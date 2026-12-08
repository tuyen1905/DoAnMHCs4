package com.neighborhood.server.dao;

import com.neighborhood.common.PacketProtocol;
import com.neighborhood.server.config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MeetingScheduleDAO {

    public boolean insertSchedule(String meetingDate, String startTime, String format, String title, String agenda, String createdBy) {
        String sql = "INSERT INTO meeting_schedules (meeting_date, start_time, meeting_format, title, agenda, created_by) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, meetingDate);
            ps.setString(2, startTime);
            ps.setString(3, format);
            ps.setString(4, title);
            ps.setString(5, agenda);
            ps.setString(6, createdBy);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public String getSchedulesByMonth(int year, int month) {
        String sql = "SELECT schedule_id, DATE_FORMAT(meeting_date, '%Y-%m-%d') AS m_date, start_time, meeting_format, title, agenda " +
                "FROM meeting_schedules WHERE YEAR(meeting_date) = ? AND MONTH(meeting_date) = ? " +
                "ORDER BY meeting_date ASC, start_time ASC";
        List<String> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, year);
            ps.setInt(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(String.join(PacketProtocol.COL_SEP,
                            String.valueOf(rs.getInt("schedule_id")),
                            rs.getString("m_date"),
                            rs.getString("start_time"),
                            rs.getString("meeting_format"),
                            rs.getString("title"),
                            rs.getString("agenda") != null ? rs.getString("agenda") : ""
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.join(PacketProtocol.ROW_SEP, rows);
    }
    public int createRoom(String roomName, String hostUsername) {
        String sql = "INSERT INTO meeting_rooms (room_name, host_username, status, created_at) VALUES (?, ?, 'ACTIVE', NOW())";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, roomName);
            ps.setString(2, hostUsername);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public boolean endRoom(int roomId) {
        String sql = "UPDATE meeting_rooms SET status = 'ENDED', ended_at = NOW() WHERE room_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public String getAllRooms() {
        String sql = "SELECT room_id, room_name, host_username, status, DATE_FORMAT(created_at, '%H:%i %d/%m/%Y') AS start_fmt " +
                "FROM meeting_rooms ORDER BY room_id DESC LIMIT 50";
        List<String> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(String.join(PacketProtocol.COL_SEP,
                        String.valueOf(rs.getInt("room_id")),
                        rs.getString("room_name"),
                        rs.getString("host_username"),
                        rs.getString("status"),
                        rs.getString("start_fmt") != null ? rs.getString("start_fmt") : ""
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.join(PacketProtocol.ROW_SEP, rows);
    }

    public String getAllSchedules() {
        String sql = "SELECT schedule_id, DATE_FORMAT(meeting_date, '%Y-%m-%d') AS m_date, start_time, meeting_format, title, agenda " +
                "FROM meeting_schedules ORDER BY meeting_date DESC, start_time DESC LIMIT 50";
        List<String> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(String.join(PacketProtocol.COL_SEP,
                        String.valueOf(rs.getInt("schedule_id")),
                        rs.getString("m_date"),
                        rs.getString("start_time"),
                        rs.getString("meeting_format"),
                        rs.getString("title"),
                        rs.getString("agenda") != null ? rs.getString("agenda") : ""
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.join(PacketProtocol.ROW_SEP, rows);
    }
}