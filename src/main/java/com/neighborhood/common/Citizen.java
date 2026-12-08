package com.neighborhood.common;

import java.time.LocalDate;
import java.time.Period;

public class Citizen {
    private String citizenId;
    private String householdId;
    private String fullName;
    private String dob; // Định dạng yyyy-MM-dd
    private String gender; // "Nam", "Nữ"
    private String relationship;
    private String educationLevel;
    private String occupation;

    public Citizen() {}

    public Citizen(String citizenId, String householdId, String fullName, String dob,
                   String gender, String relationship, String educationLevel, String occupation) {
        this.citizenId = citizenId;
        this.householdId = householdId;
        this.fullName = fullName;
        this.dob = dob;
        this.gender = gender;
        this.relationship = relationship;
        this.educationLevel = educationLevel;
        this.occupation = occupation;
    }

    public int getAge() {
        try {
            LocalDate birthDate = LocalDate.parse(dob);
            return Period.between(birthDate, LocalDate.now()).getYears();
        } catch (Exception e) {
            return 0;
        }
    }

    public String getCitizenId() { return citizenId; }
    public void setCitizenId(String citizenId) { this.citizenId = citizenId; }
    public String getHouseholdId() { return householdId; }
    public void setHouseholdId(String householdId) { this.householdId = householdId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getDob() { return dob; }
    public void setDob(String dob) { this.dob = dob; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getRelationship() { return relationship; }
    public void setRelationship(String relationship) { this.relationship = relationship; }
    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }
    public String getOccupation() { return occupation; }
    public void setOccupation(String occupation) { this.occupation = occupation; }
}