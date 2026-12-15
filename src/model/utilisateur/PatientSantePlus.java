package model.utilisateur;

import java.time.LocalDate;
import java.util.UUID;

public class PatientSantePlus extends Patient {
    public PatientSantePlus(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }
}

