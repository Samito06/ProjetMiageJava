# Architecture MVC — DoctoPasLibre

Le projet sépare l'affichage, les actions de l'utilisateur et les règles métier.

## Organisation

```text
src/
├── Main.java          # Point d'entrée : crée la vue et le contrôleur
├── model/             # Objets et règles métier
│   ├── utilisateur/   # Utilisateur, Patient, Medecin, inscription et connexion
│   ├── specialite/    # Specialite et ses sous-classes
│   ├── rendezvous/    # RendezVous, Creneau, StatutRdv
│   ├── medical/       # Ordonnance et partenaires médicaux
│   └── paiement/      # Interface Paiement
├── view/              # Affichage et saisies
├── controller/        # Coordonne les actions et appelle le modèle
└── persistence/       # Lecture et sauvegarde du fichier des comptes

data/
├── json/              # Données de l'application
├── documents/         # Pièces jointes
└── exemples/          # Données fictives
```

## Héritage et interfaces

- `Utilisateur` est abstraite. `Patient`, `Medecin`, `Moderateur` et `Pharmaceutique` en héritent.
- `PatientSantePlus` hérite de `Patient`.
- `Cardiologue`, `Dermatologue` et `Kinesitherapeute` héritent de `Specialite`, qui reste concrète.
- `Paiement` définit le contrat des futurs moyens de paiement.
- `PolitiqueAnnulation` définit le contrat des règles d'annulation.

## Fonctionnement prévu

La vue recueille une action, le contrôleur appelle le modèle, puis le résultat revient à la vue. La persistance intervient pour lire ou sauvegarder les données.

Une fenêtre Swing affiche successivement les menus, les formulaires et les résultats. Les vues préparent la page avec `Fenetre`. La méthode `choisir()` associe chaque bouton à un code interne du contrôleur. Les formulaires regroupent plusieurs champs et renvoient les valeurs à la validation.

`Main` exécute les contrôleurs sur un fil distinct pour que les lectures de fichiers et l’attente d’un choix ne bloquent pas Swing. Seul le fil d’événements Swing manipule les composants. Un clic termine le `CompletableFuture` de la page courante. L’annulation d’un formulaire renvoie au menu via `CancellationException`.

Les règles métier restent dans le modèle. Les vues ne manipulent pas directement les fichiers JSON. `Main` sert uniquement à démarrer et assembler les composants.

L’inscription crée un compte patient ou médecin. Pour la connexion, `Utilisateur.seConnecter(...)` recherche le compte par e-mail et vérifie l’empreinte du mot de passe. Le contrôleur ouvre ensuite l’espace personnel.

Pour lancer le projet, voir [README.md](README.md).
