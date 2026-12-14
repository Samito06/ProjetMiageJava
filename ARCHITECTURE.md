# Architecture MVC — DoctoPasLibre

## Pourquoi MVC ?

MVC convient au projet : les vues présentent les écrans, les contrôleurs reçoivent les actions et le modèle contient les objets et les règles métier. Les classes abstraites et les interfaces trouvent leur place dans le modèle. Le stockage JSON est isolé dans `persistence`.

Cette base reprend les noms de `UML/diagramme-classes.puml`. Les fichiers Java sont des squelettes sans attributs ni traitements métier. Les héritages, les contrats d'interfaces et les valeurs de `StatutRdv` sont posés. Aucun framework n'est imposé ; l'application n'est pas encore exécutable.

## Arborescence créée

Le dossier existant `src` est la racine des sources Java. Par exemple, `Patient.java` appartient au package `model.utilisateur`.

```text
ProjetMiageJava/
├── ARCHITECTURE.md
├── UML/diagramme-classes.puml
├── src/
│   ├── model/
│   │   ├── utilisateur/
│   │   │   ├── Utilisateur.java            # Abstraite
│   │   │   ├── Patient.java
│   │   │   ├── PatientSantePlus.java
│   │   │   ├── Medecin.java
│   │   │   ├── Moderateur.java
│   │   │   └── Pharmaceutique.java
│   │   ├── specialite/
│   │   │   ├── Specialite.java
│   │   │   ├── Cardiologue.java
│   │   │   ├── Dermatologue.java
│   │   │   └── Kinesitherapeute.java
│   │   ├── rendezvous/
│   │   │   ├── Creneau.java
│   │   │   ├── RendezVous.java
│   │   │   ├── StatutRdv.java
│   │   │   └── PolitiqueAnnulation.java     # Interface
│   │   ├── medical/
│   │   │   ├── Ordonnance.java
│   │   │   ├── LaboratoireAnalyse.java
│   │   │   └── CabinetInfirmier.java
│   │   └── paiement/
│   │       └── Paiement.java               # Interface
│   ├── controller/
│   │   ├── UtilisateurController.java
│   │   └── RendezVousController.java
│   ├── view/
│   │   ├── AccueilView.java
│   │   └── RendezVousView.java
│   └── persistence/
│       └── JsonStorage.java
└── data/
    ├── README.md
    ├── json/
    │   ├── utilisateurs.json
    │   ├── rendez_vous.json
    │   └── ordonnances.json
    ├── documents/                          # Futures pièces jointes
    └── exemples/                           # Futurs exemples fictifs
```

Les JSON contiennent des listes vides. Les dossiers `documents` et `exemples` contiennent un `.gitkeep` pour être conservés par Git. Les autres fichiers seront ajoutés à mesure des besoins.

## Responsabilités

| Dossier | Rôle |
| --- | --- |
| `model/utilisateur` | Comptes, profils et héritage entre utilisateurs. |
| `model/specialite` | Spécialités et comportements spécifiques. |
| `model/rendezvous` | Créneaux, rendez-vous, statuts et règles d'annulation. |
| `model/medical` | Ordonnances et partenaires médicaux. |
| `model/paiement` | Contrat commun des futurs moyens de paiement. |
| `controller` | Recevoir les actions, appeler le modèle et préparer le résultat à afficher. |
| `view` | Affichage et saisie, sans règles métier ni accès aux fichiers. |
| `persistence` | Lire et sauvegarder le JSON ; `JsonStorage` est encore vide. |
| `data` | Conserver les données hors du code Java. |

Pour une interface web, les vues pourront ensuite s'appuyer sur des templates. Les classes de vue actuelles matérialisent cette responsabilité sans choisir de technologie.

## Classes abstraites et héritage

```text
Utilisateur (abstraite)
├── Patient
│   └── PatientSantePlus
├── Medecin
├── Moderateur
└── Pharmaceutique

Specialite
├── Cardiologue
├── Dermatologue
└── Kinesitherapeute
```

`Utilisateur` regroupera les informations communes (identifiant, nom, prénom et informations de connexion). Elle ne pourra pas être instanciée directement. Ses enfants ajouteront leurs informations et comportements.

`Specialite` reste concrète, conformément au diagramme : une instance simple pourra représenter un généraliste ou un chirurgien. Ses sous-classes porteront les particularités du suivi cardiaque, de l'orientation dermatologique et de la capacité des créneaux. Un médecin possédera plusieurs spécialités ; ici, `Cardiologue` hérite de `Specialite`, pas de `Medecin`.

`PatientSantePlus` hérite de `Patient` comme dans votre UML. Lors d'un changement d'abonnement, il faudra conserver le même identifiant et les références aux rendez-vous et ordonnances. Cette transition n'est pas implémentée.

Les associations du diagramme (patient et médecin d'un rendez-vous, spécialités d'un médecin…) seront ajoutées comme attributs à l'étape suivante.

## Interfaces

**`Paiement`** est ajoutée à la proposition : elle définit `payer(BigDecimal montant)`. Une future classe, par exemple `PaiementSimule`, pourra l'implémenter pour les démonstrations. Le code appelant dépendra de l'interface pour permettre de changer le moyen de paiement. `BigDecimal` convient aux montants monétaires. Le résultat, les erreurs et les références d'un paiement seront précisés avant l'implémentation. Aucun paiement réel n'est réalisé.

**`PolitiqueAnnulation`** reprend `appliquer(RendezVous)` et `getDescription()` du diagramme. Les classes `PolitiqueSeanceDue` et `PolitiqueBlocage` seront ajoutées dans `model/rendezvous` lors de l'implémentation des règles. Elles ne sont pas créées ici avec de fausses méthodes fonctionnelles.

## Exemple de circulation MVC

1. `RendezVousView` recueille le choix du créneau et le motif.
2. `RendezVousController` transmet la demande au modèle.
3. Le modèle vérifie les disponibilités et les règles, puis prépare le rendez-vous.
4. La persistance enregistre les données dans `data/json/rendez_vous.json`.
5. Le contrôleur transmet le résultat à la vue pour afficher la confirmation.

La lecture et l'écriture JSON restent dans `persistence`. Les validations métier restent dans le modèle. Si la réservation ou le parcours de soins deviennent complexes, un dossier `model/service` pourra accueillir leur orchestration ; il n'est pas créé dès maintenant.

## Stockage JSON

Les relations seront enregistrées avec des identifiants plutôt qu'en recopiant les objets complets. Pour reconstruire les sous-classes, chaque utilisateur devra comporter un type explicite, par exemple `PATIENT`, `PATIENT_SANTE_PLUS` ou `MEDECIN`. Les spécialités auront aussi un type permettant de retrouver la bonne classe.

Les fichiers actuels sont uniquement des bases vides versionnées. Avant d'utiliser de vraies données, séparer les exemples des fichiers d'exécution et exclure ces derniers de Git. Les mots de passe ne devront pas être enregistrés en clair. Le dossier `data` ne doit pas être publié comme contenu du site.

La sauvegarde devra gérer les erreurs et empêcher les écritures concurrentes incohérentes, notamment pour la réservation du dernier créneau disponible. Ces traitements seront développés avec la persistance, pas dans les vues.
