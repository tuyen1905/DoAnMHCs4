package com.neighborhood.server.dao;

import com.neighborhood.common.Household;
import com.neighborhood.server.config.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class HouseholdDAO {

    public List<Household> getAllHouseholds() {
        List<Household> list = new ArrayList<>();
        String sql = "SELECT * FROM households ORDER BY household_id ASC";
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

    public Household getById(String householdId) {
        String sql = "SELECT * FROM households WHERE household_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, householdId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Household(
                        rs.getString("household_id"),
                        rs.getString("head_name"),
                        rs.getString("address"),
                        rs.getString("economic_status")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}