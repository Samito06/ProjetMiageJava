package view;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import model.medical.Ordonnance;

/** Vue graphique de l'espace pharmacie : affiche et demande, sans regle metier. */
public class PharmacieView {
    private final AccueilView vue;
    private final Fenetre page;

    public PharmacieView(AccueilView vue) {
        this.vue = vue;
        this.page = vue.page;
    }

    public String demanderChoix(String nomPharmacie) {
        page.menu("Espace pharmacie" + (nomPharmacie.isEmpty() ? "" : " : " + nomPharmacie));
        page.action("1", "Renseigner un médicament");
        page.action("2", "Voir mon stock");
        page.action("3", "Consulter une ordonnance");
        page.action("4", "Délivrer une ordonnance");
        page.action("5", "Configuration du compte");
        page.action("0", "Se déconnecter");
        return page.choisir();
    }

    public String demanderTexte(String libelle) {
        return vue.demanderTexte(libelle).strip();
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

    public List<String> choisirMedicaments(List<String> disponibles) {
        return page.selectionMultiple("Médicaments à délivrer", disponibles).stream()
                .map(numero -> disponibles.get(numero - 1)).toList();
    }

    public void afficherStock(Map<String, Integer> stock, List<String> rupture) {
        if (stock.isEmpty()) {
            page.ligne("Aucun médicament en stock.");
            return;
        }
        page.titre("Stock");
        for (Map.Entry<String, Integer> ligne : stock.entrySet()) {
            page.ligne("- " + ligne.getKey() + " : " + ligne.getValue());
        }
        if (!rupture.isEmpty()) {
            page.ligne("/!\\ Rupture de stock : " + String.join(", ", rupture));
        }
    }

    // US.PH2 : seulement les medicaments, jamais le motif ni le dossier du patient
    public void afficherOrdonnance(Ordonnance o) {
        page.titre("Ordonnance " + o.getCode() + " du " + o.getDate());
        List<String> medicaments = o.getMedicaments();
        for (int i = 0; i < medicaments.size(); i++) {
            String etat = o.estDelivre(medicaments.get(i)) ? "délivré" : "à délivrer";
            page.ligne((i + 1) + ". " + medicaments.get(i) + " (" + etat + ")");
        }
        if (o.estDelivree()) {
            page.ligne("Statut : délivrée");
        } else if (o.estPartiellementDelivree()) {
            page.ligne("Statut : partiellement délivrée");
        } else {
            page.ligne("Statut : à délivrer");
        }
    }

    // Renvoie l'indice choisi (0 pour le premier), ou -1 si annulé ou invalide.
    public int choisir(String titre, List<String> elements) {
        return page.selection(titre, elements) - 1;
    }

    public void afficherMessage(String message) {
        vue.afficherMessage(message);
    }
}
