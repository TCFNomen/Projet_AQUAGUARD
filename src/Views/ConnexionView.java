package Views;

import Models.Utilisateur;
import Services.UtilisateurService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

public class ConnexionView {
    private Stage stage;
    private UtilisateurService utilisateurService;

    public ConnexionView(Stage stage, UtilisateurService utilisateurService) {
        this.stage = stage;
        this.utilisateurService = utilisateurService;
    }

    public void afficher() {
        // Icône de l'application : le symbole sur un carré bleu nuit arrondi
        StackPane icone = new StackPane(Theme.logo(58, true));
        icone.setStyle("-fx-background-color: #0C2D3A; -fx-background-radius: 20;");
        icone.setMinSize(84, 84);
        icone.setMaxSize(84, 84);

        Label titre = new Label("Bienvenue dans Aquaguard");
        titre.getStyleClass().add("titre-connexion");
        Label sousTitre = new Label("Connectez-vous pour surveiller vos zones.");
        sousTitre.getStyleClass().add("texte-2");

        TextField champEmail = new TextField();
        champEmail.setPromptText("nom@aquaguard.tn");
        PasswordField champMdp = new PasswordField();
        champMdp.setPromptText("Mot de passe");
        champEmail.setPrefWidth(250);

        // Formulaire groupé : libellé à gauche, champ à droite
        GridPane formulaire = new GridPane();
        formulaire.setHgap(12);
        formulaire.setVgap(10);
        Label lblEmail = new Label("Email");
        Label lblMdp = new Label("Mot de passe");
        lblEmail.setMinWidth(Region.USE_PREF_SIZE);
        lblMdp.setMinWidth(Region.USE_PREF_SIZE);
        formulaire.addRow(0, lblEmail, champEmail);
        formulaire.addRow(1, lblMdp, champMdp);
        GridPane.setHgrow(champEmail, Priority.ALWAYS);
        GridPane.setHgrow(champMdp, Priority.ALWAYS);

        Label labelErreur = new Label("");
        labelErreur.getStyleClass().add("message-erreur");
        labelErreur.setWrapText(true);
        labelErreur.setMaxWidth(340);

        Button btnConnexion = new Button("Se connecter");
        btnConnexion.setDefaultButton(true);   // la touche Entrée valide
        btnConnexion.setMaxWidth(Double.MAX_VALUE);
        btnConnexion.setPrefHeight(32);

        // Comptes de démonstration (remplissent le formulaire)
        ComboBox<String> comptes = new ComboBox<String>();
        comptes.getItems().addAll("Administrateur", "Agent", "Responsable", "Équipe");
        comptes.setPromptText("Choisir…");
        String[][] identifiants = {
                {"admin@aquaguard.tn", "admin123"}, {"agent@aquaguard.tn", "agent123"},
                {"resp@aquaguard.tn", "resp123"}, {"equipe@aquaguard.tn", "equipe123"}};
        comptes.setOnAction(e -> {
            int i = comptes.getSelectionModel().getSelectedIndex();
            if (i >= 0) {
                champEmail.setText(identifiants[i][0]);
                champMdp.setText(identifiants[i][1]);
                labelErreur.setText("");
            }
        });
        Label lblDemo = new Label("Compte de démonstration");
        lblDemo.getStyleClass().add("texte-2");
        HBox demo = new HBox(8, lblDemo, comptes);
        demo.setAlignment(Pos.CENTER);

        btnConnexion.setOnAction(e -> {
            String email = champEmail.getText().trim();
            String mdp = champMdp.getText().trim();

            if (email.isEmpty() || mdp.isEmpty()) {
                labelErreur.setText("Saisissez votre email et votre mot de passe.");
                return;
            }

            Utilisateur utilisateurConnecte = utilisateurService.authentifier(email, mdp);
            if (utilisateurConnecte == null) {
                labelErreur.setText("Email ou mot de passe incorrect. Vérifiez-les, puis réessayez.");
                champMdp.clear();
                champMdp.requestFocus();
            } else {
                NavigationView navView = new NavigationView(stage, utilisateurService, utilisateurConnecte);
                navView.afficher();
            }
        });

        VBox carte = new VBox(14, icone, new VBox(4, titre, sousTitre), formulaire, labelErreur, btnConnexion, demo);
        carte.setAlignment(Pos.TOP_CENTER);
        ((VBox) carte.getChildren().get(1)).setAlignment(Pos.CENTER);
        carte.getStyleClass().add("carte-connexion");
        carte.setMaxSize(420, 470);
        carte.setPrefWidth(420);

        Label slogan = new Label("Chaque goutte compte.");
        slogan.getStyleClass().add("slogan");

        // Fond : la mer au lever du jour, avec deux vagues
        StackPane racine = new StackPane(creerVagues(), new VBox(18, carte, slogan));
        ((VBox) racine.getChildren().get(1)).setAlignment(Pos.CENTER);
        racine.getStyleClass().add("fond-mer");
        racine.setPadding(new Insets(24));

        Scene scene = new Scene(racine, 960, 640);
        Theme.appliquer(scene);
        stage.setTitle("Aquaguard - Connexion");
        Theme.iconeFenetre(stage);
        stage.setScene(scene);
        stage.show();
        champEmail.requestFocus();
    }

    private StackPane creerVagues() {
        SVGPath vague1 = new SVGPath();
        vague1.setContent("M0 60C160 20 320 100 480 60S800 10 960 55V180H0Z");
        vague1.setFill(Color.web("#7CC4BA", 0.14));
        SVGPath vague2 = new SVGPath();
        vague2.setContent("M0 110C200 70 360 150 560 110S900 70 960 100V180H0Z");
        vague2.setFill(Color.web("#7CC4BA", 0.12));
        StackPane vagues = new StackPane(vague1, vague2);
        StackPane.setAlignment(vague1, Pos.BOTTOM_CENTER);
        StackPane.setAlignment(vague2, Pos.BOTTOM_CENTER);
        vagues.setAlignment(Pos.BOTTOM_CENTER);
        vagues.setMouseTransparent(true);
        return vagues;
    }
}
