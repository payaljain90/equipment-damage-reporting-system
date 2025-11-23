package org.equipment.models;

public class Location {
    private int locationId;
    private String department;
    private String locationName;
    private String status;

	public Location() {}

    public Location(int locationId, String department, String locationName, String status) {
        this.locationId = locationId;
        this.department = department;
        this.locationName = locationName;
        this.status=status;
    }

    // Getters and Setters
    public int getLocationId() {
        return locationId;
    }

    public void setLocationId(int locationId) {
        this.locationId = locationId;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }
    
    public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

    @Override
    public String toString() {
        // Helpful when displaying in ComboBox or logs
        return locationName + " (" + department + ")";
    }
}
