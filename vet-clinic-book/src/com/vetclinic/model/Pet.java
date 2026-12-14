package com.vetclinic.model;

public class Pet {
    private String id;
    private String name;
    private String species;
    private String breed;
    private String gender;
    private String dateOfBirth;
    private double weightKg;
    private String ownerName;
    private String ownerPhone;
    private String notes;

    public Pet(String id, String name, String species, String breed, String gender,
               String dateOfBirth, double weightKg, String ownerName, String ownerPhone, String notes) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.gender = gender;
        this.dateOfBirth = dateOfBirth;
        this.weightKg = weightKg;
        this.ownerName = ownerName;
        this.ownerPhone = ownerPhone;
        this.notes = notes;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getSpecies() { return species; }
    public String getBreed() { return breed; }
    public String getGender() { return gender; }
    public String getDateOfBirth() { return dateOfBirth; }
    public double getWeightKg() { return weightKg; }
    public String getOwnerName() { return ownerName; }
    public String getOwnerPhone() { return ownerPhone; }
    public String getNotes() { return notes; }

    public void setName(String name) { this.name = name; }
    public void setSpecies(String species) { this.species = species; }
    public void setBreed(String breed) { this.breed = breed; }
    public void setGender(String gender) { this.gender = gender; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public void setOwnerPhone(String ownerPhone) { this.ownerPhone = ownerPhone; }
    public void setNotes(String notes) { this.notes = notes; }
}
