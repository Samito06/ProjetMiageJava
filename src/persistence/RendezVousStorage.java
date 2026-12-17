package persistence;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import model.rendezvous.Creneau;
import model.rendezvous.RendezVous;
import model.rendezvous.StatutRdv;

/**
 * Sauvegarde des rendez-vous dans un fichier texte : une ligne par rendez-vous,
 * les informations séparées par une tabulation. Comme ça, l'historique n'est pas perdu
 * quand on quitte l'application (US.P.S.4, US.P.S.5, US.P.S.6).
 */
public class RendezVousStorage {
    private static final String SEPARATEUR = "\t";
    private final Path fichier;

    public RendezVousStorage(Path fichier) {
        this.fichier = fichier;
    }

    // Lit tous les rendez-vous du fichier (liste vide si le fichier n'existe pas encore)
    public List<RendezVous> lireTous() throws IOException {
        List<RendezVous> liste = new ArrayList<>();
        if (!Files.exists(fichier)) {
            return liste;
        }
        for (String ligne : Files.readAllLines(fichier)) {
            if (!ligne.isBlank()) {
                liste.add(lireLigne(ligne));
            }
        }
        return liste;
    }

    // Les rendez-vous d'un patient
    public List<RendezVous> lirePourPatient(UUID idPatient) throws IOException {
        List<RendezVous> resultat = new ArrayList<>();
        for (RendezVous rdv : lireTous()) {
            if (rdv.getIdPatient().equals(idPatient)) {
                resultat.add(rdv);
            }
        }
        return resultat;
    }

    // Les rendez-vous d'un médecin (pour vérifier qu'un créneau est libre)
    public List<RendezVous> lirePourMedecin(UUID idMedecin) throws IOException {
        List<RendezVous> resultat = new ArrayList<>();
        for (RendezVous rdv : lireTous()) {
            if (rdv.getIdMedecin().equals(idMedecin)) {
                resultat.add(rdv);
            }
        }
        return resultat;
    }

    // Ajoute le rendez-vous, ou le remplace s'il existe déjà (même id), puis réécrit le fichier
    public void enregistrer(RendezVous rendezVous) throws IOException {
        List<RendezVous> tous = lireTous();
        boolean remplace = false;
        for (int i = 0; i < tous.size(); i++) {
            if (tous.get(i).getId().equals(rendezVous.getId())) {
                tous.set(i, rendezVous);
                remplace = true;
            }
        }
        if (!remplace) {
            tous.add(rendezVous);
        }
        List<String> lignes = new ArrayList<>();
        for (RendezVous rdv : tous) {
            lignes.add(ecrireLigne(rdv));
        }
        Files.createDirectories(fichier.toAbsolutePath().getParent());
        Files.write(fichier, lignes);
    }

    private String ecrireLigne(RendezVous rdv) {
        return String.join(SEPARATEUR,
                rdv.getId().toString(),
                rdv.getIdPatient().toString(),
                rdv.getIdMedecin().toString(),
                nettoyer(rdv.getNomMedecin()),
                nettoyer(rdv.getSpecialite()),
                rdv.getCreneau().getDebut().toString(),
                rdv.getCreneau().getFin().toString(),
                nettoyer(rdv.getMotif()),
                rdv.getStatut().name(),
                rdv.getMontantPaye().toPlainString(),
                rdv.getMontantDu().toPlainString(),
                rdv.estADecider() ? "A_DECIDER" : rdv.getBloqueJusquau() == null ? "AUCUN"
                        : (rdv.estConteste() ? "CONTESTE:" : "BLOQUE:") + rdv.getBloqueJusquau());
    }

    private RendezVous lireLigne(String ligne) throws IOException {
        String[] champs = ligne.split(SEPARATEUR);
        if (champs.length != 12) {
            throw new IOException("Une ligne du fichier des rendez-vous est invalide.");
        }
        try {
            Creneau creneau = new Creneau(LocalDateTime.parse(champs[5]), LocalDateTime.parse(champs[6]));
            RendezVous rdv = new RendezVous(UUID.fromString(champs[0]), UUID.fromString(champs[1]),
                    UUID.fromString(champs[2]), champs[3], champs[4], creneau, champs[7],
                    StatutRdv.valueOf(champs[8]));
            rdv.restaurerPaiements(new BigDecimal(champs[9]), new BigDecimal(champs[10]));
            // Ancien format : "true" (blocage automatique, définitif) devient une décision à prendre par le médecin
            String blocage = champs[11];
            LocalDate fin = blocage.contains(":") ? LocalDate.parse(blocage.substring(blocage.indexOf(':') + 1)) : null;
            rdv.restaurerBlocage(blocage.equals("A_DECIDER") || blocage.equals("true"), fin, blocage.startsWith("CONTESTE"));
            return rdv;
        } catch (RuntimeException erreur) {
            throw new IOException("Une ligne du fichier des rendez-vous est invalide.", erreur);
        }
    }

    // Une tabulation ou un retour à la ligne dans le motif casserait le fichier : on les remplace par un espace
    private String nettoyer(String texte) {
        return texte.replace("\t", " ").replace("\n", " ").replace("\r", " ");
    }
}
