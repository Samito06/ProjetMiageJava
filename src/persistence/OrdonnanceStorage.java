package persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import model.medical.Ordonnance;

/**
 * Sauvegarde les ordonnances dans data/json/ordonnances.json, une ordonnance par ligne.
 * RGPD : le patient n'y figure que par son identifiant.
 */
public class OrdonnanceStorage {
    private static final Pattern ORDONNANCE = Pattern.compile("\\{\"id\": (?<id>\\d+), \"idPatient\": \"(?<patient>[0-9a-f-]+)\", "
            + "\"date\": \"(?<date>[0-9-]+)\", \"medicaments\": (?<medicaments>" + JsonStorage.LISTE + "), "
            + "\"medicamentsDelivres\": (?<delivres>" + JsonStorage.LISTE + "), "
            + "\"analyses\": (?<analyses>" + JsonStorage.LISTE + "), "
            + "\"specialistes\": (?<specialistes>" + JsonStorage.LISTE + ")"
            + "(?:, \"idMedecin\": \"(?<medecin>[0-9a-f-]+)\")?"
            + "(?:, \"resultatsAnalyses\": (?<resultats>" + JsonStorage.LISTE + "))?"
            + "(?:, \"code\": \"(?<code>[A-Z0-9-]+)\")?\\}");
    private final Path fichier;

    public OrdonnanceStorage(Path fichier) {
        this.fichier = fichier;
    }

    public void sauvegarder() throws IOException {
        List<String> lignes = new ArrayList<>();
        for (Ordonnance o : Ordonnance.toutes()) {
            lignes.add("{\"id\": " + o.getId() + ", \"idPatient\": \"" + o.getIdPatient() + "\", \"date\": \"" + o.getDate()
                    + "\", \"medicaments\": " + JsonStorage.ecrireListe(o.getMedicaments())
                    + ", \"medicamentsDelivres\": " + JsonStorage.ecrireListe(o.getMedicamentsDelivres())
                    + ", \"analyses\": " + JsonStorage.ecrireListe(o.getAnalyses())
                    + ", \"specialistes\": " + JsonStorage.ecrireListe(o.getSpecialistes())
                    + (o.getIdMedecin() == null ? "" : ", \"idMedecin\": \"" + o.getIdMedecin() + "\"")
                    + ", \"resultatsAnalyses\": " + JsonStorage.ecrireListe(o.getResultatsAnalyses())
                    + ", \"code\": \"" + o.getCode() + "\"}");
        }
        Files.createDirectories(fichier.getParent());
        Files.writeString(fichier, "[\n" + String.join(",\n", lignes) + "\n]\n");
    }

    // Recharge les ordonnances ; ne fait rien si le fichier n'existe pas encore.
    public void charger() throws IOException {
        if (!Files.exists(fichier)) {
            return;
        }
        Matcher lecteur = ORDONNANCE.matcher(Files.readString(fichier));
        while (lecteur.find()) {
            String medecin = lecteur.group("medecin"); // absent dans les ordonnances d'avant US.M.10
            Ordonnance.restaurer(Long.parseLong(lecteur.group("id")), lecteur.group("code"), UUID.fromString(lecteur.group("patient")),
                    medecin == null ? null : UUID.fromString(medecin), LocalDate.parse(lecteur.group("date")),
                    JsonStorage.lireListe(lecteur.group("medicaments")), JsonStorage.lireListe(lecteur.group("delivres")), JsonStorage.lireListe(lecteur.group("analyses")),
                    JsonStorage.lireListe(lecteur.group("specialistes")), JsonStorage.lireListe(lecteur.group("resultats")));
        }
    }
}
