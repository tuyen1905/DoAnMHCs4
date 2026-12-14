package com.neighborhood.server.dao;

import com.neighborhood.common.PacketProtocol;
import com.neighborhood.server.config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import static com.neighborhood.server.config.DatabaseConnection.getConnection;

public class CommunityFeatureDAO {

    // ==================== 1. TẠM TRÚ / TẠM VẮNG ====================
    public boolean submitResidence(String hkId, String type, String fullName, String cccd,
                                   String dob, String fromDate, String toDate, String addr, String reason) {
        String sql = "INSERT INTO residence_registrations " +
                "(household_id, reg_type, full_name, citizen_id, dob, from_date, to_date, address_detail, reason, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            // 1. Xử lý mã hộ khẩu: nếu trống thì set NULL để tránh lỗi khóa ngoại chuỗi rỗng
            if (hkId == null || hkId.trim().isEmpty()) {
                ps.setNull(1, java.sql.Types.VARCHAR);
            } else {
                ps.setString(1, hkId.trim());
            }

            // 2. Chuẩn hóa loại khai báo về đúng ENUM('TAM_TRU', 'TAM_VANG') của MySQL
            String cleanType = (type != null && (type.toUpperCase().contains("VANG") || type.toLowerCase().contains("vắng")))
                    ? "TAM_VANG"
                    : "TAM_TRU";
            ps.setString(2, cleanType);

            ps.setString(3, fullName != null ? fullName.trim() : "");
            ps.setString(4, cccd != null ? cccd.trim() : "");
            ps.setString(5, dob != null ? dob.trim() : "");
            ps.setString(6, fromDate != null ? fromDate.trim() : "");
            ps.setString(7, toDate != null ? toDate.trim() : "");
            ps.setString(8, addr != null ? addr.trim() : "");
            ps.setString(9, reason != null ? reason.trim() : "");

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[SQL ERROR - submitResidence]: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    public String getResidences(String filterHouseholdId) {
        StringBuilder sb = new StringBuilder();
        String sql = (filterHouseholdId == null || filterHouseholdId.isEmpty())
                ? "SELECT reg_id, household_id, reg_type, full_name, citizen_id, dob, from_date, to_date, address_detail, reason, status, leader_note, created_at FROM residence_registrations ORDER BY reg_id DESC"
                : "SELECT reg_id, household_id, reg_type, full_name, citizen_id, dob, from_date, to_date, address_detail, reason, status, leader_note, created_at FROM residence_registrations WHERE household_id = ? ORDER BY reg_id DESC";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filterHouseholdId != null && !filterHouseholdId.isEmpty()) {
                ps.setString(1, filterHouseholdId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (sb.length() > 0) sb.append(PacketProtocol.ROW_SEP);
                    String dob = rs.getString("dob");
                    String leaderNote = rs.getString("leader_note");
                    String createdAt = rs.getString("created_at");

                    sb.append(rs.getInt("reg_id")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("household_id")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("reg_type")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("full_name")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("citizen_id")).append(PacketProtocol.COL_SEP)
                            .append(dob != null ? dob : "").append(PacketProtocol.COL_SEP)
                            .append(rs.getString("from_date")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("to_date")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("address_detail")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("reason")).append(PacketProtocol.COL_SEP)
                            .append(rs.getString("status")).append(PacketProtocol.COL_SEP)
                            .append(leaderNote != null ? leaderNote : "").append(PacketProtocol.COL_SEP)
                            .append(createdAt != null ? createdAt : "");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return sb.toString();
    }

    public boolean reviewResidence(int regId, String status, String note) {
        String sql = "UPDATE residence_registrations SET status = ?, leader_note = ? WHERE reg_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, note);
            ps.setInt(3, regId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 2. GHIM TIN NHẮN QUAN TRỌNG ====================
    public void pinMessage(String pinnedBy, String content) {
        try (Connection conn = getConnection()) {
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM pinned_messages")) {
                del.executeUpdate();
            }
            try (PreparedStatement ins = conn.prepareStatement(
                    "INSERT INTO pinned_messages (pinned_by, content, pinned_at) VALUES (?, ?, NOW())")) {
                ins.setString(1, pinnedBy);
                ins.setString(2, content);
                ins.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void unpinMessage() {
        try (Connection conn = getConnection();
             PreparedStatement del = conn.prepareStatement("DELETE FROM pinned_messages")) {
            del.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public String[] getPinnedMessage() {
        String sql = "SELECT pinned_by, content, DATE_FORMAT(pinned_at, '%H:%i %d/%m/%Y') AS p_time " +
                "FROM pinned_messages ORDER BY pin_id DESC LIMIT 1";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new String[]{rs.getString("pinned_by"), rs.getString("content"), rs.getString("p_time")};
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new String[]{"", "", ""};
    }

    // ==================== 3. KHẢO SÁT Ý KIẾN ====================
    public boolean createPoll(String question, String createdBy, String[] options) {
        String sqlPoll = "INSERT INTO community_polls (question, created_by, status) VALUES (?, ?, 'OPEN')";
        String sqlOpt = "INSERT INTO poll_options (poll_id, option_text) VALUES (?, ?)";
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            int pollId = -1;
            try (PreparedStatement ps = conn.prepareStatement(sqlPoll, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, question);
                ps.setString(2, createdBy);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) pollId = rs.getInt(1);
                }
            }
            if (pollId > 0) {
                try (PreparedStatement psOpt = conn.prepareStatement(sqlOpt)) {
                    for (String opt : options) {
                        if (opt != null && !opt.trim().isEmpty()) {
                            psOpt.setInt(1, pollId);
                            psOpt.setString(2, opt.trim());
                            psOpt.addBatch();
                        }
                    }
                    psOpt.executeBatch();
                }
            }
            conn.commit();
            return pollId > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean votePoll(int pollId, int optionId, String username) {
        String sql = "INSERT INTO poll_votes (poll_id, option_id, username) VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE option_id = VALUES(option_id), voted_at = NOW()";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pollId);
            ps.setInt(2, optionId);
            ps.setString(3, username);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean closePoll(int pollId) {
        String sql = "UPDATE community_polls SET status = 'CLOSED' WHERE poll_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pollId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Trả về mỗi dòng: pollId ~ question ~ createdBy ~ status ~ createdFmt ~ userVotedOptionId ~ opt1Id:opt1Text:count;;opt2Id:opt2Text:count
    public String getAllPolls(String currentUsername) {
        String sql = "SELECT p.poll_id, p.question, p.created_by, p.status, " +
                "DATE_FORMAT(p.created_at, '%d/%m/%Y %H:%i') AS c_fmt, " +
                "COALESCE((SELECT option_id FROM poll_votes WHERE poll_id = p.poll_id AND username = ?), -1) AS my_opt " +
                "FROM community_polls p ORDER BY p.poll_id DESC LIMIT 30";
        List<String> rows = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, currentUsername);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int pollId = rs.getInt("poll_id");
                    String optionsEncoded = getPollOptionsSummary(conn, pollId);
                    rows.add(String.join(PacketProtocol.COL_SEP,
                            String.valueOf(pollId),
                            rs.getString("question"),
                            rs.getString("created_by"),
                            rs.getString("status"),
                            rs.getString("c_fmt"),
                            String.valueOf(rs.getInt("my_opt")),
                            optionsEncoded
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.join(PacketProtocol.ROW_SEP, rows);
    }

    private String getPollOptionsSummary(Connection conn, int pollId) throws SQLException {
        String sql = "SELECT o.option_id, o.option_text, COUNT(v.vote_id) AS cnt " +
                "FROM poll_options o LEFT JOIN poll_votes v ON o.option_id = v.option_id " +
                "WHERE o.poll_id = ? GROUP BY o.option_id, o.option_text ORDER BY o.option_id ASC";
        List<String> opts = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pollId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cleanText = rs.getString("option_text").replace("::", " ").replace(";;", " ");
                    opts.add(rs.getInt("option_id") + "::" + cleanText + "::" + rs.getInt("cnt"));
                }
            }
        }
        return String.join(";;", opts);
    }
}