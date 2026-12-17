package persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Liste officielle des médicaments (dossier juridique, rubrique m) :
 * Base de données publique des médicaments (BDPM), fichier CIS_bdpm.txt.
 * Source : https://base-donnees-publique.medicaments.gouv.fr, fichier téléchargé le 17/12/2026.
 *
 * Format du fichier : texte en ISO-8859-1, colonnes séparées par des tabulations, sans en-tête.
 * Colonne 2 : dénomination du médicament ; colonne 7 : état de commercialisation.
 */
public class BaseMedicaments {
    public static final Path FICHIER = Path.of("ressources/CIS_bdpm.txt");
    private static BaseMedicaments officielle;

    private final List<String> denominations = new ArrayList<>();

    public BaseMedicaments(Path fichier) throws IOException {
        for (String ligne : Files.readAllLines(fichier, StandardCharsets.ISO_8859_1)) {
            String[] colonnes = ligne.split("\t", -1);
            // On ne garde que les médicaments encore commercialisés.
            if (colonnes.length >= 7 && colonnes[6].strip().equals("Commercialisée")) {
                denominations.add(colonnes[1].strip());
            }
        }
        if (denominations.isEmpty()) {
            throw new IOException("aucun médicament lu dans " + fichier);
        }
    }

    // Chargée une seule fois, au premier besoin (médecin ou pharmacie).
    public static BaseMedicaments officielle() throws IOException {
        if (officielle == null) {
            officielle = new BaseMedicaments(FICHIER);
        }
        return officielle;
    }

    // "doliprane 1000" -> les médicaments qui contiennent tous ces mots (sans tenir compte des accents ni des majuscules).
    public List<String> rechercher(String texte, int maximum) {
        String[] mots = simplifier(texte).split("\\s+");
        List<String> trouves = new ArrayList<>();
        for (String denomination : denominations) {
            String simple = simplifier(denomination);
            boolean ok = true;
            for (String mot : mots) {
                if (!simple.contains(mot)) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                trouves.add(denomination);
                if (trouves.size() == maximum) {
                    break;
                }
            }
        }
        return trouves;
    }

    public boolean existe(String nom) {
        return denominations.contains(nom.strip());
    }

    public List<String> getDenominations() {
        return Collections.unmodifiableList(denominations);
    }

    // "Comprimé" -> "COMPRIME"
    private static String simplifier(String texte) {
        return Normalizer.normalize(texte.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase();
    }
}
