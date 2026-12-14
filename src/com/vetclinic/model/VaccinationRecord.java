package com.vetclinic.model;

public class VaccinationRecord {
    private String id;
    private String petId;
    private String vaccineName;
    private String dateGiven;
    private String nextDueDate;
    private String batchNumber;
    private String veterinarian;
    private String notes;

    public VaccinationRecord(String id, String petId, String vaccineName, String dateGiven,
                             String nextDueDate, String batchNumber, String veterinarian, String notes) {
        this.id = id;
        this.petId = petId;
        this.vaccineName = vaccineName;
        this.dateGiven = dateGiven;
        this.nextDueDate = nextDueDate;
        this.batchNumber = batchNumber;
        this.veterinarian = veterinarian;
        this.notes = notes;
    }

    public String getId() { return id; }
    public String getPetId() { return petId; }
    public String getVaccineName() { return vaccineName; }
    public String getDateGiven() { return dateGiven; }
    public String getNextDueDate() { return nextDueDate; }
    public String getBatchNumber() { return batchNumber; }
    public String getVeterinarian() { return veterinarian; }
    public String getNotes() { return notes; }
}
