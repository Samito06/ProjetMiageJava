package persistence;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import model.utilisateur.Utilisateur;

/** Lit et écrit le tableau JSON des comptes dans le format de l'application. */
public class JsonStorage {
    private static final String CHAINE = "\"(?:[^\"\\\\\\x00-\\x1f]++|\\\\(?:[\"\\\\/bfnrt]|u[0-9a-fA-F]{4}))*+\"";
    private static final Pattern COMPTE = Pattern.compile("\\s*\\{\\s*"
            + champ("id", CHAINE) + ",\\s*"
            + champ("type", CHAINE) + ",\\s*"
            + champ("nom", CHAINE) + ",\\s*"
            + champ("prenom", CHAINE) + ",\\s*"
            + champ("dateNaissance", CHAINE) + ",\\s*"
            + champ("email", "(" + CHAINE + ")") + ",\\s*"
            + champ("empreinteMotDePasse", CHAINE) + "\\}\\s*");
    private static final Pattern ECHAPPEMENT = Pattern.compile("\\\\(u[0-9a-fA-F]{4}|.)");

    private final Path fichier;

    public JsonStorage(Path fichier) {
        this.fichier = fichier.toAbsolutePath().normalize();
    }

    public void ajouterCompte(Utilisateur compte, String type, String empreinte) throws IOException {
        Path dossier = fichier.getParent();
        Files.createDirectories(dossier);
        Path verrou = dossier.resolve(fichier.getFileName() + ".lock");

        try (FileChannel canal = FileChannel.open(verrou, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock acces = canal.tryLock()) {
            if (acces == null) {
                throw new IOException("Le fichier des comptes est déjà en cours de modification.");
            }

            String contenu = lireComptes();
            verifierEmailDisponible(contenu, compte.getEmail());
            String enregistrement = "  {\"id\": " + chaine(compte.getId().toString())
                    + ", \"type\": " + chaine(type)
                    + ", \"nom\": " + chaine(compte.getNom())
                    + ", \"prenom\": " + chaine(compte.getPrenom())
                    + ", \"dateNaissance\": " + chaine(compte.getDateNaissance().toString())
                    + ", \"email\": " + chaine(compte.getEmail())
                    + ", \"empreinteMotDePasse\": " + chaine(empreinte) + "}";
            String prefixe = contenu.isEmpty() ? "" : "  " + contenu + ",\n";

            Path temporaire = Files.createTempFile(dossier, "comptes-", ".tmp");
            try {
                Files.writeString(temporaire, "[\n" + prefixe + enregistrement + "\n]\n");
                Files.move(temporaire, fichier, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporaire);
            }
        } catch (OverlappingFileLockException erreur) {
            throw new IOException("Le fichier des comptes est déjà en cours de modification.", erreur);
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

    private void verifierEmailDisponible(String contenu, String email) throws IOException {
        if (contenu.isEmpty()) {
            return;
        }

        Matcher lecteur = COMPTE.matcher(contenu);
        int position = 0;
        boolean doublon = false;
        while (true) {
            lecteur.region(position, contenu.length());
            if (!lecteur.lookingAt()) {
                throw new IOException("Un compte dans le fichier JSON a un format invalide.");
            }
            doublon |= email.equalsIgnoreCase(lireChaine(lecteur.group(1)));
            position = lecteur.end();

            if (position == contenu.length()) {
                break;
            }
            if (contenu.charAt(position) != ',') {
                throw new IOException("Les comptes doivent être séparés par des virgules.");
            }
            position++;
        }
        if (doublon) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.");
        }
    }

    private static String champ(String nom, String valeur) {
        return "\"" + nom + "\"\\s*:\\s*" + valeur + "\\s*";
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

