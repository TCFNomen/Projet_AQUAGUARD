package Views;

import Models.Utilisateur;
import Services.UtilisateurService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class ConnexionView {
    private Stage stage;
    private UtilisateurService utilisateurService;

    public ConnexionView(Stage stage, UtilisateurService utilisateurService) {
        this.stage = stage;
        this.utilisateurService = utilisateurService;
    }

    public void afficher() {
        Label titre = new Label("AQUAGUARD");
        titre.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #1E3A5F;");

        Label sousTitre = new Label("Surveillance de la qualité de l'eau - Connexion");
        sousTitre.setStyle("-fx-font-size: 13px; -fx-text-fill: #555555;");

        TextField champEmail = new TextField();
        champEmail.setPromptText("Adresse email (ex: admin@aquaguard.tn)");
        champEmail.setMaxWidth(280);

        PasswordField champMdp = new PasswordField();
        champMdp.setPromptText("Mot de passe");
        champMdp.setMaxWidth(280);

        Label labelErreur = new Label("");
        labelErreur.setStyle("-fx-text-fill: red;");

        Button btnConnexion = new Button("Se connecter");
        btnConnexion.setPrefWidth(280);
        btnConnexion.setStyle("-fx-background-color: #1E3A5F; -fx-text-fill: white; -fx-font-weight: bold;");

        btnConnexion.setOnAction(e -> {
            String email = champEmail.getText().trim();
            String mdp = champMdp.getText().trim();

            if (email.isEmpty() || mdp.isEmpty()) {
                labelErreur.setText("Veuillez remplir tous les champs.");
                return;
            }

            Utilisateur utilisateurConnecte = utilisateurService.authentifier(email, mdp);
            if (utilisateurConnecte == null) {
                labelErreur.setText("Email ou mot de passe incorrect.");
            } else {
                NavigationView navView = new NavigationView(stage, utilisateurService, utilisateurConnecte);
                navView.afficher();
            }
        });

        VBox layout = new VBox(12);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: #F4F7FA;");
        layout.getChildren().addAll(titre, sousTitre, champEmail, champMdp, btnConnexion, labelErreur);

        Scene scene = new Scene(layout, 480, 360);
        stage.setTitle("AQUAGUARD - Connexion");
        stage.setScene(scene);
        stage.show();
    }
}