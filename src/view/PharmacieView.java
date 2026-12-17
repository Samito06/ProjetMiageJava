package view;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import model.medical.Ordonnance;

/** Vue console de l'espace pharmacie : affiche et demande, sans regle metier. */
public class PharmacieView {
    private final AccueilView console;   // on reutilise la saisie de l'accueil (clavier ou console)

    public PharmacieView(AccueilView console) {
        this.console = console;
    }

    public String demanderChoix(String nomPharmacie) {
        System.out.println();
        System.out.println("=== Espace pharmacie" + (nomPharmacie.isEmpty() ? "" : " : " + nomPharmacie) + " ===");
        System.out.println("1. Renseigner un médicament (stock et spécialités)");
        System.out.println("2. Voir mon stock");
        System.out.println("3. Consulter une ordonnance");
        System.out.println("4. Délivrer une ordonnance");
        System.out.println("5. Configuration du compte");
        System.out.println("0. Quitter");
        return console.demanderTexte("Votre choix").strip();
    }

    public String demanderTexte(String libelle) {
        return console.demanderTexte(libelle).strip();
    }

    // "Doliprane, Kardegic" -> [Doliprane, Kardegic]
    public List<String> demanderListe(String libelle) {
        List<String> liste = new ArrayList<>();
        for (String morceau : demanderTexte(libelle).split(",")) {
            if (!morceau.isBlank()) {
                liste.add(morceau.strip());
            }
        }
        return liste;
    }

    public void afficherStock(Map<String, Integer> stock, List<String> rupture) {
        if (stock.isEmpty()) {
            System.out.println("Aucun médicament en stock.");
            return;
        }
        System.out.println("--- Stock ---");
        for (Map.Entry<String, Integer> ligne : stock.entrySet()) {
            System.out.println("- " + ligne.getKey() + " : " + ligne.getValue());
        }
        if (!rupture.isEmpty()) {
            System.out.println("/!\\ Rupture de stock : " + String.join(", ", rupture));
        }
    }

    // US.PH2 : seulement les medicaments, jamais le motif ni le dossier du patient
    public void afficherOrdonnance(Ordonnance o) {
        System.out.println("--- Ordonnance " + o.getCode() + " du " + o.getDate() + " ---");
        List<String> medicaments = o.getMedicaments();
        for (int i = 0; i < medicaments.size(); i++) {
            String etat = o.estDelivre(medicaments.get(i)) ? "délivré" : "à délivrer";
            System.out.println((i + 1) + ". " + medicaments.get(i) + " (" + etat + ")");
        }
        if (o.estDelivree()) {
            System.out.println("Statut : délivrée");
        } else if (o.estPartiellementDelivree()) {
            System.out.println("Statut : partiellement délivrée");
        } else {
            System.out.println("Statut : à délivrer");
        }
    }

    // Renvoie l'indice choisi (0 pour le premier), ou -1 si annulé ou invalide.
    public int choisir(String titre, List<String> elements) {
        console.afficherListeNumerotee(titre, elements);
        try {
            int numero = Integer.parseInt(demanderTexte("Numéro"));
            if (numero >= 1 && numero <= elements.size()) {
                return numero - 1;
            }
            if (numero != 0) {
                afficherMessage("Numéro invalide.");
            }
        } catch (NumberFormatException erreur) {
            afficherMessage("Numéro invalide.");
        }
        return -1;
    }

    public void afficherMessage(String message) {
        console.afficherMessage(message);
    }
}
