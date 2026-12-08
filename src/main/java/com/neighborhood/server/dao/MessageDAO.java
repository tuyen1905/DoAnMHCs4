package com.neighborhood.server.dao;

import com.neighborhood.common.PacketProtocol;
import com.neighborhood.server.config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MessageDAO {

    public void saveMessage(String senderUsername, String receiverUsername, String msgType, String content) {
        saveRichMessage(senderUsername, receiverUsername, msgType, content, null, null, null);
    }

    public void saveRichMessage(String senderUsername, String receiverUsername, String msgType, String content,
                                String fileName, String fileData, String sentTime) {
        String findUserSql = "SELECT user_id FROM users WHERE username = ?";
        String insertSql = "INSERT INTO messages (sender_id, receiver_id, msg_type, content, file_name, file_data, sent_time, sent_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, NOW())";
        try (Connection conn = DatabaseConnection.getConnection()) {
            int senderId = getUserIdByName(conn, findUserSql, senderUsername);
            if (senderId <= 0) return;

            Integer receiverId = null;
            if (receiverUsername != null && !receiverUsername.isEmpty() && !"GROUP".equalsIgnoreCase(receiverUsername)) {
                int rId = getUserIdByName(conn, findUserSql, receiverUsername);
                if (rId > 0) receiverId = rId;
            }

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt(1, senderId);
                if (receiverId != null) ps.setInt(2, receiverId);
                else ps.setNull(2, Types.INTEGER);
                ps.setString(3, msgType);
                ps.setString(4, content);
                ps.setString(5, fileName);
                ps.setString(6, fileData);
                ps.setString(7, sentTime);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Lấy lịch sử tin nhắn phân trang (20 tin nhắn mỗi lần).
     * Trả về mảng 2 phần tử: [hasMore ("1"/"0"), danh sách dòng nối bằng ROW_SEP]
     */
    public String[] getHistoryPage(String currentUsername, String targetType, String targetUsername, int offset, int limit) {
        List<String> rows = new ArrayList<>();
        boolean hasMore = false;

        String findUserSql = "SELECT user_id FROM users WHERE username = ?";
        String sqlGroup = "SELECT u.username AS sender_username, m.msg_type, m.content, m.file_name, m.file_data, " +
                "COALESCE(m.sent_time, DATE_FORMAT(m.sent_at, '%H:%i')) AS display_time " +
                "FROM messages m " +
                "JOIN users u ON m.sender_id = u.user_id " +
                "WHERE m.receiver_id IS NULL " +
                "ORDER BY m.msg_id DESC LIMIT ? OFFSET ?";

        String sqlPrivate = "SELECT u.username AS sender_username, m.msg_type, m.content, m.file_name, m.file_data, " +
                "COALESCE(m.sent_time, DATE_FORMAT(m.sent_at, '%H:%i')) AS display_time " +
                "FROM messages m " +
                "JOIN users u ON m.sender_id = u.user_id " +
                "WHERE m.receiver_id IS NOT NULL AND " +
                "((m.sender_id = ? AND m.receiver_id = ?) OR (m.sender_id = ? AND m.receiver_id = ?)) " +
                "ORDER BY m.msg_id DESC LIMIT ? OFFSET ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean isGroup = "GROUP".equalsIgnoreCase(targetType);
            int meId = getUserIdByName(conn, findUserSql, currentUsername);
            int targetId = isGroup ? -1 : getUserIdByName(conn, findUserSql, targetUsername);

            if (!isGroup && (meId <= 0 || targetId <= 0)) {
                return new String[]{"0", ""};
            }

            try (PreparedStatement ps = conn.prepareStatement(isGroup ? sqlGroup : sqlPrivate)) {
                if (isGroup) {
                    ps.setInt(1, limit + 1);
                    ps.setInt(2, offset);
                } else {
                    ps.setInt(1, meId);
                    ps.setInt(2, targetId);
                    ps.setInt(3, targetId);
                    ps.setInt(4, meId);
                    ps.setInt(5, limit + 1);
                    ps.setInt(6, offset);
                }

                try (ResultSet rs = ps.executeQuery()) {
                    int count = 0;
                    while (rs.next()) {
                        count++;
                        if (count > limit) {
                            hasMore = true;
                            break;
                        }
                        String sender = rs.getString("sender_username");
                        String mType = rs.getString("msg_type");
                        String content = rs.getString("content") != null ? rs.getString("content") : "";
                        String fName = rs.getString("file_name") != null ? rs.getString("file_name") : "";
                        String fData = rs.getString("file_data") != null ? rs.getString("file_data") : "";
                        String time = rs.getString("display_time") != null ? rs.getString("display_time") : "";

                        // Tương thích với các tin nhắn thoại cũ vốn lưu Base64 trong cột content
                        if ("VOICE".equalsIgnoreCase(mType) && fData.isEmpty() && !content.equals("[Tin nhắn thoại]")) {
                            fData = content;
                        }

                        rows.add(String.join(PacketProtocol.COL_SEP, sender, mType, content, fName, fData, time));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        Collections.reverse(rows);
        return new String[]{hasMore ? "1" : "0", String.join(PacketProtocol.ROW_SEP, rows)};
    }

    /**
     * Lấy danh sách những người đã từng nhắn tin riêng 1-1 với currentUsername (khớp đúng cột msg_id)
     */
    public String getRecentConversations(String currentUsername) {
        String findUserSql = "SELECT user_id FROM users WHERE username = ?";
        String sql = "SELECT u.username AS partner, m.msg_type, m.content, m.file_name, " +
                "COALESCE(m.sent_time, DATE_FORMAT(m.sent_at, '%H:%i')) AS display_time " +
                "FROM (" +
                "    SELECT " +
                "        CASE WHEN sender_id = ? THEN receiver_id ELSE sender_id END AS partner_id, " +
                "        MAX(msg_id) AS last_msg_id " +
                "    FROM messages " +
                "    WHERE receiver_id IS NOT NULL AND (sender_id = ? OR receiver_id = ?) " +
                "    GROUP BY partner_id" +
                ") latest " +
                "JOIN messages m ON m.msg_id = latest.last_msg_id " +
                "JOIN users u ON u.user_id = latest.partner_id " +
                "WHERE latest.partner_id <> ? " +
                "ORDER BY m.msg_id DESC";

        List<String> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            int meId = getUserIdByName(conn, findUserSql, currentUsername);
            if (meId <= 0) return "";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, meId);
                ps.setInt(2, meId);
                ps.setInt(3, meId);
                ps.setInt(4, meId);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String partner = rs.getString("partner");
                        String msgType = rs.getString("msg_type");
                        String content = rs.getString("content");
                        String fileName = rs.getString("file_name");
                        String time = rs.getString("display_time");

                        String preview = switch (msgType != null ? msgType.toUpperCase() : "TEXT") {
                            case "VOICE" -> "[Tin nhắn thoại]";
                            case "IMAGE" -> "[Hình ảnh] " + (fileName != null ? fileName : "");
                            case "FILE" -> "[Tệp] " + (fileName != null ? fileName : "");
                            default -> content != null ? content : "";
                        };
                        rows.add(String.join(PacketProtocol.COL_SEP, partner, preview, time != null ? time : ""));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.join(PacketProtocol.ROW_SEP, rows);
    }

    private int getUserIdByName(Connection conn, String sql, String username) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("user_id");
            }
        }
        return -1;
    }
}