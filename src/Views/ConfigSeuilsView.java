package Views;

import Models.Parametre;
import Models.Seuil;
import Services.AlerteService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Configuration des seuils d'alerte : une carte par paramètre.
 * La jauge montre la plage normale (vert) et la marge d'avertissement (ambre, 10 % de la plage) ;
 * elle suit la saisie du minimum et du maximum avant même l'enregistrement.
 */
public class ConfigSeuilsView {
    private static final String[] UNITES = {"sans unité", "en °C", "en NTU", "en µS/cm"};

    private AlerteService alerteService;
    private Label messageStatut;
    private GridPane grille;

    public ConfigSeuilsView(AlerteService alerteService) {
        this.alerteService = alerteService;
    }

    public Region getVue() {
        Label titre = new Label("Configuration des seuils d'alerte");
        titre.getStyleClass().add("titre-ecran");

        Label note = new Label("Seuils fictifs et strictement pédagogiques : ils servent à la démonstration, "
                + "pas à juger la qualité réelle d'une eau.");
        note.getStyleClass().add("sous-titre-ecran");
        note.setWrapText(true);

        Label regle = new Label("Une valeur hors de la plage crée un avertissement si elle dépasse de moins de 10 % "
                + "de la plage, une alerte au-delà.");
        regle.getStyleClass().add("aide");
        regle.setWrapText(true);

        grille = new GridPane();
        grille.setHgap(16);
        grille.setVgap(16);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        grille.getColumnConstraints().addAll(c1, c2);

        messageStatut = new Label("");
        messageStatut.setWrapText(true);

        VBox conteneur = new VBox(12, titre, note, regle, messageStatut, grille);
        conteneur.setPadding(new Insets(20));
        conteneur.setMaxWidth(1200);
        construireCartes();

        ScrollPane defilement = new ScrollPane(centrer(conteneur));
        defilement.setFitToWidth(true);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return defilement;
    }

    private void construireCartes() {
        grille.getChildren().clear();
        Parametre[] params = Parametre.values();
        for (int i = 0; i < params.length; i++) {
            grille.add(carte(params[i], i < UNITES.length ? UNITES[i] : ""), i % 2, i / 2);
        }
    }

    /** La carte d'un paramètre : plage actuelle, jauge, champs min / max, boutons. */
    private VBox carte(Parametre p, String unite) {
        Seuil seuil = alerteService.trouverSeuil(p);
        String nomCourt = p.getLibelle().replaceAll(" \\(.*\\)", "");

        Label nom = new Label(nomCourt);
        nom.getStyleClass().add("titre-carte");
        Label lUnite = new Label(unite);
        lUnite.getStyleClass().add("aide");
        Label badge = new Label(seuil == null ? "Aucun seuil" : "Actif");
        badge.getStyleClass().addAll("badge", seuil == null ? "badge-neutre" : "badge-ok");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox entete = new HBox(8, new VBox(0, nom, lUnite), espace, badge);
        entete.setAlignment(Pos.CENTER_LEFT);

        Label plage = new Label(seuil == null ? "—" : Saisie.format(seuil.getValeurMin()) + "  –  " + Saisie.format(seuil.getValeurMax()));
        plage.getStyleClass().add("grand-chiffre");
        Label sousPlage = new Label(seuil == null ? "Pas d'alerte pour ce paramètre"
                : "plage normale · valeurs possibles de " + Saisie.format(p.getBornePlausibleMin()) + " à " + Saisie.format(p.getBornePlausibleMax()));
        sousPlage.getStyleClass().add("aide");

        JaugePlage jauge = new JaugePlage();
        jauge.setGraduations(true);
        jauge.setPlage(p, seuil);

        TextField champMin = new TextField(seuil == null ? "" : Saisie.format(seuil.getValeurMin()).replace(" ", ""));
        champMin.setPromptText("Valeur minimale");
        TextField champMax = new TextField(seuil == null ? "" : Saisie.format(seuil.getValeurMax()).replace(" ", ""));
        champMax.setPromptText("Valeur maximale");
        boolean negatif = p.getBornePlausibleMin() < 0;
        Saisie.nombre(champMin, negatif);
        Saisie.nombre(champMax, negatif);
        Label erreur = new Label();
        erreur.getStyleClass().add("message-erreur");
        erreur.setWrapText(true);
        erreur.setMinHeight(Region.USE_PREF_SIZE);

        Button btnEnregistrer = new Button(seuil == null ? "Ajouter le seuil" : "Enregistrer");
        btnEnregistrer.getStyleClass().add("bouton-principal");
        Button btnRetirer = new Button("Supprimer");
        btnRetirer.getStyleClass().add("bouton-danger");
        btnRetirer.setDisable(seuil == null);   // rouge seulement si un seuil existe

        // Vérification et aperçu pendant la frappe
        Runnable apercu = () -> {
            String m = verifier(p, champMin, champMax);
            erreur.setText(m == null ? "" : m);
            Double mi = Saisie.lire(champMin), ma = Saisie.lire(champMax);
            if (m == null && mi != null && ma != null) {
                jauge.setPlage(p, mi, ma);
            }
            btnEnregistrer.setDisable(m != null || mi == null || ma == null);
        };
        champMin.textProperty().addListener((o, a, n) -> apercu.run());
        champMax.textProperty().addListener((o, a, n) -> apercu.run());
        apercu.run();

        btnEnregistrer.setOnAction(e -> enregistrer(p, champMin, champMax));
        champMax.setOnAction(e -> enregistrer(p, champMin, champMax));
        btnRetirer.setOnAction(e -> {
            Seuil s = alerteService.trouverSeuil(p);
            if (s != null) {
                alerteService.supprimerSeuil(s);
                construireCartes();
                Saisie.message(messageStatut, "Seuil « " + nomCourt + " » supprimé : plus d'alerte sur ce paramètre.", true);
            }
        });

        GridPane champs = new GridPane();
        champs.setHgap(10);
        champs.setVgap(3);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(50);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(50);
        champs.getColumnConstraints().addAll(a, b);
        Label lMin = new Label("Minimum");
        lMin.getStyleClass().add("libelle-champ");
        Label lMax = new Label("Maximum");
        lMax.getStyleClass().add("libelle-champ");
        champs.addRow(0, lMin, lMax);
        champs.addRow(1, champMin, champMax);

        Region e2 = new Region();
        HBox.setHgrow(e2, Priority.ALWAYS);
        HBox boutons = new HBox(8, e2, btnRetirer, btnEnregistrer);
        boutons.setAlignment(Pos.CENTER_RIGHT);

        VBox carte = new VBox(10, entete, new VBox(0, plage, sousPlage), jauge, champs, erreur, boutons);
        carte.getStyleClass().add(Effets.CARTE);
        return carte;
    }

    /** Message d'erreur des champs min / max, ou null s'ils sont corrects (ou vides). */
    private static String verifier(Parametre p, TextField champMin, TextField champMax) {
        String nom = p.getLibelle();
        String m1 = Saisie.verifierNombre(champMin, "Minimum", p.getBornePlausibleMin(), p.getBornePlausibleMax(), false);
        String m2 = Saisie.verifierNombre(champMax, "Maximum", p.getBornePlausibleMin(), p.getBornePlausibleMax(), false);
        if (m1 != null) {
            return m1;
        }
        if (m2 != null) {
            return m2;
        }
        Double mi = Saisie.lire(champMin), ma = Saisie.lire(champMax);
        if (mi != null && ma != null && mi >= ma) {
            Saisie.erreur(champMax, "Le maximum doit être supérieur au minimum.");
            return "Le maximum doit être supérieur au minimum (" + nom + ").";
        }
        return null;
    }

    private void enregistrer(Parametre p, TextField champMin, TextField champMax) {
        String m = verifier(p, champMin, champMax);
        if (m == null && (Saisie.lire(champMin) == null || Saisie.lire(champMax) == null)) {
            m = "Remplissez le minimum et le maximum.";
        }
        if (m != null) {
            Saisie.message(messageStatut, m, false);
            return;
        }
        double min = Saisie.lire(champMin), max = Saisie.lire(champMax);
        try {
            Seuil s = alerteService.trouverSeuil(p);
            if (s == null) {
                alerteService.ajouterSeuil(p, min, max);
                Saisie.message(messageStatut, "Seuil ajouté : " + p.getLibelle() + " entre " + Saisie.format(min) + " et " + Saisie.format(max) + ".", true);
            } else {
                alerteService.modifierSeuil(s, min, max);
                Saisie.message(messageStatut, "Seuil modifié : " + p.getLibelle() + " entre " + Saisie.format(min) + " et " + Saisie.format(max) + ".", true);
            }
            construireCartes();
        } catch (IllegalArgumentException e) {
            Saisie.message(messageStatut, e.getMessage(), false);
        }
    }

    /** Centre la colonne de contenu sur les grands écrans. */
    private static javafx.scene.layout.StackPane centrer(javafx.scene.Node contenu) {
        javafx.scene.layout.StackPane p = new javafx.scene.layout.StackPane(contenu);
        javafx.scene.layout.StackPane.setAlignment(contenu, javafx.geometry.Pos.TOP_CENTER);
        return p;
    }
}
