package model.utilisateur;

import java.time.LocalDate;
import java.util.UUID;

public class Moderateur extends Utilisateur {
    public Moderateur(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }
}

