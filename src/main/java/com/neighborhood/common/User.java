package com.neighborhood.common;

public class User {
    private int userId;
    private String username;
    private String passwordHash;
    private String role; // "LEADER" hoặc "RESIDENT"
    private String householdId;
    private boolean isBanned;

    public User() {}

    public User(int userId, String username, String passwordHash, String role, String householdId, boolean isBanned) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.householdId = householdId;
        this.isBanned = isBanned;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getHouseholdId() { return householdId; }
    public void setHouseholdId(String householdId) { this.householdId = householdId; }
    public boolean isBanned() { return isBanned; }
    public void setBanned(boolean banned) { isBanned = banned; }
}