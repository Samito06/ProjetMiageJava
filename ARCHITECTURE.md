# Architecture MVC — DoctoPasLibre

Le projet sépare l'affichage, les actions de l'utilisateur et les règles métier.

## Organisation

```text
src/
├── Main.java          # Point d'entrée : crée la vue et le contrôleur
├── model/             # Objets et règles métier
│   ├── utilisateur/   # Utilisateur, Patient, Medecin et inscription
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

Les règles métier restent dans le modèle ; les vues ne manipulent pas directement les fichiers JSON. `Main` sert uniquement à démarrer et assembler les composants.

L’inscription crée un compte patient ou médecin. Le fichier des comptes conserve le rôle et l’empreinte du mot de passe. La connexion reste à implémenter.

Pour lancer le projet, voir [README.md](README.md).
