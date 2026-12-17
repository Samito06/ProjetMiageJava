package view;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Une page par interaction. Le fil principal exécute les contrôleurs et les accès disque.
 * Seul le fil Swing construit les composants et répond aux clics.
 */
public final class Fenetre {
    private static final Color FOND = new Color(0xEEF4F8);
    private static final Color ENCRE = new Color(0x15344E);
    private static final Color BLEU = new Color(0x1558AE);
    private static final Color VERT = new Color(0x08796D);
    private static final Color BLANC = Color.WHITE;
    private final JRootPane racine;
    private final List<String> lignes = new ArrayList<>();
    private final List<Action> actions = new ArrayList<>();
    private String titre = "";
    private String sousTitre = "";
    private String contexte = "Accueil";

    private record Action(String code, String texte, boolean principale) {}
    public record Saisie(String[] valeurs, char[] motDePasse) {}

    public Fenetre(JRootPane racine) {
        this.racine = racine;
    }

    void ligne(String texte) {
        lignes.add(texte);
    }

    void titre(String texte) {
        if (titre.isEmpty()) titre = texte;
        else ligne(texte);
    }

    void action(String code, String libelle) {
        actions.add(new Action(code, libelle, false));
    }

    void principale(String code, String libelle) {
        actions.add(new Action(code, libelle, true));
    }

    // Montrer les résultats avant de reconstruire le menu, sans conserver d'historique de session.
    void menu(String nom) {
        if (!lignes.isEmpty() || !titre.isEmpty()) {
            action("0", "Retour");
            choisir();
        }
        titre = nom;
        contexte = nom;
    }

    void menu(String nom, String indication) {
        menu(nom);
        sousTitre = indication;
    }

    String choisir() {
        List<Action> options = List.copyOf(actions);
        actions.clear();
        return afficher((page, reponse) -> {
            boolean grille = options.size() > 4 && options.stream().allMatch(a -> a.texte.length() <= 45);
            JPanel liste = panneau(new GridLayout(0, grille ? 2 : 1, 14, 12));
            for (Action option : options) {
                boolean retour = option.code.equals("0");
                JButton bouton = option.principale ? bouton(option.texte, BLEU, BLANC)
                        : bouton(option.texte, retour ? FOND : BLANC, retour ? BLEU : ENCRE);
                bouton.addActionListener(e -> reponse.complete(option.code));
                liste.add(bouton);
            }
            page.add(liste);
        });
    }

    int selection(String nom, List<String> elements) {
        titre(nom);
        for (int i = 0; i < elements.size(); i++) action(String.valueOf(i + 1), elements.get(i));
        action("0", "Retour");
        return Integer.parseInt(choisir());
    }

    List<Integer> selectionMultiple(String nom, List<String> elements) {
        titre(nom);
        return afficher((page, reponse) -> {
            JPanel liste = panneau(new GridLayout(0, 1, 0, 6));
            List<JCheckBox> cases = new ArrayList<>();
            for (String element : elements) {
                JCheckBox choix = new JCheckBox(element);
                choix.putClientProperty("html.disable", true);
                choix.setFont(police(16, Font.PLAIN));
                choix.setBackground(BLANC);
                choix.setForeground(ENCRE);
                choix.setBorder(new EmptyBorder(10, 14, 10, 14));
                cases.add(choix);
                liste.add(choix);
            }
            JButton valider = bouton("Valider la sélection", BLEU, BLANC);
            valider.addActionListener(e -> {
                List<Integer> numeros = new ArrayList<>();
                for (int i = 0; i < cases.size(); i++) {
                    if (cases.get(i).isSelected()) numeros.add(i + 1);
                }
                reponse.complete(numeros);
            });
            liste.add(valider);
            JButton retour = bouton("Annuler", FOND, BLEU);
            retour.addActionListener(e -> reponse.cancel(false));
            liste.add(retour);
            page.add(liste);
        });
    }

    boolean confirmer(String question) {
        titre("Confirmation");
        ligne(question);
        principale("1", "Confirmer");
        action("0", "Non");
        return choisir().equals("1");
    }

    String[] champs(String nom, String... libelles) {
        return formulaire(nom, "Valider", libelles, new String[libelles.length], false, false).valeurs();
    }

    Saisie formulaire(String nom, String validation, String[] libelles, String[] valeurs,
                      boolean avecRole, boolean avecMotDePasse) {
        titre(nom);
        return afficher((page, reponse) -> {
            JPanel carte = colonne();
            carte.setOpaque(true);
            carte.setBackground(BLANC);
            carte.setBorder(new EmptyBorder(18, 24, 18, 24));
            JTextField[] champs = new JTextField[libelles.length];
            for (int i = 0; i < champs.length; i++) {
                champs[i] = new JTextField(valeurs[i]);
                champ(carte, libelles[i], champs[i]);
            }
            JComboBox<String> role = new JComboBox<>(new String[]{"Patient", "Médecin", "Pharmaceutique", "Modérateur"});
            if (avecRole) champ(carte, "Type de compte", role);
            JPasswordField secret = new JPasswordField();
            if (avecMotDePasse) champ(carte, avecRole ? "Mot de passe (8 caractères minimum)" : "Mot de passe", secret);

            JPanel barre = panneau(new GridLayout(1, 2, 14, 0));
            JButton retour = bouton("Annuler", FOND, BLEU);
            JButton valider = bouton(validation, BLEU, BLANC);
            retour.addActionListener(e -> {
                secret.setText("");
                reponse.cancel(false);
            });
            valider.addActionListener(e -> {
                String[] saisie = new String[champs.length + (avecRole ? 1 : 0)];
                for (int i = 0; i < champs.length; i++) saisie[i] = champs[i].getText();
                if (avecRole) saisie[champs.length] = String.valueOf(role.getSelectedIndex() + 1);
                char[] motDePasse = secret.getPassword();
                secret.setText("");
                reponse.complete(new Saisie(saisie, motDePasse));
            });
            barre.add(retour);
            barre.add(valider);
            carte.add(Box.createVerticalStrut(6));
            carte.add(barre);
            page.add(carte);
            racine.setDefaultButton(valider);
            SwingUtilities.invokeLater(() -> (champs.length == 0 ? secret : champs[0]).requestFocusInWindow());
        });
    }

    private static void champ(JPanel carte, String nom, JComponent champ) {
        JLabel label = etiquette(nom, 14, ENCRE);
        label.setLabelFor(champ);
        JPanel ligne = panneau(new BorderLayout(0, 6));
        ligne.add(label, BorderLayout.NORTH);
        champ.setFont(police(16, Font.PLAIN));
        champ.setPreferredSize(new Dimension(200, 39));
        if (champ instanceof JTextField) {
            champ.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xBACCDC)),
                    new EmptyBorder(4, 10, 4, 10)));
        }
        ligne.add(champ);
        carte.add(ligne);
        carte.add(Box.createVerticalStrut(8));
    }

    @FunctionalInterface
    private interface Contenu<T> {
        void construire(JPanel page, CompletableFuture<T> reponse);
    }

    private <T> T afficher(Contenu<T> contenu) {
        if (SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Contrôleur lancé sur le fil Swing");
        CompletableFuture<T> reponse = new CompletableFuture<>();
        String entete = titre.isEmpty() ? contexte : titre;
        String indication = sousTitre;
        sousTitre = "";
        List<String> textes = List.copyOf(lignes);
        lignes.clear();
        titre = "";
        SwingUtilities.invokeLater(() -> {
            try {
                racine.setDefaultButton(null);
                JPanel page = colonne();
                page.setBorder(new EmptyBorder(26, 34, 30, 34));
                page.add(bandeau(entete, indication));
                page.add(Box.createVerticalStrut(18));
                if (!textes.isEmpty()) {
                    JTextArea infos = new JTextArea(String.join("\n", textes));
                    infos.setEditable(false);
                    infos.setLineWrap(true);
                    infos.setWrapStyleWord(true);
                    infos.setFont(police(16, Font.PLAIN));
                    infos.setForeground(ENCRE);
                    infos.setBorder(new EmptyBorder(16, 20, 16, 20));
                    infos.setSize(740, 1);
                    page.add(infos);
                    page.add(Box.createVerticalStrut(18));
                }
                contenu.construire(page, reponse);
                JPanel corps = panneau(new BorderLayout());
                corps.setBackground(FOND);
                corps.setOpaque(true);
                corps.add(page, BorderLayout.NORTH);
                JScrollPane defilement = new JScrollPane(corps);
                defilement.setBorder(null);
                defilement.getVerticalScrollBar().setUnitIncrement(24);

                JPanel ecran = new JPanel(new BorderLayout());
                JPanel barre = new JPanel(new BorderLayout(16, 0));
                barre.setBackground(BLANC);
                barre.setBorder(new EmptyBorder(14, 34, 14, 34));
                barre.add(etiquette("✚  DoctoPasLibre", 21, VERT));
                barre.add(etiquette("Espace santé", 14, BLEU), BorderLayout.EAST);
                ecran.add(barre, BorderLayout.NORTH);
                ecran.add(defilement);
                racine.setContentPane(ecran);
                racine.revalidate();
                racine.repaint();
            } catch (RuntimeException erreur) {
                reponse.completeExceptionally(erreur);
            }
        });
        return reponse.join();
    }

    private static JPanel bandeau(String titre, String indication) {
        JPanel bandeau = panneau(new BorderLayout(12, 12));
        bandeau.setOpaque(true);
        bandeau.setBackground(ENCRE);
        bandeau.setBorder(new EmptyBorder(22, 24, 22, 24));
        JPanel texte = panneau(new BorderLayout(0, 10));
        texte.add(etiquette(titre, 25, BLANC));
        if (!indication.isEmpty()) {
            JLabel description = etiquette(indication, 15, new Color(0xCDF0F5));
            description.setFont(police(15, Font.PLAIN));
            texte.add(description, BorderLayout.SOUTH);
            bandeau.setBorder(new EmptyBorder(34, 28, 34, 28));
        }
        bandeau.add(texte);
        bandeau.add(new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(110, 38);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D dessin = (Graphics2D) g.create();
                dessin.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dessin.translate(0, getHeight() / 2);
                dessin.setColor(new Color(0x60E1C1));
                dessin.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                dessin.drawPolyline(new int[]{3, 25, 34, 43, 53, 65, 75, 82, 106},
                        new int[]{0, 0, -7, 7, -17, 16, -5, 0, 0}, 9);
                dessin.dispose();
            }
        }, BorderLayout.EAST);
        return bandeau;
    }

    private static JPanel panneau(LayoutManager disposition) {
        JPanel panneau = new JPanel(disposition);
        panneau.setOpaque(false);
        return panneau;
    }

    private static JPanel colonne() {
        JPanel panneau = panneau(null);
        panneau.setLayout(new BoxLayout(panneau, BoxLayout.Y_AXIS));
        return panneau;
    }

    private static Font police(int taille, int style) {
        return new Font(Font.SANS_SERIF, style, taille);
    }

    private static JLabel etiquette(String texte, int taille, Color couleur) {
        JLabel label = new JLabel(texte);
        label.putClientProperty("html.disable", true);
        label.setFont(police(taille, Font.BOLD));
        label.setForeground(couleur);
        return label;
    }

    private static JButton bouton(String texte, Color fond, Color couleur) {
        JButton bouton = new JButton(texte) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D dessin = (Graphics2D) g.create();
                dessin.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dessin.setColor(getBackground());
                dessin.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                dessin.setColor(isFocusOwner() ? VERT : new Color(0xD6E4EF));
                dessin.setStroke(new BasicStroke(isFocusOwner() ? 3 : 1));
                dessin.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                dessin.setColor(getForeground());
                dessin.setStroke(new BasicStroke(2));
                int x = getWidth() - 25;
                int y = getHeight() / 2;
                dessin.drawPolyline(new int[]{x, x + 5, x}, new int[]{y - 5, y, y + 5}, 3);
                super.paintComponent(dessin);
                dessin.dispose();
            }
        };
        bouton.setOpaque(false);
        bouton.setContentAreaFilled(false);
        bouton.setFocusPainted(false);
        bouton.putClientProperty("html.disable", true);
        bouton.setToolTipText(texte.replace("<", "&lt;"));
        bouton.setFont(police(15, Font.BOLD));
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setForeground(couleur);
        bouton.setBackground(fond);
        bouton.setBorder(new EmptyBorder(18, 20, 18, 44));
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bouton.addChangeListener(e -> {
            bouton.setBackground((bouton.getModel().isRollover() || bouton.getModel().isPressed()) ? (fond == BLEU ? VERT : new Color(0xD6EAFB)) : fond);
        });
        return bouton;
    }
}
