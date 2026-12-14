package com.vetclinic.store;

import com.vetclinic.model.Pet;
import com.vetclinic.model.TreatmentRecord;
import com.vetclinic.model.VaccinationRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ClinicStore {
    private final Path petsFile;
    private final Path treatmentsFile;
    private final Path vaccinationsFile;

    private final Map<String, Pet> pets = new LinkedHashMap<>();
    private final List<TreatmentRecord> treatments = new ArrayList<>();
    private final List<VaccinationRecord> vaccinations = new ArrayList<>();

    public ClinicStore(Path dataDir) throws IOException {
        this.petsFile = dataDir.resolve("pets.db");
        this.treatmentsFile = dataDir.resolve("treatments.db");
        this.vaccinationsFile = dataDir.resolve("vaccinations.db");
        Files.createDirectories(dataDir);
        loadAll();
    }

    private synchronized void loadAll() throws IOException {
        boolean firstRun = !Files.exists(petsFile)
                && !Files.exists(treatmentsFile)
                && !Files.exists(vaccinationsFile);

        if (firstRun) {
            seedSampleData();
            saveAll();
            return;
        }

        if (Files.exists(petsFile)) {
            for (String line : Files.readAllLines(petsFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 10) {
                    Pet pet = new Pet(
                            decode(parts[0]),
                            decode(parts[1]),
                            decode(parts[2]),
                            decode(parts[3]),
                            decode(parts[4]),
                            decode(parts[5]),
                            parseDoubleSafe(decode(parts[6])),
                            decode(parts[7]),
                            decode(parts[8]),
                            decode(parts[9])
                    );
                    pets.put(pet.getId(), pet);
                }
            }
        }

        if (Files.exists(treatmentsFile)) {
            for (String line : Files.readAllLines(treatmentsFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 9) {
                    treatments.add(new TreatmentRecord(
                            decode(parts[0]),
                            decode(parts[1]),
                            decode(parts[2]),
                            decode(parts[3]),
                            decode(parts[4]),
                            decode(parts[5]),
                            decode(parts[6]),
                            decode(parts[7]),
                            parseDoubleSafe(decode(parts[8]))
                    ));
                }
            }
        }

        if (Files.exists(vaccinationsFile)) {
            for (String line : Files.readAllLines(vaccinationsFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 8) {
                    vaccinations.add(new VaccinationRecord(
                            decode(parts[0]),
                            decode(parts[1]),
                            decode(parts[2]),
                            decode(parts[3]),
                            decode(parts[4]),
                            decode(parts[5]),
                            decode(parts[6]),
                            decode(parts[7])
                    ));
                }
            }
        }
    }

    private void seedSampleData() {
        Pet p1 = new Pet("PET-1001", "Buddy", "Dog", "Golden Retriever", "Male",
                "2023-04-12", 28.5, "Aarav Sharma", "9876543210", "Friendly, mild seasonal ear allergy.");
        Pet p2 = new Pet("PET-1002", "Mittens", "Cat", "Siamese", "Female",
                "2024-01-20", 4.2, "Priya Nair", "9123456780", "Indoor cat; sensitive to loud noises.");
        pets.put(p1.getId(), p1);
        pets.put(p2.getId(), p2);

        String today = LocalDate.now().toString();
        String tenDaysLater = LocalDate.now().plusDays(10).toString();
        String fiveDaysAgo = LocalDate.now().minusDays(5).toString();
        String nextYear = LocalDate.now().plusYears(1).toString();

        treatments.add(new TreatmentRecord(
                "TRT-" + shortId(), p1.getId(), LocalDate.now().minusDays(14).toString(),
                "Otitis externa (mild left ear redness)",
                "Ear canal cleaning and topical antibiotic drops",
                "Otomax Ear Drops - 4 drops twice daily for 7 days",
                "Dr. Kavita Rao", today, 45.00
        ));
        treatments.add(new TreatmentRecord(
                "TRT-" + shortId(), p2.getId(), LocalDate.now().minusDays(3).toString(),
                "Annual wellness check & dental scaling",
                "Routine physical exam and ultrasonic dental cleaning",
                "None",
                "Dr. Vikram Mehta", "", 60.00
        ));

        vaccinations.add(new VaccinationRecord(
                "VAC-" + shortId(), p1.getId(), "Rabies (1-Year)",
                LocalDate.now().minusYears(1).plusDays(10).toString(),
                tenDaysLater, "RB-2025-884", "Dr. Kavita Rao", "Due soon for annual booster"
        ));
        vaccinations.add(new VaccinationRecord(
                "VAC-" + shortId(), p1.getId(), "DHPP (Distemper/Parvo)",
                LocalDate.now().minusMonths(2).toString(),
                nextYear, "DH-9910-A", "Dr. Kavita Rao", "No adverse reaction"
        ));
        vaccinations.add(new VaccinationRecord(
                "VAC-" + shortId(), p2.getId(), "FVRCP",
                LocalDate.now().minusYears(1).minusDays(5).toString(),
                fiveDaysAgo, "FV-4421-C", "Dr. Vikram Mehta", "Overdue booster reminder sent"
        ));
    }

    private synchronized void saveAll() throws IOException {
        List<String> petLines = new ArrayList<>();
        for (Pet p : pets.values()) {
            petLines.add(joinEncoded(
                    p.getId(), p.getName(), p.getSpecies(), p.getBreed(), p.getGender(),
                    p.getDateOfBirth(), String.valueOf(p.getWeightKg()),
                    p.getOwnerName(), p.getOwnerPhone(), p.getNotes()
            ));
        }
        Files.write(petsFile, petLines, StandardCharsets.UTF_8);

        List<String> treatmentLines = new ArrayList<>();
        for (TreatmentRecord t : treatments) {
            treatmentLines.add(joinEncoded(
                    t.getId(), t.getPetId(), t.getVisitDate(), t.getDiagnosis(),
                    t.getTreatment(), t.getMedication(), t.getVeterinarian(),
                    t.getFollowUpDate(), String.valueOf(t.getCost())
            ));
        }
        Files.write(treatmentsFile, treatmentLines, StandardCharsets.UTF_8);

        List<String> vaccinationLines = new ArrayList<>();
        for (VaccinationRecord v : vaccinations) {
            vaccinationLines.add(joinEncoded(
                    v.getId(), v.getPetId(), v.getVaccineName(), v.getDateGiven(),
                    v.getNextDueDate(), v.getBatchNumber(), v.getVeterinarian(), v.getNotes()
            ));
        }
        Files.write(vaccinationsFile, vaccinationLines, StandardCharsets.UTF_8);
    }

    public synchronized List<Pet> listPets(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<Pet> result = new ArrayList<>();
        for (Pet p : pets.values()) {
            if (q.isEmpty()
                    || p.getName().toLowerCase().contains(q)
                    || p.getOwnerName().toLowerCase().contains(q)
                    || p.getSpecies().toLowerCase().contains(q)
                    || p.getBreed().toLowerCase().contains(q)
                    || p.getOwnerPhone().toLowerCase().contains(q)
                    || p.getId().toLowerCase().contains(q)) {
                result.add(p);
            }
        }
        return result;
    }

    public synchronized Pet getPet(String id) {
        return pets.get(id);
    }

    public synchronized Pet addPet(String name, String species, String breed, String gender,
                                   String dateOfBirth, double weightKg, String ownerName,
                                   String ownerPhone, String notes) throws IOException {
        String id = "PET-" + (1001 + pets.size() + (int) (Math.random() * 90));
        while (pets.containsKey(id)) {
            id = "PET-" + shortId();
        }
        Pet pet = new Pet(id, safe(name), safe(species), safe(breed), safe(gender),
                safe(dateOfBirth), Math.max(0.0, weightKg), safe(ownerName), safe(ownerPhone), safe(notes));
        pets.put(id, pet);
        saveAll();
        return pet;
    }

    public synchronized boolean updatePet(String id, String name, String species, String breed,
                                          String gender, String dateOfBirth, double weightKg,
                                          String ownerName, String ownerPhone, String notes) throws IOException {
        Pet existing = pets.get(id);
        if (existing == null) return false;
        existing.setName(safe(name));
        existing.setSpecies(safe(species));
        existing.setBreed(safe(breed));
        existing.setGender(safe(gender));
        existing.setDateOfBirth(safe(dateOfBirth));
        existing.setWeightKg(Math.max(0.0, weightKg));
        existing.setOwnerName(safe(ownerName));
        existing.setOwnerPhone(safe(ownerPhone));
        existing.setNotes(safe(notes));
        saveAll();
        return true;
    }

    public synchronized void deletePet(String petId) throws IOException {
        if (pets.remove(petId) != null) {
            treatments.removeIf(t -> t.getPetId().equals(petId));
            vaccinations.removeIf(v -> v.getPetId().equals(petId));
            saveAll();
        }
    }

    public synchronized List<TreatmentRecord> getTreatmentsForPet(String petId) {
        List<TreatmentRecord> list = new ArrayList<>();
        for (TreatmentRecord t : treatments) {
            if (t.getPetId().equals(petId)) {
                list.add(t);
            }
        }
        list.sort(Comparator.comparing(TreatmentRecord::getVisitDate).reversed());
        return list;
    }

    public synchronized void addTreatment(String petId, String visitDate, String diagnosis,
                                          String treatment, String medication, String veterinarian,
                                          String followUpDate, double cost) throws IOException {
        if (!pets.containsKey(petId)) return;
        treatments.add(new TreatmentRecord(
                "TRT-" + shortId(), petId, safe(visitDate), safe(diagnosis),
                safe(treatment), safe(medication), safe(veterinarian),
                safe(followUpDate), Math.max(0.0, cost)
        ));
        saveAll();
    }

    public synchronized void deleteTreatment(String treatmentId) throws IOException {
        if (treatments.removeIf(t -> t.getId().equals(treatmentId))) {
            saveAll();
        }
    }

    public synchronized List<VaccinationRecord> getVaccinationsForPet(String petId) {
        List<VaccinationRecord> list = new ArrayList<>();
        for (VaccinationRecord v : vaccinations) {
            if (v.getPetId().equals(petId)) {
                list.add(v);
            }
        }
        list.sort(Comparator.comparing(VaccinationRecord::getDateGiven).reversed());
        return list;
    }

    public synchronized void addVaccination(String petId, String vaccineName, String dateGiven,
                                            String nextDueDate, String batchNumber,
                                            String veterinarian, String notes) throws IOException {
        if (!pets.containsKey(petId)) return;
        vaccinations.add(new VaccinationRecord(
                "VAC-" + shortId(), petId, safe(vaccineName), safe(dateGiven),
                safe(nextDueDate), safe(batchNumber), safe(veterinarian), safe(notes)
        ));
        saveAll();
    }

    public synchronized void deleteVaccination(String vaccinationId) throws IOException {
        if (vaccinations.removeIf(v -> v.getId().equals(vaccinationId))) {
            saveAll();
        }
    }

    public synchronized int getTotalTreatments() {
        return treatments.size();
    }

    public synchronized int getTotalVaccinations() {
        return vaccinations.size();
    }

    public synchronized List<VaccinationRecord> getDueOrOverdueVaccinations() {
        LocalDate threshold = LocalDate.now().plusDays(30);
        List<VaccinationRecord> due = new ArrayList<>();
        for (VaccinationRecord v : vaccinations) {
            LocalDate nextDue = parseDate(v.getNextDueDate());
            if (nextDue != null && !nextDue.isAfter(threshold)) {
                due.add(v);
            }
        }
        due.sort(Comparator.comparing(VaccinationRecord::getNextDueDate));
        return due;
    }

    public static String vaccinationStatus(String nextDueDateStr) {
        LocalDate due = parseDate(nextDueDateStr);
        if (due == null) return "Completed";
        LocalDate today = LocalDate.now();
        if (due.isBefore(today)) return "Overdue";
        if (!due.isAfter(today.plusDays(30))) return "Due Soon";
        return "Up to Date";
    }

    private static LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static double parseDoubleSafe(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String joinEncoded(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append('|');
            sb.append(encode(fields[i]));
        }
        return sb.toString();
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(safe(value).getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String encoded) {
        if (encoded == null || encoded.isEmpty()) return "";
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }
}
