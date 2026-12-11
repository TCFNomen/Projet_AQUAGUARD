package Views;

import Services.UtilisateurService;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        UtilisateurService utilisateurService = new UtilisateurService();
        ConnexionView connexionView = new ConnexionView(primaryStage, utilisateurService);
        connexionView.afficher();
    }

    public static void main(String[] args) {
        launch(args);
    }
}