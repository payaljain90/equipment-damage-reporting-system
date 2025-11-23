package org.equipment.models;

import java.time.LocalDateTime;

public class Complaint {
    private int complaintId;
    private String complaintCode;
    private String username;
    private int equipmentId;
    private int locationId;
    private String description;
    private String urgency;
    private String status;
    private String assignedAdmin;
    private String userFeedback;
    private LocalDateTime createdAt;
    private LocalDateTime feedbackAt;

    private Equipment equipment;
    private Location location;

    private String equipmentName;
    private String locationName;
	private String department;

    public Complaint() {}

    // add new getters/setters for display fields
    public String getEquipmentName() {
        return equipmentName;
    }
    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public String getLocationName() {
        return locationName;
    }
    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    // other getters and setters...
    public int getComplaintId() { return complaintId; }
    public void setComplaintId(int complaintId) { this.complaintId = complaintId; }

    public String getComplaintCode() { return complaintCode; }
    public void setComplaintCode(String complaintCode) { this.complaintCode = complaintCode; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public int getEquipmentId() { return equipmentId; }
    public void setEquipmentId(int equipmentId) { this.equipmentId = equipmentId; }

    public int getLocationId() { return locationId; }
    public void setLocationId(int locationId) { this.locationId = locationId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getUrgency() { return urgency; }
    public void setUrgency(String urgency) { this.urgency = urgency; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAssignedAdmin() { return assignedAdmin; }
    public void setAssignedAdmin(String assignedAdmin) { this.assignedAdmin = assignedAdmin; }

    public String getUserFeedback() { return userFeedback; }
    public void setUserFeedback(String userFeedback) { this.userFeedback = userFeedback; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getFeedbackAt() { return feedbackAt; }
    public void setFeedbackAt(LocalDateTime feedbackAt) { this.feedbackAt = feedbackAt; }

    public Equipment getEquipment() { return equipment; }
    public void setEquipment(Equipment equipment) { this.equipment = equipment; }

    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }
    
    public String getDepartment() {
  		return department;
  	}

  	public void setDepartment(String department) {
  		this.department = department;
  	}
}
