# DoctoPasLibre

Application Java MVC avec une interface Swing intégrée au JDK. Depuis l’accueil, utilisez **Créer un compte** ou **Se connecter**. Les actions disponibles dépendent du rôle connecté.

## Lancer l'application

Prérequis : un JDK récent (testé avec le JDK 25), avec les commandes `java` et `javac` disponibles.

Dans PowerShell, depuis le dossier `ProjetMiageJava` :

```powershell
.\lancer.ps1
```

Le script compile les sources dans `out/`, puis lance l'application. Relancez-le après vos modifications.

Pour essayer l’inscription, utilisez une adresse fictive, une date au format `AAAA-MM-JJ` et un mot de passe d’au moins huit caractères. Les comptes sont sauvegardés dans `data/json/utilisateurs.json`, créé à la première inscription.

Après connexion, ouvrez **Mon compte** ou **Configuration du compte**, puis **Modifier mes informations personnelles**. Les champs sont préremplis avec vos informations actuelles. Si vous changez l’e-mail, utilisez la nouvelle adresse à la prochaine connexion.

Dans **Configuration du compte**, **Supprimer mon compte** clôture le compte après confirmation et vérification du mot de passe. Cette action enregistre une demande à traiter dans `data/json/demandes-effacement/` pour les données associées, puis ramène au menu public.

L’option **Données personnelles et consentements** permet de consulter ses données, de les exporter en texte dans `data/json/exports/` et de modifier ses consentements. Les choix sont conservés dans le fichier des comptes. Les exports santé+ affichent l’IBAN et le numéro de sécurité sociale sous forme masquée.

Dans un IDE, vous pouvez aussi exécuter la méthode `main` de **`src/Main.java`**. C'est le point d'entrée du programme.

## Consulter les médecins à proximité

Côté médecin, ajoutez une spécialité et une disponibilité à venir, puis choisissez **Adresse et position du cabinet**. Saisissez les coordonnées en degrés décimaux, par exemple `48,8566` et `2,3522`.

Depuis le menu public, choisissez **Médecins à proximité**. Saisissez une latitude, une longitude et un rayon en kilomètres. Les médecins ayant un créneau libre sont affichés du plus proche au plus éloigné, à vol d’oiseau.

L’espace patient propose aussi **Médecins par spécialité** et **Prendre rendez-vous**. Choisissez une spécialité et un médecin, puis indiquez la date, l’heure et le motif. Vérifiez la politique d’annulation avant de confirmer.

Depuis l’accueil, **Explorer les spécialités** affiche le catalogue. **Consulter une fiche médecin** donne accès aux spécialités, aux honoraires et au prochain créneau libre par spécialité.

## Base publique des médicaments

Le médecin (ordonnance) et la pharmacie (stock) choisissent les médicaments dans `ressources/CIS_bdpm.txt` : tapez quelques mots, par exemple `doliprane 1000`, puis cliquez sur le médicament. Seuls les médicaments commercialisés sont proposés. À la pharmacie, cochez les médicaments à délivrer.

Le fichier n’est pas dans le dépôt Git. Avant de lancer l’application, téléchargez-le une fois : sur https://base-donnees-publique.medicaments.gouv.fr/telechargement, choisissez le **fichier des spécialités** `CIS_bdpm.txt`, puis placez-le dans le dossier `ressources/` du projet (`ressources/CIS_bdpm.txt`). Sans ce fichier, le médecin et la pharmacie ne peuvent pas ajouter de médicaments.

Source : base de données publique des médicaments, https://base-donnees-publique.medicaments.gouv.fr (ANSM, HAS, UNCAM), fichier `CIS_bdpm.txt` téléchargé le 17/12/2026, non modifié.

## Ajouter une user story

1. Compléter les objets et les règles dans `src/model/`.
2. Ajouter les saisies et l'affichage dans `src/view/`.
3. Relier les actions au modèle dans `src/controller/`.
4. Ajouter la sauvegarde dans `src/persistence/` si nécessaire.
5. Brancher la fonctionnalité au menu et vérifier son fonctionnement.

Prenez l’inscription comme exemple. `UtilisateurController` recueille les saisies via la vue et appelle `Utilisateur.inscrire(...)`. Cette méthode vérifie les saisies, crée le compte et demande à `JsonStorage` de le sauvegarder.

Voir [ARCHITECTURE.md](ARCHITECTURE.md) pour les dossiers, les héritages et les interfaces.
