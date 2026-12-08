package com.neighborhood.server.dao;

import com.neighborhood.common.Citizen;
import com.neighborhood.common.Household;
import com.neighborhood.server.config.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CitizenDAO {

    public List<Citizen> getByHouseholdId(String householdId) {
        String sql = "SELECT * FROM citizens WHERE household_id = ?";
        return queryCitizens(sql, householdId);
    }

    public List<Citizen> getAllCitizens() {
        return queryCitizens("SELECT * FROM citizens ORDER BY household_id, dob", null);
    }

    // Lọc thanh niên độ tuổi Nghĩa vụ quân sự (Nam 18-25, hoặc 18-27 nếu Cao đẳng/Đại học)
    public List<Citizen> filterMilitaryService() {
        String sql = """
            SELECT * FROM citizens
            WHERE gender = 'Nam'
              AND (
                (education_level IN ('Cao đẳng', 'Đại học', 'Sau đại học') AND (YEAR(CURDATE()) - YEAR(dob)) BETWEEN 18 AND 27)
                OR
                (education_level NOT IN ('Cao đẳng', 'Đại học', 'Sau đại học') AND (YEAR(CURDATE()) - YEAR(dob)) BETWEEN 18 AND 25)
              )
            ORDER BY dob DESC
            """;
        return queryCitizens(sql, null);
    }

    // Lọc công dân đến tuổi nghỉ hưu (Nam >= 61, Nữ >= 56)
    public List<Citizen> filterRetirementAge() {
        String sql = """
            SELECT * FROM citizens
            WHERE (gender = 'Nam' AND (YEAR(CURDATE()) - YEAR(dob)) >= 61)
               OR (gender = 'Nữ' AND (YEAR(CURDATE()) - YEAR(dob)) >= 56)
            ORDER BY dob ASC
            """;
        return queryCitizens(sql, null);
    }

    // Lọc danh sách Hộ nghèo / Hộ cận nghèo
    public List<Household> filterPoorHouseholds() {
        List<Household> list = new ArrayList<>();
        String sql = "SELECT * FROM households WHERE economic_status IN ('Nghèo', 'Cận nghèo')";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Household(
                        rs.getString("household_id"),
                        rs.getString("head_name"),
                        rs.getString("address"),
                        rs.getString("economic_status")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean saveOrUpdateCitizen(String mode, Citizen c) {
        String sql = "ADD".equalsIgnoreCase(mode)
                ? "INSERT INTO citizens (citizen_id, household_id, full_name, dob, gender, relationship, education_level, occupation) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
                : "UPDATE citizens SET full_name=?, dob=?, gender=?, relationship=?, education_level=?, occupation=? WHERE citizen_id=? AND household_id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if ("ADD".equalsIgnoreCase(mode)) {
                ps.setString(1, c.getCitizenId());
                ps.setString(2, c.getHouseholdId());
                ps.setString(3, c.getFullName());
                ps.setDate(4, Date.valueOf(c.getDob()));
                ps.setString(5, c.getGender());
                ps.setString(6, c.getRelationship());
                ps.setString(7, c.getEducationLevel());
                ps.setString(8, c.getOccupation());
            } else {
                ps.setString(1, c.getFullName());
                ps.setDate(2, Date.valueOf(c.getDob()));
                ps.setString(3, c.getGender());
                ps.setString(4, c.getRelationship());
                ps.setString(5, c.getEducationLevel());
                ps.setString(6, c.getOccupation());
                ps.setString(7, c.getCitizenId());
                ps.setString(8, c.getHouseholdId());
            }
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private List<Citizen> queryCitizens(String sql, String param) {
        List<Citizen> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setString(1, param);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Citizen(
                        rs.getString("citizen_id"),
                        rs.getString("household_id"),
                        rs.getString("full_name"),
                        rs.getDate("dob").toString(),
                        rs.getString("gender"),
                        rs.getString("relationship"),
                        rs.getString("education_level"),
                        rs.getString("occupation")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}