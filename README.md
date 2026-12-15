# DoctoPasLibre

Projet Java organisé en MVC, avec un stockage JSON prévu. La base actuelle lance un menu console ; les fonctionnalités métier restent à implémenter.

## Lancer l'application

Prérequis : un JDK installé, avec les commandes `java` et `javac` disponibles.

Dans PowerShell, depuis le dossier `ProjetMiageJava` :

```powershell
.\lancer.ps1
```

Le script compile les sources dans `out/`, puis lance l'application. Relancez-le après vos modifications.

Dans un IDE, vous pouvez aussi exécuter la méthode `main` de **`src/Main.java`**. C'est le point d'entrée du programme.

## Ajouter une user story

1. Compléter les objets et les règles dans `src/model/`.
2. Ajouter les saisies et l'affichage dans `src/view/`.
3. Relier les actions au modèle dans `src/controller/`.
4. Ajouter la sauvegarde dans `src/persistence/` si nécessaire.
5. Brancher la fonctionnalité au menu et vérifier son fonctionnement.

Ne mettez pas les règles métier dans `Main` ou dans les vues. Les options actuelles du menu sont des emplacements à compléter ; elles ne créent pas encore de données.

Voir [ARCHITECTURE.md](ARCHITECTURE.md) pour les dossiers, les héritages et les interfaces.
