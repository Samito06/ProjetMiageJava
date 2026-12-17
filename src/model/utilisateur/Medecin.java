package model.utilisateur;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import model.medical.Ordonnance;
import model.rendezvous.Creneau;
import model.rendezvous.RendezVous;
import model.rendezvous.StatutRdv;
import model.specialite.Specialite;

public class Medecin extends Utilisateur {
    private final List<Specialite> specialites = new ArrayList<>();
    private final List<String> certifications = new ArrayList<>();
    private Position positionCabinet;
    private String adresseCabinet;

    public Medecin(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }

    public Position getPositionCabinet() {
        return positionCabinet;
    }

    @Override
    public String consulterDonneesPersonnelles() {
        StringBuilder donnees = new StringBuilder(super.consulterDonneesPersonnelles());
        donnees.append("\nInformations professionnelles\n");
        donnees.append("Certifications : ").append(certifications).append('\n');
        if (adresseCabinet != null) {
            donnees.append("Adresse du cabinet : ").append(adresseCabinet).append('\n');
        }
        if (positionCabinet != null) {
            donnees.append("Position du cabinet : ").append(positionCabinet.latitude())
                    .append(", ").append(positionCabinet.longitude()).append('\n');
        }
        for (Specialite specialite : specialites) {
            donnees.append("- ").append(specialite.getLibelle()).append('\n');
            if (specialite.getHonoraires() != null) {
                donnees.append("  Honoraires : ").append(specialite.getHonoraires()).append(" EUR\n");
            }
            donnees.append("  Disponibilités : ").append(specialite.getDisponibilites()).append('\n');
        }
        return donnees.toString();
    }

    public void definirPositionCabinet(Position position) {
        positionCabinet = position;
    }

    public String getAdresseCabinet() {
        return adresseCabinet;
    }

    // US.M.18 : adresse du cabinet montrée aux patients (vide ou null : aucune adresse).
    public void renseignerAdresseCabinet(String adresse) {
        adresseCabinet = adresse == null || adresse.isBlank() ? null : adresse.strip();
    }

    public Creneau premierCreneauLibre(List<RendezVous> rendezVous) {
        return premierCreneauLibre(rendezVous, specialites);
    }

    public Creneau premierCreneauLibre(List<RendezVous> rendezVous, Specialite specialite) {
        return premierCreneauLibre(rendezVous, List.of(specialite));
    }

    private Creneau premierCreneauLibre(List<RendezVous> rendezVous, List<Specialite> specialitesAConsulter) {
        List<RendezVous> rendezVousTries = new ArrayList<>();
        for (RendezVous rdv : rendezVous) {
            if (getId().equals(rdv.getIdMedecin())) {
                rendezVousTries.add(rdv);
            }
        }
        rendezVousTries.sort(Comparator.comparing(rdv -> rdv.getCreneau().getDebut()));
        LocalDateTime maintenant = LocalDateTime.now();
        Creneau premier = null;
        for (Specialite specialite : specialitesAConsulter) {
            for (Creneau disponibilite : specialite.getDisponibilites()) {
                if (!disponibilite.getDebut().isAfter(maintenant)) {
                    continue;
                }
                LocalDateTime debut = disponibilite.getDebut();
                for (RendezVous rdv : rendezVousTries) {
                    Creneau candidat = new Creneau(debut, debut.plusMinutes(Creneau.DUREE_CONSULTATION));
                    if (rdv.occupe(candidat)) {
                        debut = rdv.getCreneau().getFin();
                    }
                }
                LocalDateTime fin = debut.plusMinutes(Creneau.DUREE_CONSULTATION);
                if (!fin.isAfter(disponibilite.getFin()) && (premier == null || debut.isBefore(premier.getDebut()))) {
                    premier = new Creneau(debut, fin);
                }
            }
        }
        return premier;
    }

    // US.M.01 : définir les spécialités pour lesquelles le médecin est référencé.
    public void ajouterSpecialite(Specialite specialite) {
        if (specialite == null) {
            throw new IllegalArgumentException("Choisis une spécialité.");
        }
        for (Specialite existante : specialites) {
            if (existante.getLibelle().equals(specialite.getLibelle())) {
                throw new IllegalArgumentException("Tu es déjà référencé comme " + specialite.getLibelle() + ".");
            }
        }
        specialites.add(specialite);
    }

    public void supprimerSpecialite(Specialite specialite) {
        if (!specialites.remove(specialite)) {
            throw new IllegalArgumentException("Tu n'es pas référencé dans cette spécialité.");
        }
    }

    public List<Specialite> getSpecialites() {
        return Collections.unmodifiableList(specialites);
    }

    // US.M.06 : diplômes et certifications fournis pour la vérification par la modération.
    public void fournirCertifications(List<String> documents) {
        for (String document : documents) {
            if (document == null || document.isBlank() || certifications.contains(document)) {
                throw new IllegalArgumentException("Document vide ou déjà fourni.");
            }
        }
        certifications.addAll(documents);
    }

    public List<String> getCertifications() {
        return Collections.unmodifiableList(certifications);
    }

    // RGPD : supprime les diplômes/scans après validation par le modérateur.
    public void supprimerCertifications() {
        certifications.clear();
    }

    // US.M.03 : plage de disponibilité à venir pour une spécialité, sans chevauchement entre deux spécialités.
    public void ajouterDisponibilite(Specialite specialite, Creneau nouvelle) {
        if (!specialites.contains(specialite)) {
            throw new IllegalArgumentException("Tu n'es pas référencé dans cette spécialité.");
        }
        if (!nouvelle.estAVenir()) {
            throw new IllegalArgumentException("La disponibilité doit être dans le futur.");
        }
        for (Specialite s : specialites) {
            for (Creneau d : s.getDisponibilites()) {
                if (d.chevauche(nouvelle)) {
                    throw new IllegalArgumentException("Chevauche " + d + " (" + s.getLibelle() + ").");
                }
            }
        }
        specialite.ajouterDisponibilite(nouvelle);
    }

    // US.M.09 et US.M.17 : ordonnance pour un patient, avec médicaments, analyses et/ou spécialistes à consulter.
    // specialistes : chaque médecin à consulter, avec la spécialité pour laquelle on l'adresse.
    public Ordonnance redigerOrdonnance(UUID idPatient, List<String> medicaments, List<String> analyses,
                                        Map<Medecin, String> specialistes) {
        if (medicaments.isEmpty() && analyses.isEmpty() && specialistes.isEmpty()) {
            throw new IllegalArgumentException("L'ordonnance doit contenir un médicament, une analyse ou un spécialiste.");
        }
        Ordonnance ordonnance = new Ordonnance(idPatient, getId());
        for (String medicament : medicaments) {
            ordonnance.ajouterMedicament(medicament);
        }
        for (String analyse : analyses) {
            ordonnance.ajouterAnalyse(analyse);
        }
        specialistes.forEach(ordonnance::ajouterSpecialiste);
        return ordonnance;
    }

    // US.M.15 : mes rendez-vous à venir (hors annulés), du plus proche au plus lointain.
    public List<RendezVous> consulterAgenda(List<RendezVous> rendezVous) {
        return rendezVous.stream()
                .filter(r -> getId().equals(r.getIdMedecin()) && r.getStatut() != StatutRdv.ANNULE
                        && r.getCreneau().estAVenir())
                .sorted(Comparator.comparing(r -> r.getCreneau().getDebut()))
                .toList();
    }

    // US.M.10 : copie des résultats d'analyses de mes ordonnances.
    public List<Ordonnance> consulterResultatsAnalyses() {
        return Ordonnance.toutes().stream()
                .filter(o -> getId().equals(o.getIdMedecin()) && !o.getResultatsAnalyses().isEmpty())
                .toList();
    }

    public boolean exerce(String specialite) {
        for (Specialite s : specialites) {
            if (s.getLibelle().equals(specialite)) {
                return true;
            }
        }
        return false;
    }

    // US.M.03 : vrai si le créneau tient entièrement dans une disponibilité du médecin pour cette spécialité.
    public boolean estDisponible(String specialite, Creneau creneau) {
        for (Specialite s : specialites) {
            for (Creneau d : s.getDisponibilites()) {
                if (s.getLibelle().equals(specialite) && !creneau.getDebut().isBefore(d.getDebut())
                        && !creneau.getFin().isAfter(d.getFin())) {
                    return true;
                }
            }
        }
        return false;
    }
}
