package com.neighborhood.common;

public class Household {
    private String householdId;
    private String headName;
    private String address;
    private String economicStatus; // "Bình thường", "Cận nghèo", "Nghèo"

    public Household() {}

    public Household(String householdId, String headName, String address, String economicStatus) {
        this.householdId = householdId;
        this.headName = headName;
        this.address = address;
        this.economicStatus = economicStatus;
    }

    public String getHouseholdId() { return householdId; }
    public void setHouseholdId(String householdId) { this.householdId = householdId; }
    public String getHeadName() { return headName; }
    public void setHeadName(String headName) { this.headName = headName; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getEconomicStatus() { return economicStatus; }
    public void setEconomicStatus(String economicStatus) { this.economicStatus = economicStatus; }
}