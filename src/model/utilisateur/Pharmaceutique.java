package model.utilisateur;

import java.time.LocalDate;
import java.util.UUID;

public class Pharmaceutique extends Utilisateur {
    public Pharmaceutique(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }
}

