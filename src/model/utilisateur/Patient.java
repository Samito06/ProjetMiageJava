package model.utilisateur;

import java.time.LocalDate;
import java.util.UUID;

public class Patient extends Utilisateur {
    public Patient(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }
}

