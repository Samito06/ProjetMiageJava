# Architecture MVC — DoctoPasLibre

Le projet sépare l'affichage, les actions de l'utilisateur et les règles métier.

## Organisation

```text
src/
├── Main.java          # Point d'entrée : crée la vue et le contrôleur
├── model/             # Objets et règles métier
│   ├── utilisateur/   # Utilisateur, Patient, Medecin…
│   ├── specialite/    # Specialite et ses sous-classes
│   ├── rendezvous/    # RendezVous, Creneau, StatutRdv
│   ├── medical/       # Ordonnance et partenaires médicaux
│   └── paiement/      # Interface Paiement
├── view/              # Affichage et saisies
├── controller/        # Coordonne les actions et appelle le modèle
└── persistence/       # Lecture et sauvegarde JSON à implémenter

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

Les règles métier restent dans le modèle ; les vues ne manipulent pas directement les fichiers JSON. `Main` sert uniquement à démarrer et assembler les composants.

Le menu console fonctionne. Les classes métier et le stockage JSON restent à compléter, user story par user story.

Pour lancer le projet, voir [README.md](README.md).
