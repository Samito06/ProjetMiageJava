package model.utilisateur;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import model.medical.Ordonnance;

/** Pharmacie : medicaments, stock et delivrance des ordonnances (US.PH1 a US.PH4). */
public class Pharmaceutique extends Utilisateur {
    @Override
    public String consulterDonneesPersonnelles() {
        return super.consulterDonneesPersonnelles()
                + "\nPharmacie : " + getNomPharmacie()
                + "\nAdresse de la pharmacie : " + getAdresse() + "\n";
    }

    private String nomPharmacie;
    private String adresse;
    private final Map<String, Integer> stock = new HashMap<>();                  // medicament -> quantite
    private final Map<String, List<String>> specialites = new HashMap<>();       // medicament -> specialites

    public Pharmaceutique(UUID id, String nom, String prenom, LocalDate dateNaissance, String email,
                          String nomPharmacie, String adresse) {
        super(id, nom, prenom, dateNaissance, email);
        this.nomPharmacie = nomPharmacie;
        this.adresse = adresse;
    }

    // Utilise a l'inscription et a la lecture du fichier des comptes :
    // le nom et l'adresse de la pharmacie se renseignent ensuite avec renseignerPharmacie().
    public Pharmaceutique(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        this(id, nom, prenom, dateNaissance, email, "", "");
    }

    public void renseignerPharmacie(String nomPharmacie, String adresse) {
        this.nomPharmacie = nomPharmacie.strip();
        this.adresse = adresse.strip();
    }

    // US.PH1 : renseigner un medicament, sa quantite en stock et les specialites concernees.
    public void configurerMedicament(String nom, int quantite, List<String> specialitesConcernees) {
        nom = nom.strip();
        if (nom.isEmpty()) {
            throw new IllegalArgumentException("Le nom du médicament est obligatoire.");
        }
        if (nom.contains(";")) {   // ; sépare les colonnes du fichier de stock
            throw new IllegalArgumentException("Le nom du médicament ne doit pas contenir ;");
        }
        if (quantite < 0) {
            throw new IllegalArgumentException("La quantité ne peut pas être négative.");
        }
        stock.put(nom, quantite);
        specialites.put(nom, new ArrayList<>(specialitesConcernees));
    }

    // US.PH2 : retrouver l'ordonnance que le patient presente (il donne son code secret).
    // Avec un code aléatoire, une pharmacie ne peut pas ouvrir les ordonnances des autres patients.
    // La pharmacie ne lit ensuite que getMedicaments() : jamais le motif ni le dossier du patient.
    public Ordonnance consulterOrdonnance(String code) {
        Ordonnance ordonnance = Ordonnance.trouverParCode(code);
        if (ordonnance == null) {
            throw new IllegalArgumentException("Aucune ordonnance ne correspond à ce code.");
        }
        return ordonnance;
    }

    // US.PH3 + US.PH4 : delivrer les medicaments choisis et baisser le stock.
    // On verifie tout avant de modifier : soit tout passe, soit rien ne change.
    public void delivrer(Ordonnance o, List<String> medicaments) {
        for (String nom : medicaments) {
            if (!o.contient(nom)) {
                throw new IllegalArgumentException(nom + " n'est pas sur l'ordonnance.");
            }
            if (o.estDelivre(nom)) {
                throw new IllegalArgumentException(nom + " a déjà été délivré.");
            }
            if (getQuantite(nom) <= 0) {
                throw new IllegalArgumentException(nom + " est en rupture de stock.");
            }
        }
        for (String nom : medicaments) {
            stock.put(nom, getQuantite(nom) - 1);   // US.PH4 : le stock baisse
            o.marquerDelivre(nom);                  // US.PH3 : l'ordonnance retient ce qui est donne
        }
    }

    // US.PH4 : alerte de rupture
    public List<String> getMedicamentsEnRupture() {
        List<String> rupture = new ArrayList<>();
        for (Map.Entry<String, Integer> ligne : stock.entrySet()) {
            if (ligne.getValue() == 0) {
                rupture.add(ligne.getKey());
            }
        }
        return rupture;
    }

    public int getQuantite(String nom) {
        return stock.getOrDefault(nom, 0);
    }

    public Map<String, Integer> getStock() {
        return Collections.unmodifiableMap(stock);
    }

    public List<String> getSpecialites(String nom) {
        return Collections.unmodifiableList(specialites.getOrDefault(nom, new ArrayList<>()));
    }

    public String getNomPharmacie() {
        return nomPharmacie;
    }

    public String getAdresse() {
        return adresse;
    }
}
