package com.vetclinic.model;

public class TreatmentRecord {
    private String id;
    private String petId;
    private String visitDate;
    private String diagnosis;
    private String treatment;
    private String medication;
    private String veterinarian;
    private String followUpDate;
    private double cost;

    public TreatmentRecord(String id, String petId, String visitDate, String diagnosis,
                           String treatment, String medication, String veterinarian,
                           String followUpDate, double cost) {
        this.id = id;
        this.petId = petId;
        this.visitDate = visitDate;
        this.diagnosis = diagnosis;
        this.treatment = treatment;
        this.medication = medication;
        this.veterinarian = veterinarian;
        this.followUpDate = followUpDate;
        this.cost = cost;
    }

    public String getId() { return id; }
    public String getPetId() { return petId; }
    public String getVisitDate() { return visitDate; }
    public String getDiagnosis() { return diagnosis; }
    public String getTreatment() { return treatment; }
    public String getMedication() { return medication; }
    public String getVeterinarian() { return veterinarian; }
    public String getFollowUpDate() { return followUpDate; }
    public double getCost() { return cost; }
}
