package persistence;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import model.rendezvous.Creneau;
import model.specialite.Specialite;
import model.utilisateur.Consentement;
import model.utilisateur.Medecin;
import model.utilisateur.Patient;
import model.utilisateur.Pharmaceutique;
import model.utilisateur.Position;
import model.utilisateur.Utilisateur;
import model.utilisateur.Moderateur;

/** Lit et écrit le tableau JSON des comptes dans le format de l'application. */
public class JsonStorage {
    public record CompteEnregistre(Utilisateur utilisateur, String empreinte) {
    }

    private static final String CHAINE = "\"(?:[^\"\\\\\\x00-\\x1f]++|\\\\(?:[\"\\\\/bfnrt]|u[0-9a-fA-F]{4}))*+\"";
    static final String LISTE = "\\[\\s*(?:" + CHAINE + "\\s*(?:,\\s*" + CHAINE + "\\s*)*)?\\]";
    private static final Pattern COMPTE = Pattern.compile("\\s*\\{\\s*"
            + champ("id") + ",\\s*"
            + champ("type") + ",\\s*"
            + champ("nom") + ",\\s*"
            + champ("prenom") + ",\\s*"
            + champ("dateNaissance") + ",\\s*"
            + champ("email") + ",\\s*"
            + champ("empreinteMotDePasse")
            // Champ facultatif : les comptes enregistrés avant US.M.01 ne l'ont pas.
            + "(?:,\\s*\"specialites\"\\s*:\\s*(?<specialites>" + LISTE + ")\\s*)?"
            + "(?:,\\s*\"certifications\"\\s*:\\s*(?<certifications>" + LISTE + ")\\s*)?"
            + "(?:,\\s*\"disponibilites\"\\s*:\\s*(?<disponibilites>" + LISTE + ")\\s*)?"
            + "(?:,\\s*\"honoraires\"\\s*:\\s*(?<honoraires>" + LISTE + ")\\s*)?"
            + "(?:,\\s*\"positionCabinet\"\\s*:\\s*(?<positionCabinet>" + LISTE + ")\\s*)?"
            + "(?:,\\s*\"adresseCabinet\"\\s*:\\s*(?<adresseCabinet>" + CHAINE + ")\\s*)?"
            + "(?:,\\s*\"consentements\"\\s*:\\s*(?<consentements>" + LISTE + ")\\s*)?"
            + "\\}\\s*");
    private static final Pattern ELEMENT = Pattern.compile(CHAINE);
    private static final Pattern ECHAPPEMENT = Pattern.compile("\\\\(u[0-9a-fA-F]{4}|.)");

    /** Transforme la liste des comptes (un objet JSON par élément) avant sa réécriture. */
    private interface Modification {
        void appliquer(List<String> comptes) throws IOException;
    }

    private final Path fichier;

    public JsonStorage(Path fichier) {
        this.fichier = fichier.toAbsolutePath().normalize();
    }

    public void ajouterCompte(Utilisateur compte, String type, String empreinte) throws IOException {
        Medecin medecin = compte instanceof Medecin m ? m : null;
        modifier(comptes -> {
            if (chercherCompte(comptes, compte.getEmail()) != null) {
                throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.");
            }
            comptes.add(enregistrement(compte.getId().toString(), type, compte.getNom(), compte.getPrenom(),
                    compte.getDateNaissance().toString(), compte.getEmail(), empreinte, medecin, List.of()));
        });
    }

    public void enregistrerConsentement(UUID id, Consentement consentement, boolean accepte) throws IOException {
        modifier(comptes -> {
            for (int i = 0; i < comptes.size(); i++) {
                String compte = comptes.get(i);
                Matcher champs = lireChamps(compte);
                if (!lireChaine(champs.group("id")).equals(id.toString())) {
                    continue;
                }

                List<String> consentements = lireListe(champs.group("consentements"));
                consentements.remove(consentement.name());
                if (accepte) {
                    consentements.add(consentement.name());
                }
                String liste = ecrireListe(consentements);
                if (champs.group("consentements") == null) {
                    compte = compte.substring(0, compte.length() - 1) + ", \"consentements\": " + liste + "}";
                } else {
                    compte = compte.substring(0, champs.start("consentements")) + liste
                            + compte.substring(champs.end("consentements"));
                }
                comptes.set(i, compte);
                return;
            }
            throw new IOException("Le compte est introuvable.");
        });
    }

    public Path exporterDonneesPersonnelles(Utilisateur utilisateur) throws IOException {
        Path export = fichier.getParent().resolve("exports").resolve("donnees-" + UUID.randomUUID() + ".txt");
        ecrireAtomiquement(export, utilisateur.consulterDonneesPersonnelles());
        return export;
    }

    public void supprimerCompte(UUID id, String empreinteVerifiee) throws IOException {
        modifier(comptes -> {
            for (int i = 0; i < comptes.size(); i++) {
                Matcher champs = lireChamps(comptes.get(i));
                if (lireChaine(champs.group("id")).equals(id.toString())) {
                    if (!empreinteVerifiee.equals(lireChaine(champs.group("empreinteMotDePasse")))) {
                        throw new IOException("Le mot de passe a changé. Réessaie.");
                    }
                    enregistrerDemandeEffacement(id);
                    comptes.remove(i);
                    return;
                }
            }
            throw new IOException("Le compte est introuvable.");
        });
    }

    private void enregistrerDemandeEffacement(UUID id) throws IOException {
        Path demande = fichier.getParent().resolve("demandes-effacement").resolve(id + ".json");
        if (!Files.exists(demande)) {
            String contenu = "{\"idCompte\": " + chaine(id.toString())
                    + ", \"dateDemande\": " + chaine(LocalDate.now().toString()) + "}\n";
            ecrireAtomiquement(demande, contenu);
        }
    }

    public void enregistrerProfil(UUID id, String nom, String prenom, LocalDate naissance,
                                  String email) throws IOException {
        modifier(comptes -> {
            int positionCompte = -1;
            for (int i = 0; i < comptes.size(); i++) {
                Matcher champs = lireChamps(comptes.get(i));
                if (lireChaine(champs.group("id")).equals(id.toString())) {
                    positionCompte = i;
                } else if (email.equalsIgnoreCase(lireChaine(champs.group("email")))) {
                    throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.");
                }
            }
            if (positionCompte == -1) {
                throw new IOException("Le compte est introuvable.");
            }

            String compte = comptes.get(positionCompte);
            Matcher champs = lireChamps(compte);
            StringBuilder profil = new StringBuilder(compte);
            // Partir de la fin conserve les positions des champs précédents.
            profil.replace(champs.start("email"), champs.end("email"), chaine(email));
            profil.replace(champs.start("dateNaissance"), champs.end("dateNaissance"), chaine(naissance.toString()));
            profil.replace(champs.start("prenom"), champs.end("prenom"), chaine(prenom));
            profil.replace(champs.start("nom"), champs.end("nom"), chaine(nom));
            comptes.set(positionCompte, profil.toString());
        });
    }

    // US.M.01, US.M.03, US.M.06 : réécrit les spécialités, disponibilités et certifications du médecin.
    public void enregistrerMedecin(Medecin medecin) throws IOException {
        String id = medecin.getId().toString();
        modifier(comptes -> {
            for (int i = 0; i < comptes.size(); i++) {
                Matcher champs = lireChamps(comptes.get(i));
                if (lireChaine(champs.group("id")).equals(id)) {
                    comptes.set(i, enregistrement(id, lireChaine(champs.group("type")),
                            lireChaine(champs.group("nom")), lireChaine(champs.group("prenom")),
                            lireChaine(champs.group("dateNaissance")), lireChaine(champs.group("email")),
                            lireChaine(champs.group("empreinteMotDePasse")), medecin,
                            lireListe(champs.group("consentements"))));
                    return;
                }
            }
            throw new IOException("Le compte du médecin est introuvable dans le fichier des comptes.");
        });
    }

    private void modifier(Modification modification) throws IOException {
        Path dossier = fichier.getParent();
        Files.createDirectories(dossier);
        Path verrou = dossier.resolve(fichier.getFileName() + ".lock");

        try (FileChannel canal = FileChannel.open(verrou, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock acces = canal.tryLock()) {
            if (acces == null) {
                throw new IOException("Le fichier des comptes est déjà en cours de modification.");
            }

            List<String> comptes = decouper(lireComptes());
            modification.appliquer(comptes);

            ecrireAtomiquement(fichier, "[\n  " + String.join(",\n  ", comptes) + "\n]\n");
        } catch (OverlappingFileLockException erreur) {
            throw new IOException("Le fichier des comptes est déjà en cours de modification.", erreur);
        }
    }

    private static void ecrireAtomiquement(Path destination, String contenu) throws IOException {
        Path dossier = destination.getParent();
        Files.createDirectories(dossier);
        Path temporaire = Files.createTempFile(dossier, "comptes-", ".tmp");
        try {
            Files.writeString(temporaire, contenu);
            Files.move(temporaire, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporaire);
        }
    }

    private String lireComptes() throws IOException {
        String json;
        try {
            json = Files.readString(fichier).strip();
        } catch (NoSuchFileException erreur) {
            return "";
        }

        if (!json.startsWith("[") || !json.endsWith("]")) {
            throw new IOException("Le fichier des comptes doit contenir un tableau JSON.");
        }
        return json.substring(1, json.length() - 1).strip();
    }

    /** Sépare le contenu du tableau en un texte JSON par compte, en vérifiant le format. */
    private List<String> decouper(String contenu) throws IOException {
        List<String> comptes = new ArrayList<>();
        if (contenu.isEmpty()) {
            return comptes;
        }

        Matcher lecteur = COMPTE.matcher(contenu);
        int position = 0;
        while (true) {
            lecteur.region(position, contenu.length());
            if (!lecteur.lookingAt()) {
                throw new IOException("Un compte dans le fichier JSON a un format invalide.");
            }
            comptes.add(lecteur.group().strip());
            position = lecteur.end();

            if (position == contenu.length()) {
                break;
            }
            if (contenu.charAt(position) != ',') {
                throw new IOException("Les comptes doivent être séparés par des virgules.");
            }
            position++;
        }
        return comptes;
    }

    private Matcher lireChamps(String compte) throws IOException {
        Matcher champs = COMPTE.matcher(compte);
        if (!champs.matches()) {
            throw new IOException("Un compte dans le fichier JSON a un format invalide.");
        }
        return champs;
    }

    // US.P.S.2 et US.P.S.4 (patient) : liste de tous les médecins inscrits, en lecture seule.
    public List<Medecin> listerMedecins() throws IOException {
        List<Medecin> medecins = new ArrayList<>();
        for (String compte : decouper(lireComptes())) {
            Utilisateur utilisateur = lireCompte(lireChamps(compte)).utilisateur();
            if (utilisateur instanceof Medecin) {
                medecins.add((Medecin) utilisateur);
            }
        }
        return medecins;
    }

    public CompteEnregistre chercherCompte(String email) throws IOException {
        return chercherCompte(decouper(lireComptes()), email);
    }

    private CompteEnregistre chercherCompte(List<String> comptes, String email) throws IOException {
        CompteEnregistre compteTrouve = null;
        for (String compte : comptes) {
            Matcher champs = lireChamps(compte);
            if (email.equalsIgnoreCase(lireChaine(champs.group("email")))) {
                if (compteTrouve != null) {
                    throw new IOException("Plusieurs comptes ont la même adresse e-mail.");
                }
                compteTrouve = lireCompte(champs);
            }
        }
        return compteTrouve;
    }

    private CompteEnregistre lireCompte(Matcher lecteur) throws IOException {
        try {
            UUID id = UUID.fromString(lireChaine(lecteur.group("id")));
            String type = lireChaine(lecteur.group("type"));
            String nom = lireChaine(lecteur.group("nom"));
            String prenom = lireChaine(lecteur.group("prenom"));
            LocalDate naissance = LocalDate.parse(lireChaine(lecteur.group("dateNaissance")));
            String email = lireChaine(lecteur.group("email"));

            Utilisateur utilisateur;
            if (type.equals("PATIENT")) {
                utilisateur = new Patient(id, nom, prenom, naissance, email);
            } else if (type.equals("MEDECIN")) {
                Medecin medecin = new Medecin(id, nom, prenom, naissance, email);
                for (String libelle : lireListe(lecteur.group("specialites"))) {
                    medecin.ajouterSpecialite(Specialite.creer(libelle));
                }
                medecin.fournirCertifications(lireListe(lecteur.group("certifications")));
                for (String horaire : lireListe(lecteur.group("disponibilites"))) {
                    String[] p = horaire.split(";"); // spécialité;début;fin
                    if (p.length != 3) {
                        continue; // ancien format (jour de la semaine) : ignoré
                    }
                    Creneau creneau = new Creneau(LocalDateTime.parse(p[1]), LocalDateTime.parse(p[2]));
                    for (Specialite specialite : medecin.getSpecialites()) {
                        if (specialite.getLibelle().equals(p[0]) && creneau.estAVenir()) {
                            medecin.ajouterDisponibilite(specialite, creneau);
                        }
                    }
                }
                for (String tarif : lireListe(lecteur.group("honoraires"))) {
                    String[] p = tarif.split(";"); // spécialité;montant
                    for (Specialite specialite : medecin.getSpecialites()) {
                        if (specialite.getLibelle().equals(p[0])) {
                            specialite.definirHonoraires(new BigDecimal(p[1]));
                        }
                    }
                }
                String positionCabinet = lecteur.group("positionCabinet");
                if (positionCabinet != null) {
                    List<String> coordonnees = lireListe(positionCabinet);
                    if (coordonnees.size() != 2) {
                        throw new IOException("Les coordonnées du cabinet sont invalides.");
                    }
                    medecin.definirPositionCabinet(new Position(
                            Double.parseDouble(coordonnees.get(0)), Double.parseDouble(coordonnees.get(1))));
                }
                if (lecteur.group("adresseCabinet") != null) {
                    medecin.renseignerAdresseCabinet(lireChaine(lecteur.group("adresseCabinet")));
                }
                utilisateur = medecin;
            } else if (type.equals("PHARMACEUTIQUE")) {
                utilisateur = new Pharmaceutique(id, nom, prenom, naissance, email);
            } else if (type.equals("MODERATEUR")) {
                utilisateur = new Moderateur(id, nom, prenom, naissance, email);
            } else {
                throw new IOException("Rôle inconnu dans le fichier des comptes.");
            }
            List<Consentement> consentements = new ArrayList<>();
            for (String nomConsentement : lireListe(lecteur.group("consentements"))) {
                consentements.add(Consentement.valueOf(nomConsentement));
            }
            utilisateur.chargerConsentements(consentements);
            String empreinte = lireChaine(lecteur.group("empreinteMotDePasse"));
            return new CompteEnregistre(utilisateur, empreinte);
        } catch (IllegalArgumentException | DateTimeParseException erreur) {
            throw new IOException("Données invalides dans le fichier des comptes.", erreur);
        }
    }

    /** Lit un tableau JSON de chaînes ; un champ absent (null) donne une liste vide. */
    static List<String> lireListe(String json) {
        List<String> elements = new ArrayList<>();
        if (json != null) {
            Matcher element = ELEMENT.matcher(json);
            while (element.find()) {
                elements.add(lireChaine(element.group()));
            }
        }
        return elements;
    }

    static String ecrireListe(List<String> valeurs) {
        List<String> elements = new ArrayList<>();
        for (String valeur : valeurs) {
            elements.add(chaine(valeur));
        }
        return "[" + String.join(", ", elements) + "]";
    }

    /** Écrit un compte sur une ligne. Sans médecin (null), les champs du médecin sont omis. */
    private static String enregistrement(String id, String type, String nom, String prenom, String dateNaissance,
                                         String email, String empreinte, Medecin medecin, List<String> consentements) {
        String json = "{\"id\": " + chaine(id)
                + ", \"type\": " + chaine(type)
                + ", \"nom\": " + chaine(nom)
                + ", \"prenom\": " + chaine(prenom)
                + ", \"dateNaissance\": " + chaine(dateNaissance)
                + ", \"email\": " + chaine(email)
                + ", \"empreinteMotDePasse\": " + chaine(empreinte);
        if (medecin != null) {
            List<String> libelles = new ArrayList<>();
            List<String> disponibilites = new ArrayList<>();
            List<String> honoraires = new ArrayList<>();
            for (Specialite specialite : medecin.getSpecialites()) {
                libelles.add(specialite.getLibelle());
                if (specialite.getHonoraires() != null) {
                    honoraires.add(specialite.getLibelle() + ";" + specialite.getHonoraires().toPlainString());
                }
                for (Creneau d : specialite.getDisponibilites()) {
                    disponibilites.add(String.join(";", specialite.getLibelle(),
                            d.getDebut().toString(), d.getFin().toString()));
                }
            }
            json += ", \"specialites\": " + ecrireListe(libelles)
                    + ", \"certifications\": " + ecrireListe(medecin.getCertifications())
                    + ", \"disponibilites\": " + ecrireListe(disponibilites)
                    + ", \"honoraires\": " + ecrireListe(honoraires);
            Position position = medecin.getPositionCabinet();
            if (position != null) {
                json += ", \"positionCabinet\": " + ecrireListe(List.of(
                        Double.toString(position.latitude()), Double.toString(position.longitude())));
            }
            if (medecin.getAdresseCabinet() != null) {
                json += ", \"adresseCabinet\": " + chaine(medecin.getAdresseCabinet());
            }
        }
        if (!consentements.isEmpty()) {
            json += ", \"consentements\": " + ecrireListe(consentements);
        }
        return json + "}";
    }

    private static String champ(String nom) {
        return "\"" + nom + "\"\\s*:\\s*(?<" + nom + ">" + CHAINE + ")\\s*";
    }

    private static String chaine(String valeur) {
        StringBuilder json = new StringBuilder("\"");
        for (char caractere : valeur.toCharArray()) {
            if (caractere == '"' || caractere == '\\') {
                json.append('\\').append(caractere);
            } else if (caractere < 32) {
                json.append(String.format("\\u%04x", (int) caractere));
            } else {
                json.append(caractere);
            }
        }
        return json.append('"').toString();
    }

    private static String lireChaine(String json) {
        Matcher lecteur = ECHAPPEMENT.matcher(json.substring(1, json.length() - 1));
        return lecteur.replaceAll(resultat -> {
            String code = resultat.group(1);
            String caractere = switch (code) {
                case "b" -> "\b";
                case "f" -> "\f";
                case "n" -> "\n";
                case "r" -> "\r";
                case "t" -> "\t";
                default -> code.startsWith("u")
                        ? Character.toString((char) Integer.parseInt(code.substring(1), 16))
                        : code;
            };
            return Matcher.quoteReplacement(caractere);
        });
    }
}
