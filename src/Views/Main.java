package Views;

import Models.Parametres;
import Services.ParametresService;
import Services.UtilisateurService;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        UtilisateurService utilisateurService = new UtilisateurService();
        Parametres parametres = ParametresService.get().getParametres();
        Runnable connexion = () -> new ConnexionView(primaryStage, utilisateurService).afficher();
        if (parametres.isIntroAuDemarrage() && !parametres.isAnimationsReduites()) {
            new IntroView(primaryStage, connexion).afficher();
        } else {
            connexion.run();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
