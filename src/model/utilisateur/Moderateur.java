package model.utilisateur;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Modérateur chargé de vérifier les documents et de valider les profils médecins. */
public class Moderateur extends Utilisateur {

    private final Map<UUID, Boolean> statutsValidation = new HashMap<>();
    private final Map<UUID, String> mentionsVerification = new HashMap<>();
    private final Map<UUID, String> motifsRefus = new HashMap<>();
    private final List<String> historiqueDecisions = new ArrayList<>();

    public Moderateur(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }

    // US.MR.1 : consulter les diplômes et certifications transmis par un médecin.
    public List<String> consulterCertifications(Medecin medecin) {
        if (medecin == null) {
            throw new IllegalArgumentException("Le médecin ne peut pas être null.");
        }
        return medecin.getCertifications();
    }

    // US.MR.4 : consulter les dossiers médecins en attente de vérification, dans un ordre organisé.
    public List<Medecin> consulterDossiersEnAttente(List<Medecin> medecins) {
        if (medecins == null) {
            throw new IllegalArgumentException("La liste des médecins ne peut pas être null.");
        }
        List<Medecin> enAttente = new ArrayList<>();
        for (Medecin medecin : medecins) {
            if (medecin != null && !statutsValidation.containsKey(medecin.getId())) {
                enAttente.add(medecin);
            }
        }
        // D'abord les dossiers ayant déjà fourni un document, puis ordre alphabétique (nom, prénom)
        enAttente.sort(Comparator
                .comparing((Medecin m) -> m.getCertifications().isEmpty())
                .thenComparing(Medecin::getNom, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Medecin::getPrenom, String.CASE_INSENSITIVE_ORDER));
        return enAttente;
    }

    // US.MR.2 : accepter ou refuser le profil d'un médecin après vérification.
    public void validerMedecin(Medecin medecin, boolean accepte, String motif) {
        if (medecin == null) {
            throw new IllegalArgumentException("Le médecin ne peut pas être null.");
        }
        if (estMedecinVerifie(medecin)) {
            throw new IllegalArgumentException("Ce médecin est déjà validé.");
        }

        LocalDate date = LocalDate.now();
        UUID idMedecin = medecin.getId();

        if (accepte) {
            if (medecin.getCertifications().isEmpty()) {
                throw new IllegalArgumentException("Impossible de valider : aucun document fourni.");
            }
            String mention = "vérifié le " + date + " par " + getPrenom() + " " + getNom();
            statutsValidation.put(idMedecin, true);
            mentionsVerification.put(idMedecin, mention);
            motifsRefus.remove(idMedecin);
            historiqueDecisions.add(date + " - Accepté (" + idMedecin + ")");
        } else {
            if (motif == null || motif.isBlank()) {
                throw new IllegalArgumentException("Un motif est obligatoire en cas de refus.");
            }
            String motifPropre = motif.strip();
            statutsValidation.put(idMedecin, false);
            mentionsVerification.remove(idMedecin);
            motifsRefus.put(idMedecin, motifPropre);
            historiqueDecisions.add(date + " - Refusé (" + idMedecin + ") : " + motifPropre);
        }
    }

    public boolean estMedecinVerifie(Medecin medecin) {
        if (medecin == null) {
            return false;
        }
        return Boolean.TRUE.equals(statutsValidation.get(medecin.getId()));
    }

    public String getStatutDossier(Medecin medecin) {
        if (medecin == null || !statutsValidation.containsKey(medecin.getId())) {
            return "En attente";
        }
        return Boolean.TRUE.equals(statutsValidation.get(medecin.getId())) ? "Validé" : "Refusé";
    }

    public String getMentionVerification(Medecin medecin) {
        return medecin == null ? null : mentionsVerification.get(medecin.getId());
    }

    public String getMotifRefus(Medecin medecin) {
        return medecin == null ? null : motifsRefus.get(medecin.getId());
    }

    public List<String> getHistoriqueDecisions() {
        return Collections.unmodifiableList(historiqueDecisions);
    }

    public void chargerDecision(UUID idMedecin, boolean accepte, String detail) {
        statutsValidation.put(idMedecin, accepte);
        if (accepte) {
            mentionsVerification.put(idMedecin, detail);
            motifsRefus.remove(idMedecin);
        } else {
            motifsRefus.put(idMedecin, detail);
            mentionsVerification.remove(idMedecin);
        }
    }

    public Map<UUID, Boolean> getStatutsValidation() {
        return Collections.unmodifiableMap(statutsValidation);
    }

    public Map<UUID, String> getMentionsVerification() {
        return Collections.unmodifiableMap(mentionsVerification);
    }

    public Map<UUID, String> getMotifsRefus() {
        return Collections.unmodifiableMap(motifsRefus);
    }
}