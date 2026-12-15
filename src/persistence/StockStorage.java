package persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import model.utilisateur.Pharmaceutique;

/**
 * Sauvegarde la pharmacie et son stock dans un fichier texte, un fichier par pharmacie :
 * data/pharmacies/<id>.txt
 *
 * Format :
 *   ligne 1      : nomPharmacie;adresse
 *   lignes svt   : medicament;quantite;specialite1,specialite2
 */
public class StockStorage {
    private final Path dossier;

    public StockStorage(Path dossier) {
        this.dossier = dossier;
    }

    private Path fichierDe(Pharmaceutique pharmacie) {
        return dossier.resolve(pharmacie.getId() + ".txt");
    }

    public void sauvegarder(Pharmaceutique pharmacie) throws IOException {
        List<String> lignes = new ArrayList<>();
        lignes.add(pharmacie.getNomPharmacie() + ";" + pharmacie.getAdresse());
        for (Map.Entry<String, Integer> ligne : pharmacie.getStock().entrySet()) {
            String nom = ligne.getKey();
            String specialites = String.join(",", pharmacie.getSpecialites(nom));
            lignes.add(nom + ";" + ligne.getValue() + ";" + specialites);
        }
        Files.createDirectories(dossier);
        Files.write(fichierDe(pharmacie), lignes);
    }

    // Recharge le stock enregistre ; ne fait rien si la pharmacie n'a encore rien sauvegarde.
    public void charger(Pharmaceutique pharmacie) throws IOException {
        Path fichier = fichierDe(pharmacie);
        if (!Files.exists(fichier)) {
            return;
        }
        List<String> lignes = Files.readAllLines(fichier);
        if (lignes.isEmpty()) {
            return;
        }
        String[] entete = lignes.get(0).split(";", -1);
        if (entete.length == 2) {
            pharmacie.renseignerPharmacie(entete[0], entete[1]);
        }
        for (int i = 1; i < lignes.size(); i++) {
            String[] morceaux = lignes.get(i).split(";", -1);
            if (morceaux.length != 3) {
                throw new IOException("Ligne invalide dans le fichier du stock : " + lignes.get(i));
            }
            List<String> specialites = new ArrayList<>();
            if (!morceaux[2].isBlank()) {
                specialites.addAll(Arrays.asList(morceaux[2].split(",")));
            }
            try {
                pharmacie.configurerMedicament(morceaux[0], Integer.parseInt(morceaux[1]), specialites);
            } catch (IllegalArgumentException erreur) {
                throw new IOException("Ligne invalide dans le fichier du stock : " + lignes.get(i), erreur);
            }
        }
    }
}
