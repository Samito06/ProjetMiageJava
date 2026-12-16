package persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import model.utilisateur.Moderateur;

/**
 * Sauvegarde les décisions de modération dans un fichier texte :
 * data/moderation/decisions.txt
 *
 * Format par ligne : idMedecin;VALIDE|REFUSE;mention ou motif
 */
public class ModerationStorage {
    private final Path fichier;

    public ModerationStorage(Path fichier) {
        this.fichier = fichier;
    }

    public void sauvegarder(Moderateur moderateur) throws IOException {
        List<String> lignes = new ArrayList<>();
        for (Map.Entry<UUID, Boolean> entree : moderateur.getStatutsValidation().entrySet()) {
            UUID idMedecin = entree.getKey();
            boolean accepte = Boolean.TRUE.equals(entree.getValue());
            String statut = accepte ? "VALIDE" : "REFUSE";
            String detail = accepte
                    ? moderateur.getMentionsVerification().getOrDefault(idMedecin, "")
                    : moderateur.getMotifsRefus().getOrDefault(idMedecin, "");
            detail = detail.replace("\r", " ").replace("\n", " ");
            lignes.add(idMedecin + ";" + statut + ";" + detail);
        }
        if (fichier.getParent() != null) {
            Files.createDirectories(fichier.getParent());
        }
        Files.write(fichier, lignes);
    }

    // Recharge les décisions enregistrées ; ne fait rien si le fichier n'existe pas encore.
    public void charger(Moderateur moderateur) throws IOException {
        if (!Files.exists(fichier)) {
            return;
        }
        for (String ligne : Files.readAllLines(fichier)) {
            if (ligne.isBlank()) {
                continue;
            }
            String[] morceaux = ligne.split(";", 3);
            if (morceaux.length != 3 || (!morceaux[1].equals("VALIDE") && !morceaux[1].equals("REFUSE"))) {
                throw new IOException("Ligne invalide dans le fichier de modération : " + ligne);
            }
            try {
                UUID idMedecin = UUID.fromString(morceaux[0]);
                boolean accepte = morceaux[1].equals("VALIDE");
                moderateur.chargerDecision(idMedecin, accepte, morceaux[2]);
            } catch (IllegalArgumentException erreur) {
                throw new IOException("Identifiant invalide dans le fichier de modération : " + ligne, erreur);
            }
        }
    }
}
