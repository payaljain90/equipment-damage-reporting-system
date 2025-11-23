package org.equipment.models;

public class Equipment {
    private int equipmentId;
    private String category;                     //  "Audio-Visual / IT"
    private String equipmentName;                     //  "Projector", "Remote"
    private String assignedAdmin;                //  "admin01"
    private String status;

    public Equipment() {}

    public Equipment(int equipmentId, String category, String equipmentName, String assignedAdmin, String status) {
        this.equipmentId = equipmentId;
        this.category = category;
        this.equipmentName = equipmentName;
        this.assignedAdmin = assignedAdmin;
        this.status=status;
    }

    // Getters and Setters
    public int getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(int equipmentId) {
        this.equipmentId = equipmentId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public String getAssignedAdmin() {
        return assignedAdmin;
    }

    public void setAssignedAdmin(String assignedAdmin) {
        this.assignedAdmin = assignedAdmin;
    }

    public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

    @Override
    public String toString() {
        return equipmentName + " (" + category + ")";
    }
}
