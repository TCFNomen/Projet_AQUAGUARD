package Views;

import Models.GenerateurMesures;
import Models.Parametres;
import Models.Utilisateur;
import Services.ParametresService;
import java.awt.Desktop;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Écran « Paramètres » : apparence, démarrage, mesures et prévision, données, compte et à propos.
 * Chaque réglage est enregistré dès qu'il change (data/parametres.properties).
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class ParametresView {
    private final Utilisateur utilisateur;
    private final Runnable sauvegarderDonnees;
    private final GenerateurMesures generateur;
    private final ParametresService service = ParametresService.get();
    private final Parametres p = service.getParametres();
    private Label statut;

    private Runnable recharger;

    public ParametresView(Utilisateur utilisateur, Runnable sauvegarderDonnees, GenerateurMesures generateur) {
        this.utilisateur = utilisateur;
        this.sauvegarderDonnees = sauvegarderDonnees;
        this.generateur = generateur;
    }

    /** recharger : relit toutes les données (après le chargement des exemples de démonstration). */
    public ParametresView(Utilisateur utilisateur, Runnable sauvegarderDonnees, GenerateurMesures generateur, Runnable recharger) {
        this(utilisateur, sauvegarderDonnees, generateur);
        this.recharger = recharger;
    }

    public Node getVue() {
        Label titre = new Label("Paramètres");
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");
        statut = new Label("Les réglages sont enregistrés dès que vous les modifiez.");
        statut.getStyleClass().add("aide-reglage");

        VBox page = new VBox(4, titre, statut,
                section("Apparence"), groupe(ligneTheme(), ligneTaille()),
                section("Démarrage et animations"), groupe(ligneIntro(), ligneAnimations()),
                section("Mesures et prévision"), groupe(ligneProbabilite(), lignePrevision(), ligneDirect()),
                section("Données"), estAdmin() ? groupe(ligneDonnees(), ligneDemo(), ligneReelles()) : groupe(ligneDonnees()),
                section("Compte"), groupe(ligneCompte(), ligneMotDePasse()),
                section("À propos"), groupe(ligneAPropos()));
        page.setPadding(new Insets(20, 24, 28, 24));
        page.setMaxWidth(720);

        ScrollPane defilement = new ScrollPane(centrer(page));
        defilement.setFitToWidth(true);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: -ag-fond;");
        return defilement;
    }

    // ---------- Construction ----------

    private Label section(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("titre-section-reglages");
        return l;
    }

    private VBox groupe(Node... lignes) {
        VBox g = new VBox(lignes);
        g.getStyleClass().add("boite");
        if (lignes.length > 0) {
            lignes[lignes.length - 1].setStyle("-fx-border-color: transparent;");
        }
        return g;
    }

    /** Une ligne : libellé (et aide) à gauche, contrôle à droite. */
    private HBox ligne(String libelle, String aide, Node controle) {
        Label l = new Label(libelle);
        l.setStyle("-fx-text-fill: -ag-encre;");
        VBox textes = new VBox(2, l);
        if (aide != null) {
            Label a = new Label(aide);
            a.getStyleClass().add("aide-reglage");
            a.setWrapText(true);
            textes.getChildren().add(a);
        }
        HBox.setHgrow(textes, Priority.ALWAYS);
        textes.setMaxWidth(Double.MAX_VALUE);
        if (controle instanceof Region) {
            ((Region) controle).setMinWidth(Region.USE_PREF_SIZE);   // le réglage n'est jamais tronqué
        }
        HBox h = new HBox(16, textes, controle);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("ligne-reglage");
        return h;
    }

    private void enregistre(String message) {
        service.sauvegarder();
        statut.setText(message);
    }

    // ---------- Apparence ----------

    private HBox ligneTheme() {
        ComboBox<Parametres.Theme> choix = new ComboBox<Parametres.Theme>();
        choix.getItems().addAll(Parametres.Theme.values());
        choix.setValue(p.getTheme());
        choix.setOnAction(e -> {
            p.setTheme(choix.getValue());
            Theme.appliquer(choix.getScene());
            enregistre("Thème « " + choix.getValue() + " » appliqué.");
        });
        return ligne("Thème", "Automatique suit le réglage clair ou sombre de Windows ou de macOS.", choix);
    }

    private HBox ligneTaille() {
        ComboBox<Parametres.TailleTexte> choix = new ComboBox<Parametres.TailleTexte>();
        choix.getItems().addAll(Parametres.TailleTexte.values());
        choix.setValue(p.getTailleTexte());
        choix.setOnAction(e -> {
            p.setTailleTexte(choix.getValue());
            Theme.appliquer(choix.getScene());
            enregistre("Taille du texte : " + choix.getValue().toString().toLowerCase() + ".");
        });
        return ligne("Taille du texte", "Agrandit le texte de toute l'application.", choix);
    }

    // ---------- Démarrage et animations ----------

    private HBox ligneIntro() {
        CheckBox c = new CheckBox();
        c.setSelected(p.isIntroAuDemarrage());
        c.setOnAction(e -> {
            p.setIntroAuDemarrage(c.isSelected());
            enregistre(c.isSelected() ? "L'intro sera jouée au prochain lancement." : "L'intro ne sera plus jouée.");
        });
        c.setAccessibleText("Afficher l'intro au lancement");
        return ligne("Afficher l'intro au lancement", "La goutte, la mer qui se lève, puis l'écran de connexion.", c);
    }

    private HBox ligneAnimations() {
        CheckBox c = new CheckBox();
        c.setSelected(p.isAnimationsReduites());
        c.setOnAction(e -> {
            p.setAnimationsReduites(c.isSelected());
            enregistre(c.isSelected() ? "Animations réduites : l'intro est passée." : "Animations rétablies.");
        });
        c.setAccessibleText("Réduire les animations");
        return ligne("Réduire les animations", "Pour les personnes gênées par le mouvement à l'écran.", c);
    }

    // ---------- Mesures et prévision ----------

    private HBox ligneProbabilite() {
        Slider s = new Slider(0, 100, p.getProbabiliteAnomalie());
        s.setMajorTickUnit(25);
        s.setBlockIncrement(5);
        s.setPrefWidth(160);
        Label valeur = new Label(p.getProbabiliteAnomalie() + " %");
        valeur.setMinWidth(44);
        valeur.setStyle("-fx-text-fill: -ag-encre;");
        s.valueProperty().addListener((o, a, n) -> valeur.setText(Math.round(n.doubleValue()) + " %"));
        s.valueChangingProperty().addListener((o, a, glisse) -> {
            if (!glisse) {
                appliquerProbabilite((int) Math.round(s.getValue()));
            }
        });
        s.setOnMouseReleased(e -> appliquerProbabilite((int) Math.round(s.getValue())));
        s.setAccessibleText("Probabilité d'anomalie des mesures simulées");
        HBox controle = new HBox(8, s, valeur);
        controle.setAlignment(Pos.CENTER_RIGHT);
        return ligne("Anomalies dans les mesures simulées", "Part des mesures simulées qui sortent d'un seuil.", controle);
    }

    private void appliquerProbabilite(int pourcent) {
        p.setProbabiliteAnomalie(pourcent);
        if (generateur != null) {
            generateur.setProbabiliteAnomalie(pourcent / 100.0);
        }
        enregistre("Mesures simulées : " + pourcent + " % d'anomalies.");
    }

    private HBox lignePrevision() {
        Spinner<Integer> s = new Spinner<Integer>(Parametres.MESURES_PREVISION_MIN, Parametres.MESURES_PREVISION_MAX, p.getMesuresPrevision());
        s.setPrefWidth(90);
        s.valueProperty().addListener((o, a, n) -> {
            p.setMesuresPrevision(n);
            enregistre("La prévision utilise les " + n + " dernières mesures.");
        });
        return ligne("Mesures utilisées pour la prévision", "Plus il y en a, plus la tendance est stable mais lente à réagir.", s);
    }

    private HBox ligneDirect() {
        Spinner<Integer> s = new Spinner<Integer>(1, 60, p.getIntervalleDirectSecondes());
        s.setPrefWidth(90);
        s.valueProperty().addListener((o, a, n) -> {
            p.setIntervalleDirectSecondes(n);
            enregistre("Mode direct : une mesure toutes les " + n + " s.");
        });
        return ligne("Intervalle du mode direct (secondes)", "Fréquence des mesures du capteur simulé.", s);
    }

    // ---------- Données ----------

    private HBox ligneDonnees() {
        Button sauver = new Button("Sauvegarder maintenant");
        sauver.setOnAction(e -> {
            if (sauvegarderDonnees != null) {
                sauvegarderDonnees.run();
            }
            statut.setText("Toutes les données ont été sauvegardées.");
        });
        Button ouvrir = new Button("Ouvrir le dossier");
        ouvrir.setOnAction(e -> {
            try {
                Desktop.getDesktop().open(service.getDossierDonnees());
            } catch (Exception ex) {
                statut.setText("Impossible d'ouvrir le dossier : " + service.getDossierDonnees().getPath());
            }
        });
        HBox boutons = new HBox(8, ouvrir, sauver);
        return ligne("Dossier des données", service.getDossierDonnees().getPath(), boutons);
    }

    private boolean estAdmin() {
        return utilisateur != null && "Administrateur".equals(utilisateur.getRole()) && recharger != null;
    }

    /** Administrateur : remplace les données par le jeu de démonstration (10 jours, 6 zones). */
    private HBox ligneDemo() {
        Button charger = new Button("Charger les exemples");
        charger.setOnAction(e -> {
            javafx.scene.control.Alert confirmation = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.CONFIRMATION,
                    "Les zones, mesures, seuils, alertes, incidents et interventions seront remplacés par le jeu de "
                            + "démonstration (10 jours de mesures simulées, 6 zones). Les comptes et les rapports sont conservés.",
                    javafx.scene.control.ButtonType.YES, javafx.scene.control.ButtonType.NO);
            confirmation.setTitle("Données de démonstration");
            confirmation.setHeaderText("Remplacer les données actuelles ?");
            Theme.appliquer(confirmation);
            if (confirmation.showAndWait().orElse(javafx.scene.control.ButtonType.NO) == javafx.scene.control.ButtonType.YES) {
                String resume = Services.DonneesDemo.generer(new Services.PersistanceService());
                statut.setText("Exemples chargés : " + resume + ".");
                recharger.run();   // l'application relit les fichiers
            }
        });
        return ligne("Données de démonstration",
                "10 jours de mesures simulées sur 6 zones, avec alertes, incidents et interventions : idéal pour la soutenance.",
                charger);
    }

    /**
     * Administrateur : vraies analyses de 6 stations françaises (Hub'Eau). « Charger » fonctionne sans Internet
     * (copie fournie) ; « Actualiser » télécharge les analyses les plus récentes.
     */
    private HBox ligneReelles() {
        Button charger = new Button("Charger");
        Button actualiser = new Button("Actualiser depuis Internet");
        charger.setOnAction(e -> {
            if (confirmer("Les zones, mesures, seuils et alertes seront remplacés par les analyses réelles de 6 stations "
                    + "(Hub'Eau). Les incidents et interventions sont vidés ; les comptes et les rapports sont conservés.")) {
                try {
                    String resume = Services.DonneesReelles.charger(new Services.PersistanceService());
                    statut.setText("Données réelles chargées : " + resume + ".");
                    recharger.run();
                } catch (java.io.IOException ex) {
                    statut.setText("Impossible de charger les données réelles : " + ex.getMessage());
                }
            }
        });
        actualiser.setOnAction(e -> {
            if (!confirmer("Télécharger les analyses les plus récentes depuis hubeau.eaufrance.fr (connexion Internet "
                    + "nécessaire) et remplacer les zones, mesures, seuils et alertes ?")) {
                return;
            }
            charger.setDisable(true);
            actualiser.setDisable(true);
            statut.setText("Téléchargement depuis Hub'Eau…");
            javafx.concurrent.Task<String> tache = new javafx.concurrent.Task<String>() {
                @Override
                protected String call() throws Exception {
                    return Services.DonneesReelles.actualiserDepuisInternet(new Services.PersistanceService());
                }
            };
            tache.setOnSucceeded(ev -> {
                statut.setText("Données réelles à jour : " + tache.getValue() + ".");
                recharger.run();
            });
            tache.setOnFailed(ev -> {
                charger.setDisable(false);
                actualiser.setDisable(false);
                statut.setText("Téléchargement impossible (" + tache.getException().getMessage()
                        + "). « Charger » utilise la copie fournie, sans Internet.");
            });
            Thread t = new Thread(tache, "Telechargement Hub'Eau");
            t.setDaemon(true);
            t.start();
        });
        HBox boutons = new HBox(8, charger, actualiser);
        return ligne("Données réelles (Hub'Eau)",
                "Vraies analyses de 6 rivières et estuaires français depuis 2018 (pH, température, turbidité, conductivité). "
                        + "Source : " + Services.DonneesReelles.SOURCE + ".",
                boutons);
    }

    private boolean confirmer(String message) {
        javafx.scene.control.Alert confirmation = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION, message,
                javafx.scene.control.ButtonType.YES, javafx.scene.control.ButtonType.NO);
        confirmation.setTitle("Données");
        confirmation.setHeaderText("Remplacer les données actuelles ?");
        Theme.appliquer(confirmation);
        return confirmation.showAndWait().orElse(javafx.scene.control.ButtonType.NO) == javafx.scene.control.ButtonType.YES;
    }

    // ---------- Compte ----------

    private HBox ligneCompte() {
        Label role = new Label(utilisateur.getRole());
        role.getStyleClass().add("aide-reglage");
        return ligne(utilisateur.getNom(), utilisateur.getEmail(), role);
    }

    private Node ligneMotDePasse() {
        PasswordField actuel = new PasswordField();
        PasswordField nouveau = new PasswordField();
        PasswordField confirmation = new PasswordField();
        actuel.setPromptText("Mot de passe actuel");
        nouveau.setPromptText("6 caractères minimum");
        confirmation.setPromptText("Répétez le nouveau");
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.addRow(0, etiquette("Actuel"), actuel);
        g.addRow(1, etiquette("Nouveau"), nouveau);
        g.addRow(2, etiquette("Confirmation"), confirmation);
        Label message = new Label();
        message.setWrapText(true);
        Button changer = new Button("Changer le mot de passe");
        changer.getStyleClass().add("bouton-principal");
        changer.setOnAction(e -> {
            String erreur = null;
            if (!utilisateur.getMotDePasse().equals(actuel.getText())) {
                erreur = "Le mot de passe actuel est incorrect.";
            } else if (nouveau.getText().length() < 6) {
                erreur = "Le nouveau mot de passe doit contenir au moins 6 caractères.";
            } else if (!nouveau.getText().equals(confirmation.getText())) {
                erreur = "La confirmation ne correspond pas au nouveau mot de passe.";
            }
            if (erreur != null) {
                message.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
                message.setText(erreur);
                return;
            }
            utilisateur.setMotDePasse(nouveau.getText());
            if (sauvegarderDonnees != null) {
                sauvegarderDonnees.run();
            }
            actuel.clear();
            nouveau.clear();
            confirmation.clear();
            message.setStyle("-fx-text-fill: -ag-ok-texte; -fx-font-weight: bold;");
            message.setText("Mot de passe changé.");
        });
        VBox v = new VBox(10, etiquetteTitre("Mot de passe"), g, changer, message);
        v.getStyleClass().add("ligne-reglage");
        return v;
    }

    private Label etiquette(String t) {
        Label l = new Label(t);
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.setStyle("-fx-text-fill: -ag-encre;");
        return l;
    }

    private Label etiquetteTitre(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill: -ag-encre;");
        return l;
    }

    // ---------- À propos ----------

    private Node ligneAPropos() {
        HBox marque = new HBox(10, Theme.logo(36, false), new VBox(2, etiquetteTitre("Aquaguard 1.0"), aide("Surveillance de la qualité de l'eau et gestion des incidents.")));
        marque.setAlignment(Pos.CENTER_LEFT);
        VBox v = new VBox(8, marque,
                aide("Projet intégré ECOCITY, IHEC Carthage, 2026. Équipe : Mohamed Nomen Cherni, Jassim Abrougi, Mohamed Ketata, Mohamed Amine Jouini, Mohamed Naouar, Louay Ettir."),
                aide("Carte : Leaflet (licence BSD) et données © contributeurs OpenStreetMap."));
        v.getStyleClass().add("ligne-reglage");
        return v;
    }

    private Label aide(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("aide-reglage");
        l.setWrapText(true);
        return l;
    }

    /** Centre la colonne de contenu sur les grands écrans. */
    private static javafx.scene.layout.StackPane centrer(javafx.scene.Node contenu) {
        javafx.scene.layout.StackPane p = new javafx.scene.layout.StackPane(contenu);
        javafx.scene.layout.StackPane.setAlignment(contenu, javafx.geometry.Pos.TOP_CENTER);
        return p;
    }
}
