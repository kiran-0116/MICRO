package com.vetclinic.web;

import com.vetclinic.auth.AuthManager.Session;
import com.vetclinic.model.Pet;
import com.vetclinic.model.TreatmentRecord;
import com.vetclinic.model.VaccinationRecord;
import com.vetclinic.store.ClinicStore;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public final class HtmlTemplates {
    private HtmlTemplates() {}

    public static String loginPage(String errorMessage, String createdUserId) {
        StringBuilder body = new StringBuilder();
        body.append("<div class='login-wrap'>")
            .append("<section class='card login-card'>")
            .append("<div class='login-head'>")
            .append("<span class='pill'>Clinic Portal</span>")
            .append("<h2>Sign In</h2>")
            .append("<p class='muted'>Enter your credentials to access the Pet Treatment &amp; Vaccination Book.</p>")
            .append("</div>");

        if (createdUserId != null && !createdUserId.isBlank()) {
            body.append("<div class='alert-success'>")
                .append("Account created! Your User ID is: <strong><code>").append(esc(createdUserId)).append("</code></strong>")
                .append("<br><span class='muted'>You can sign in with this User ID or your username.</span>")
                .append("</div>");
        }

        if (errorMessage != null && !errorMessage.isBlank()) {
            body.append("<div class='alert-error'>").append(esc(errorMessage)).append("</div>");
        }

        body.append("<form method='POST' action='/login' class='login-form'>")
            .append("<div class='form-field'>")
            .append("<label for='username'>User ID or Username</label>")
            .append("<input id='username' type='text' name='username' required autofocus placeholder='Enter User ID or username'>")
            .append("</div>")
            .append("<div class='form-field'>")
            .append("<label for='password'>Password</label>")
            .append("<input id='password' type='password' name='password' required placeholder='Enter password'>")
            .append("</div>")
            .append("<button type='submit' class='btn btn-primary btn-block'>Sign In</button>")
            .append("</form>")
            .append("<div class='auth-switch'>Don&apos;t have an account? <a href='/register'>Create Account</a></div>")
            .append("</section>")
            .append("</div>");

        return layout("Sign In - Veterinary Clinic", body.toString(), false, null);
    }

    public static String registerPage(String errorMessage) {
        StringBuilder body = new StringBuilder();
        body.append("<div class='login-wrap'>")
            .append("<section class='card login-card'>")
            .append("<div class='login-head'>")
            .append("<span class='pill'>Clinic Portal</span>")
            .append("<h2>Create Account</h2>")
            .append("<p class='muted'>Register a new account to receive your User ID.</p>")
            .append("</div>");

        if (errorMessage != null && !errorMessage.isBlank()) {
            body.append("<div class='alert-error'>").append(esc(errorMessage)).append("</div>");
        }

        body.append("<form method='POST' action='/register' class='login-form'>")
            .append("<div class='form-field'>")
            .append("<label for='displayName'>Full Name</label>")
            .append("<input id='displayName' type='text' name='displayName' required autofocus placeholder='Enter your full name'>")
            .append("</div>")
            .append("<div class='form-field'>")
            .append("<label for='username'>Username</label>")
            .append("<input id='username' type='text' name='username' required placeholder='Choose a username'>")
            .append("</div>")
            .append("<div class='form-field'>")
            .append("<label for='password'>Password</label>")
            .append("<input id='password' type='password' name='password' required minlength='4' placeholder='Create a password'>")
            .append("</div>")
            .append("<div class='form-field'>")
            .append("<label for='confirmPassword'>Confirm Password</label>")
            .append("<input id='confirmPassword' type='password' name='confirmPassword' required minlength='4' placeholder='Re-enter password'>")
            .append("</div>")
            .append("<button type='submit' class='btn btn-primary btn-block'>Create Account</button>")
            .append("</form>")
            .append("<div class='auth-switch'>Already have an account? <a href='/login'>Sign In</a></div>")
            .append("</section>")
            .append("</div>");

        return layout("Create Account - Veterinary Clinic", body.toString(), false, null);
    }

    public static String dashboardPage(ClinicStore store, String searchQuery, Session session) {
        boolean isAdmin = session.isAdmin();
        List<Pet> pets = store.listPets(searchQuery);
        List<Pet> allPets = store.listPets("");
        List<VaccinationRecord> dueVaccines = store.getDueOrOverdueVaccinations();

        StringBuilder body = new StringBuilder();
        body.append("<div class='stats-grid'>")
            .append(statCard("Registered Pets", String.valueOf(allPets.size()), "accent-teal"))
            .append(statCard("Treatment Records", String.valueOf(store.getTotalTreatments()), "accent-blue"))
            .append(statCard("Vaccination Records", String.valueOf(store.getTotalVaccinations()), "accent-purple"))
            .append(statCard("Vaccines Due / Overdue", String.valueOf(dueVaccines.size()),
                    dueVaccines.isEmpty() ? "accent-teal" : "accent-amber"))
            .append("</div>");

        // Upcoming / Overdue Vaccination Alerts
        body.append("<section class='card'>")
            .append("<div class='card-header'><h2>Upcoming &amp; Overdue Vaccinations (Next 30 Days)</h2></div>");
        if (dueVaccines.isEmpty()) {
            body.append("<p class='empty-state'>All pet vaccinations are up to date.</p>");
        } else {
            body.append("<div class='table-wrap'><table><thead><tr>")
                .append("<th>Pet</th><th>Owner</th><th>Phone</th><th>Vaccine</th><th>Next Due Date</th><th>Status</th><th>Action</th>")
                .append("</tr></thead><tbody>");
            for (VaccinationRecord v : dueVaccines) {
                Pet p = store.getPet(v.getPetId());
                if (p == null) continue;
                String status = ClinicStore.vaccinationStatus(v.getNextDueDate());
                body.append("<tr>")
                    .append("<td><strong>").append(esc(p.getName())).append("</strong> <span class='muted'>(").append(esc(p.getSpecies())).append(")</span></td>")
                    .append("<td>").append(esc(p.getOwnerName())).append("</td>")
                    .append("<td>").append(esc(p.getOwnerPhone())).append("</td>")
                    .append("<td>").append(esc(v.getVaccineName())).append("</td>")
                    .append("<td>").append(esc(v.getNextDueDate())).append("</td>")
                    .append("<td>").append(statusBadge(status)).append("</td>")
                    .append("<td><a class='btn btn-sm' href='/pet?id=").append(esc(p.getId())).append("'>Open Book</a></td>")
                    .append("</tr>");
            }
            body.append("</tbody></table></div>");
        }
        body.append("</section>");

        // Pet Directory + Search
        body.append("<section class='card'>")
            .append("<div class='card-header row-between'>")
            .append("<h2>Pet Directory</h2>")
            .append("<form class='search-form' method='GET' action='/'>")
            .append("<input type='text' name='q' placeholder='Search pet, owner, breed, phone...' value='").append(esc(searchQuery)).append("'>")
            .append("<button type='submit' class='btn'>Search</button>");
        if (searchQuery != null && !searchQuery.isBlank()) {
            body.append("<a class='btn btn-ghost' href='/'>Clear</a>");
        }
        body.append("</form></div>");

        if (pets.isEmpty()) {
            body.append("<p class='empty-state'>No pets found matching your criteria.</p>");
        } else {
            body.append("<div class='table-wrap'><table><thead><tr>")
                .append("<th>ID</th><th>Pet Name</th><th>Species / Breed</th><th>Gender / DOB</th><th>Weight</th><th>Owner</th><th>Phone</th><th>Actions</th>")
                .append("</tr></thead><tbody>");
            for (Pet p : pets) {
                body.append("<tr>")
                    .append("<td><code>").append(esc(p.getId())).append("</code></td>")
                    .append("<td><strong>").append(esc(p.getName())).append("</strong></td>")
                    .append("<td>").append(esc(p.getSpecies())).append(" &middot; ").append(esc(p.getBreed())).append("</td>")
                    .append("<td>").append(esc(p.getGender())).append(" &middot; ").append(esc(p.getDateOfBirth())).append("</td>")
                    .append("<td>").append(formatNum(p.getWeightKg())).append(" kg</td>")
                    .append("<td>").append(esc(p.getOwnerName())).append("</td>")
                    .append("<td>").append(esc(p.getOwnerPhone())).append("</td>")
                    .append("<td class='actions-cell'>")
                    .append("<a class='btn btn-sm btn-primary' href='/pet?id=").append(esc(p.getId())).append("'>Treatment &amp; Vaccine Book</a>")
                    .append("</td>")
                    .append("</tr>");
            }
            body.append("</tbody></table></div>");
        }
        body.append("</section>");

        // Register New Pet Form (Admin only)
        if (isAdmin) {
            body.append("<section class='card' id='register-pet'>")
                .append("<div class='card-header'><h2>Register New Pet</h2></div>")
                .append("<form method='POST' action='/pets/add' class='form-grid'>")
                .append(field("Pet Name *", "<input type='text' name='name' required placeholder='e.g. Bella'>"))
                .append(field("Species *", "<select name='species' required>"
                        + "<option value='Dog'>Dog</option>"
                        + "<option value='Cat'>Cat</option>"
                        + "<option value='Bird'>Bird</option>"
                        + "<option value='Rabbit'>Rabbit</option>"
                        + "<option value='Other'>Other</option>"
                        + "</select>"))
                .append(field("Breed", "<input type='text' name='breed' placeholder='e.g. Labrador'>"))
                .append(field("Gender", "<select name='gender'>"
                        + "<option value='Male'>Male</option>"
                        + "<option value='Female'>Female</option>"
                        + "<option value='Unknown'>Unknown</option>"
                        + "</select>"))
                .append(field("Date of Birth", "<input type='date' name='dateOfBirth'>"))
                .append(field("Weight (kg)", "<input type='number' step='0.1' min='0' name='weightKg' value='5.0'>"))
                .append(field("Owner Name *", "<input type='text' name='ownerName' required placeholder='Full name'>"))
                .append(field("Owner Phone *", "<input type='text' name='ownerPhone' required placeholder='Contact number'>"))
                .append("<div class='form-field full-width'><label>Clinical Notes / Allergies</label>")
                .append("<textarea name='notes' rows='2' placeholder='Allergies, temperament, microchip ID...'></textarea></div>")
                .append("<div class='form-actions full-width'><button type='submit' class='btn btn-primary'>Register Pet</button></div>")
                .append("</form></section>");
        }

        return layout("Veterinary Clinic - Pet Treatment & Vaccination Book", body.toString(), false, session);
    }

    public static String petBookPage(ClinicStore store, Pet pet, Session session) {
        boolean isAdmin = session.isAdmin();
        List<VaccinationRecord> vaccinations = store.getVaccinationsForPet(pet.getId());
        List<TreatmentRecord> treatments = store.getTreatmentsForPet(pet.getId());
        String today = LocalDate.now().toString();
        String nextYear = LocalDate.now().plusYears(1).toString();

        StringBuilder body = new StringBuilder();
        body.append("<div class='top-actions no-print'>")
            .append("<a class='btn btn-ghost' href='/'>&larr; Back to Dashboard</a>")
            .append("<button type='button' class='btn btn-primary' onclick='window.print()'>Print Pet Health Book</button>")
            .append("</div>");

        // Pet Profile Header Card
        body.append("<section class='card profile-card'>")
            .append("<div class='row-between'>")
            .append("<div>")
            .append("<span class='pill'>").append(esc(pet.getId())).append("</span>")
            .append("<h2 class='pet-title'>").append(esc(pet.getName())).append("</h2>")
            .append("<p class='muted'>").append(esc(pet.getSpecies())).append(" &bull; ").append(esc(pet.getBreed()))
            .append(" &bull; ").append(esc(pet.getGender())).append("</p>")
            .append("</div>");
        if (isAdmin) {
            body.append("<form method='POST' action='/pets/delete' class='no-print' onsubmit=\"return confirm('Delete this pet and all its records?');\">")
                .append("<input type='hidden' name='petId' value='").append(esc(pet.getId())).append("'>")
                .append("<button type='submit' class='btn btn-danger btn-sm'>Delete Pet</button>")
                .append("</form>");
        }
        body.append("</div>")
            .append("<div class='meta-grid'>")
            .append(metaItem("Date of Birth", pet.getDateOfBirth().isEmpty() ? "N/A" : pet.getDateOfBirth()))
            .append(metaItem("Weight", formatNum(pet.getWeightKg()) + " kg"))
            .append(metaItem("Owner", pet.getOwnerName()))
            .append(metaItem("Phone", pet.getOwnerPhone()))
            .append("</div>");
        if (!pet.getNotes().isEmpty()) {
            body.append("<div class='notes-box'><strong>Notes / Allergies:</strong> ").append(esc(pet.getNotes())).append("</div>");
        }

        // Collapsible Edit Pet Details (Admin only)
        if (isAdmin) {
            body.append("<details class='no-print edit-details'><summary>Edit Pet Profile</summary>")
                .append("<form method='POST' action='/pets/update' class='form-grid' style='margin-top:12px;'>")
                .append("<input type='hidden' name='petId' value='").append(esc(pet.getId())).append("'>")
                .append(field("Pet Name *", "<input type='text' name='name' required value='" + esc(pet.getName()) + "'>"))
                .append(field("Species *", "<input type='text' name='species' required value='" + esc(pet.getSpecies()) + "'>"))
                .append(field("Breed", "<input type='text' name='breed' value='" + esc(pet.getBreed()) + "'>"))
                .append(field("Gender", "<input type='text' name='gender' value='" + esc(pet.getGender()) + "'>"))
                .append(field("Date of Birth", "<input type='date' name='dateOfBirth' value='" + esc(pet.getDateOfBirth()) + "'>"))
                .append(field("Weight (kg)", "<input type='number' step='0.1' min='0' name='weightKg' value='" + formatNum(pet.getWeightKg()) + "'>"))
                .append(field("Owner Name *", "<input type='text' name='ownerName' required value='" + esc(pet.getOwnerName()) + "'>"))
                .append(field("Owner Phone *", "<input type='text' name='ownerPhone' required value='" + esc(pet.getOwnerPhone()) + "'>"))
                .append("<div class='form-field full-width'><label>Notes / Allergies</label>")
                .append("<textarea name='notes' rows='2'>").append(esc(pet.getNotes())).append("</textarea></div>")
                .append("<div class='form-actions full-width'><button type='submit' class='btn btn-primary btn-sm'>Save Changes</button></div>")
                .append("</form></details>");
        }
        body.append("</section>");

        // Vaccination Book Section
        body.append("<section class='card'>")
            .append("<div class='card-header'><h2>Vaccination Record Book (").append(vaccinations.size()).append(")</h2></div>");
        if (vaccinations.isEmpty()) {
            body.append("<p class='empty-state'>No vaccinations recorded yet.</p>");
        } else {
            body.append("<div class='table-wrap'><table><thead><tr>")
                .append("<th>Date Given</th><th>Vaccine</th><th>Batch / Lot #</th><th>Veterinarian</th><th>Next Due</th><th>Status</th><th>Notes</th>");
            if (isAdmin) {
                body.append("<th class='no-print'>Action</th>");
            }
            body.append("</tr></thead><tbody>");
            for (VaccinationRecord v : vaccinations) {
                String status = ClinicStore.vaccinationStatus(v.getNextDueDate());
                body.append("<tr>")
                    .append("<td>").append(esc(v.getDateGiven())).append("</td>")
                    .append("<td><strong>").append(esc(v.getVaccineName())).append("</strong></td>")
                    .append("<td><code>").append(esc(v.getBatchNumber())).append("</code></td>")
                    .append("<td>").append(esc(v.getVeterinarian())).append("</td>")
                    .append("<td>").append(esc(v.getNextDueDate())).append("</td>")
                    .append("<td>").append(statusBadge(status)).append("</td>")
                    .append("<td>").append(esc(v.getNotes())).append("</td>");
                if (isAdmin) {
                    body.append("<td class='no-print'>")
                        .append("<form method='POST' action='/vaccinations/delete' onsubmit=\"return confirm('Delete this vaccination record?');\">")
                        .append("<input type='hidden' name='petId' value='").append(esc(pet.getId())).append("'>")
                        .append("<input type='hidden' name='vaccinationId' value='").append(esc(v.getId())).append("'>")
                        .append("<button type='submit' class='btn btn-danger btn-xs'>Delete</button></form>")
                        .append("</td>");
                }
                body.append("</tr>");
            }
            body.append("</tbody></table></div>");
        }

        if (isAdmin) {
            body.append("<div class='sub-form no-print'><h3>+ Add Vaccination</h3>")
                .append("<form method='POST' action='/vaccinations/add' class='form-grid'>")
                .append("<input type='hidden' name='petId' value='").append(esc(pet.getId())).append("'>")
                .append(field("Vaccine Name *", "<input type='text' name='vaccineName' required placeholder='e.g. Rabies, DHPP, FVRCP'>"))
                .append(field("Date Given *", "<input type='date' name='dateGiven' required value='" + today + "'>"))
                .append(field("Next Due Date", "<input type='date' name='nextDueDate' value='" + nextYear + "'>"))
                .append(field("Batch / Lot #", "<input type='text' name='batchNumber' placeholder='e.g. LOT-2026-A'>"))
                .append(field("Veterinarian *", "<input type='text' name='veterinarian' required placeholder='Dr. Name'>"))
                .append(field("Notes", "<input type='text' name='notes' placeholder='Reaction or booster notes'>"))
                .append("<div class='form-actions full-width'><button type='submit' class='btn btn-primary'>Record Vaccination</button></div>")
                .append("</form></div>");
        }
        body.append("</section>");

        // Treatment Book Section
        body.append("<section class='card'>")
            .append("<div class='card-header'><h2>Treatment &amp; Clinical History (").append(treatments.size()).append(")</h2></div>");
        if (treatments.isEmpty()) {
            body.append("<p class='empty-state'>No treatments recorded yet.</p>");
        } else {
            body.append("<div class='table-wrap'><table><thead><tr>")
                .append("<th>Visit Date</th><th>Diagnosis / Symptoms</th><th>Treatment Provided</th><th>Medication &amp; Dosage</th><th>Veterinarian</th><th>Follow-Up</th><th>Fee</th>");
            if (isAdmin) {
                body.append("<th class='no-print'>Action</th>");
            }
            body.append("</tr></thead><tbody>");
            for (TreatmentRecord t : treatments) {
                body.append("<tr>")
                    .append("<td>").append(esc(t.getVisitDate())).append("</td>")
                    .append("<td><strong>").append(esc(t.getDiagnosis())).append("</strong></td>")
                    .append("<td>").append(esc(t.getTreatment())).append("</td>")
                    .append("<td>").append(esc(t.getMedication())).append("</td>")
                    .append("<td>").append(esc(t.getVeterinarian())).append("</td>")
                    .append("<td>").append(esc(t.getFollowUpDate())).append("</td>")
                    .append("<td>$").append(String.format(Locale.US, "%.2f", t.getCost())).append("</td>");
                if (isAdmin) {
                    body.append("<td class='no-print'>")
                        .append("<form method='POST' action='/treatments/delete' onsubmit=\"return confirm('Delete this treatment record?');\">")
                        .append("<input type='hidden' name='petId' value='").append(esc(pet.getId())).append("'>")
                        .append("<input type='hidden' name='treatmentId' value='").append(esc(t.getId())).append("'>")
                        .append("<button type='submit' class='btn btn-danger btn-xs'>Delete</button></form>")
                        .append("</td>");
                }
                body.append("</tr>");
            }
            body.append("</tbody></table></div>");
        }

        if (isAdmin) {
            body.append("<div class='sub-form no-print'><h3>+ Add Treatment Record</h3>")
                .append("<form method='POST' action='/treatments/add' class='form-grid'>")
                .append("<input type='hidden' name='petId' value='").append(esc(pet.getId())).append("'>")
                .append(field("Visit Date *", "<input type='date' name='visitDate' required value='" + today + "'>"))
                .append(field("Diagnosis / Symptoms *", "<input type='text' name='diagnosis' required placeholder='e.g. Ear infection, Fever'>"))
                .append(field("Treatment Given *", "<input type='text' name='treatment' required placeholder='Procedure or care given'>"))
                .append(field("Medication / Dosage", "<input type='text' name='medication' placeholder='Medicine, dose, duration'>"))
                .append(field("Veterinarian *", "<input type='text' name='veterinarian' required placeholder='Dr. Name'>"))
                .append(field("Follow-Up Date", "<input type='date' name='followUpDate'>"))
                .append(field("Fee ($)", "<input type='number' step='0.01' min='0' name='cost' value='0.00'>"))
                .append("<div class='form-actions full-width'><button type='submit' class='btn btn-primary'>Record Treatment</button></div>")
                .append("</form></div>");
        }
        body.append("</section>");

        return layout(pet.getName() + " - Treatment & Vaccination Book", body.toString(), true, session);
    }

    public static String errorPage(String title, String message, Session session) {
        String body = "<section class='card'><h2>" + esc(title) + "</h2><p style='margin:10px 0 16px;'>" + esc(message)
                + "</p><a class='btn btn-primary' href='/'>Return to Dashboard</a></section>";
        return layout(title + " - Veterinary Clinic", body, false, session);
    }

    private static String statCard(String label, String value, String accentClass) {
        return "<div class='stat-card " + accentClass + "'>"
                + "<div class='stat-value'>" + esc(value) + "</div>"
                + "<div class='stat-label'>" + esc(label) + "</div>"
                + "</div>";
    }

    private static String metaItem(String label, String value) {
        return "<div class='meta-item'><span class='meta-label'>" + esc(label)
                + "</span><span class='meta-val'>" + esc(value) + "</span></div>";
    }

    private static String field(String label, String inputHtml) {
        return "<div class='form-field'><label>" + label + "</label>" + inputHtml + "</div>";
    }

    private static String statusBadge(String status) {
        String cls = switch (status) {
            case "Overdue" -> "badge-red";
            case "Due Soon" -> "badge-amber";
            default -> "badge-green";
        };
        return "<span class='badge " + cls + "'>" + esc(status) + "</span>";
    }

    private static String formatNum(double val) {
        return String.format(Locale.US, "%.1f", val);
    }

    private static String layout(String title, String content, boolean isDetailPage, Session session) {
        StringBuilder nav = new StringBuilder();
        if (session != null) {
            String roleBadgeClass = session.isAdmin() ? "role-admin" : "role-user";
            nav.append("<div class='header-actions no-print'>")
               .append("<span class='user-chip'>")
               .append(esc(session.displayName()))
               .append(" &middot; <code>").append(esc(session.userId())).append("</code>")
               .append(" <span class='role-badge ").append(roleBadgeClass).append("'>").append(session.role().name()).append("</span>")
               .append("</span>");
            if (isDetailPage) {
                nav.append("<a class='btn btn-sm' href='/'>Dashboard</a>");
            } else if (session.isAdmin()) {
                nav.append("<a class='btn btn-sm' href='#register-pet'>+ Register Pet</a>");
            }
            nav.append("<form method='POST' action='/logout' style='display:inline;'>")
               .append("<button type='submit' class='btn btn-sm btn-logout'>Logout</button>")
               .append("</form>")
               .append("</div>");
        }

        return "<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                + "<title>" + esc(title) + "</title>"
                + "<style>"
                + "*{box-sizing:border-box;margin:0;padding:0;}"
                + "body{font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;background:#f4f7fb;color:#1e293b;line-height:1.5;}"
                + "header{background:linear-gradient(135deg,#0f766e,#0d9488);color:#fff;padding:18px 24px;box-shadow:0 2px 10px rgba(15,118,110,.2);}"
                + ".header-inner{max-width:1160px;margin:0 auto;display:flex;justify-content:space-between;align-items:center;gap:16px;flex-wrap:wrap;}"
                + "header h1{font-size:1.35rem;font-weight:700;}"
                + "header p{font-size:.88rem;opacity:.9;}"
                + ".header-actions{display:flex;align-items:center;gap:10px;flex-wrap:wrap;}"
                + ".user-chip{background:rgba(255,255,255,.15);padding:5px 10px;border-radius:999px;font-size:.84rem;display:inline-flex;align-items:center;gap:6px;}"
                + ".role-badge{font-size:.7rem;font-weight:700;padding:2px 7px;border-radius:999px;text-transform:uppercase;}"
                + ".role-admin{background:#fef3c7;color:#92400e;}"
                + ".role-user{background:#dbeafe;color:#1e40af;}"
                + ".btn-logout{background:rgba(15,23,42,.25);border-color:rgba(255,255,255,.35);color:#fff;}"
                + ".btn-logout:hover{background:rgba(15,23,42,.4);}"
                + "main{max-width:1160px;margin:24px auto;padding:0 16px 48px;display:flex;flex-direction:column;gap:20px;}"
                + ".login-wrap{display:flex;justify-content:center;align-items:center;min-height:68vh;}"
                + ".login-card{width:100%;max-width:430px;padding:28px;}"
                + ".login-head{margin-bottom:18px;}"
                + ".login-head h2{font-size:1.35rem;color:#0f172a;margin-bottom:4px;}"
                + ".login-form{display:flex;flex-direction:column;gap:14px;}"
                + ".btn-block{width:100%;padding:10px 14px;font-size:.95rem;text-align:center;}"
                + ".alert-error{background:#fee2e2;color:#991b1b;border:1px solid #fecaca;padding:10px 12px;border-radius:8px;font-size:.88rem;margin-bottom:14px;}"
                + ".alert-success{background:#dcfce7;color:#166534;border:1px solid #bbf7d0;padding:10px 12px;border-radius:8px;font-size:.88rem;margin-bottom:14px;}"
                + ".auth-switch{margin-top:16px;text-align:center;font-size:.88rem;color:#475569;}"
                + ".auth-switch a{color:#0f766e;font-weight:600;text-decoration:none;}"
                + ".auth-switch a:hover{text-decoration:underline;}"
                + ".stats-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:16px;}"
                + ".stat-card{background:#fff;border-radius:12px;padding:18px 20px;box-shadow:0 1px 4px rgba(15,23,42,.08);border-left:4px solid #0d9488;}"
                + ".accent-blue{border-left-color:#2563eb;}.accent-purple{border-left-color:#7c3aed;}.accent-amber{border-left-color:#d97706;}"
                + ".stat-value{font-size:1.85rem;font-weight:700;color:#0f172a;}"
                + ".stat-label{font-size:.85rem;color:#64748b;margin-top:2px;}"
                + ".card{background:#fff;border-radius:12px;padding:20px 22px;box-shadow:0 1px 4px rgba(15,23,42,.08);}"
                + ".card-header{margin-bottom:14px;padding-bottom:10px;border-bottom:1px solid #e2e8f0;}"
                + ".card-header h2{font-size:1.12rem;color:#0f172a;}"
                + ".row-between{display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;}"
                + ".search-form{display:flex;gap:8px;flex-wrap:wrap;}"
                + "input,select,textarea{width:100%;padding:8px 10px;border:1px solid #cbd5e1;border-radius:8px;font-size:.92rem;font-family:inherit;background:#fff;}"
                + ".search-form input{width:250px;}"
                + "input:focus,select:focus,textarea:focus{outline:none;border-color:#0d9488;box-shadow:0 0 0 3px rgba(13,148,136,.15);}"
                + ".form-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:14px;}"
                + ".form-field label{display:block;font-size:.82rem;font-weight:600;color:#475569;margin-bottom:4px;}"
                + ".full-width{grid-column:1 / -1;}"
                + ".form-actions{display:flex;justify-content:flex-end;margin-top:4px;}"
                + ".sub-form{margin-top:18px;padding-top:16px;border-top:1px dashed #cbd5e1;}"
                + ".sub-form h3{font-size:1rem;margin-bottom:12px;color:#0f766e;}"
                + ".table-wrap{overflow-x:auto;}"
                + "table{width:100%;border-collapse:collapse;font-size:.9rem;}"
                + "th,td{text-align:left;padding:10px 10px;border-bottom:1px solid #e2e8f0;vertical-align:top;}"
                + "th{font-size:.78rem;text-transform:uppercase;letter-spacing:.04em;color:#64748b;background:#f8fafc;}"
                + "tr:hover td{background:#f8fafc;}"
                + ".btn{display:inline-block;padding:8px 14px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;color:#1e293b;text-decoration:none;font-size:.88rem;font-weight:600;cursor:pointer;}"
                + ".btn-primary{background:#0d9488;border-color:#0d9488;color:#fff;}"
                + ".btn-primary:hover{background:#0f766e;}"
                + ".btn-ghost{background:#f8fafc;color:#334155;}"
                + ".btn-danger{background:#dc2626;border-color:#dc2626;color:#fff;}"
                + ".btn-sm{padding:6px 10px;font-size:.82rem;}"
                + ".btn-xs{padding:4px 8px;font-size:.78rem;}"
                + ".badge{display:inline-block;padding:3px 9px;border-radius:999px;font-size:.76rem;font-weight:700;}"
                + ".badge-green{background:#dcfce7;color:#166534;}"
                + ".badge-amber{background:#fef3c7;color:#92400e;}"
                + ".badge-red{background:#fee2e2;color:#991b1b;}"
                + ".pill{display:inline-block;background:#ccfbf1;color:#0f766e;font-weight:700;font-size:.78rem;padding:2px 8px;border-radius:6px;margin-bottom:6px;}"
                + ".pet-title{font-size:1.5rem;color:#0f172a;}"
                + ".meta-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:12px;margin-top:16px;padding:14px;background:#f8fafc;border-radius:10px;}"
                + ".meta-label{display:block;font-size:.76rem;color:#64748b;text-transform:uppercase;}"
                + ".meta-val{font-weight:600;color:#0f172a;}"
                + ".notes-box{margin-top:12px;padding:10px 14px;background:#fffbeb;border:1px solid #fde68a;border-radius:8px;font-size:.9rem;}"
                + ".edit-details{margin-top:14px;}"
                + ".edit-details summary{cursor:pointer;font-weight:600;color:#0f766e;font-size:.9rem;}"
                + ".top-actions{display:flex;justify-content:space-between;align-items:center;gap:12px;}"
                + ".empty-state{color:#64748b;padding:12px 0;font-style:italic;}"
                + ".muted{color:#64748b;font-size:.86rem;}"
                + "code{background:#f1f5f9;padding:2px 5px;border-radius:4px;font-size:.82rem;}"
                + "@media print{.no-print,header a,header form{display:none !important;}body{background:#fff;}main{margin:0;padding:0;}.card{box-shadow:none;border:1px solid #cbd5e1;}}"
                + "</style></head><body>"
                + "<header><div class='header-inner'><div>"
                + "<h1>Veterinary Clinic &mdash; Pet Treatment &amp; Vaccination Book</h1>"
                + "<p>Pure Java Web Application (JDK HttpServer + File Storage)</p>"
                + "</div>"
                + nav
                + "</div></header>"
                + "<main>" + content + "</main>"
                + "</body></html>";
    }

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
