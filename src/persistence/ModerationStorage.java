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
 * Sauvegarde les décisions de modération et contestations dans un fichier texte :
 * data/moderation/decisions.txt
 *
 * Formats par ligne :
 *   idMedecin;VALIDE;vérifié le <date> par <modérateur>
 *   idMedecin;REFUSE;motif du refus
 *   idMedecin;CONTESTE;motif du refus;message de contestation
 */
public class ModerationStorage {
    public record DecisionEnregistree(String statut, String detail, String contestation) {
    }

    private final Path fichier;

    public ModerationStorage(Path fichier) {
        this.fichier = fichier;
    }

    public void sauvegarder(Moderateur moderateur) throws IOException {
        List<String> lignes = new ArrayList<>();
        for (Map.Entry<UUID, Boolean> entree : moderateur.getStatutsValidation().entrySet()) {
            UUID idMedecin = entree.getKey();
            boolean accepte = Boolean.TRUE.equals(entree.getValue());
            String contestation = moderateur.getContestations().get(idMedecin);

            if (accepte) {
                String mention = nettoyer(moderateur.getMentionsVerification().getOrDefault(idMedecin, ""));
                lignes.add(idMedecin + ";VALIDE;" + mention);
            } else if (contestation != null) {
                String motif = nettoyer(moderateur.getMotifsRefus().getOrDefault(idMedecin, ""));
                lignes.add(idMedecin + ";CONTESTE;" + motif + ";" + nettoyer(contestation));
            } else {
                String motif = nettoyer(moderateur.getMotifsRefus().getOrDefault(idMedecin, ""));
                lignes.add(idMedecin + ";REFUSE;" + motif);
            }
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
            String[] morceaux = ligne.split(";", 4);
            if (morceaux.length < 3) {
                throw new IOException("Ligne invalide dans le fichier de modération : " + ligne);
            }
            UUID idMedecin;
            try {
                idMedecin = UUID.fromString(morceaux[0]);
            } catch (IllegalArgumentException erreur) {
                throw new IOException("Identifiant invalide dans le fichier de modération : " + ligne, erreur);
            }
            String statut = morceaux[1];
            if (statut.equals("VALIDE")) {
                moderateur.chargerDecision(idMedecin, true, morceaux[2]);
            } else if (statut.equals("REFUSE")) {
                moderateur.chargerDecision(idMedecin, false, morceaux[2]);
            } else if (statut.equals("CONTESTE") && morceaux.length == 4) {
                moderateur.chargerContestation(idMedecin, morceaux[2], morceaux[3]);
            } else {
                throw new IOException("Statut invalide dans le fichier de modération : " + ligne);
            }
        }
    }

    // Lit la décision enregistrée pour un médecin donné (ou null si encore en attente).
    public DecisionEnregistree lirePourMedecin(UUID idMedecin) throws IOException {
        if (!Files.exists(fichier)) {
            return null;
        }
        String idTexte = idMedecin.toString();
        for (String ligne : Files.readAllLines(fichier)) {
            if (ligne.isBlank()) {
                continue;
            }
            String[] morceaux = ligne.split(";", 4);
            if (morceaux.length >= 3 && morceaux[0].equals(idTexte)) {
                String contestation = morceaux.length == 4 ? morceaux[3] : null;
                return new DecisionEnregistree(morceaux[1], morceaux[2], contestation);
            }
        }
        return null;
    }

    // DSA : permet à un médecin refusé de contester la décision avec une justification.
    public void enregistrerContestation(UUID idMedecin, String messageContestation) throws IOException {
        if (messageContestation == null || messageContestation.isBlank()) {
            throw new IllegalArgumentException("Merci d'indiquer la raison de votre contestation.");
        }
        if (!Files.exists(fichier)) {
            throw new IllegalArgumentException("Aucune décision de refus à contester.");
        }

        String idTexte = idMedecin.toString();
        String messagePropre = nettoyer(messageContestation.strip());
        List<String> lignes = new ArrayList<>(Files.readAllLines(fichier));
        boolean modifie = false;

        for (int i = 0; i < lignes.size(); i++) {
            String ligne = lignes.get(i);
            if (ligne.isBlank()) {
                continue;
            }
            String[] morceaux = ligne.split(";", 4);
            if (morceaux.length >= 3 && morceaux[0].equals(idTexte)) {
                if (!morceaux[1].equals("REFUSE")) {
                    throw new IllegalArgumentException("Seule une décision de refus peut être contestée.");
                }
                lignes.set(i, idTexte + ";CONTESTE;" + nettoyer(morceaux[2]) + ";" + messagePropre);
                modifie = true;
                break;
            }
        }

        if (!modifie) {
            throw new IllegalArgumentException("Aucune décision de refus à contester.");
        }
        Files.write(fichier, lignes);
    }

    private static String nettoyer(String texte) {
        return texte.replace("\r", " ").replace("\n", " ").replace(";", ",");
    }
}
