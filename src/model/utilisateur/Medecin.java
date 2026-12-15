package model.utilisateur;

import java.time.LocalDate;
import java.util.UUID;

public class Medecin extends Utilisateur {
    public Medecin(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }
}

