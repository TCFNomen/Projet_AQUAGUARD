package Views;

import Models.Parametres;
import Services.ParametresService;
import java.net.URL;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Dialog;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.stage.Stage;

/**
 * Thème Aquaguard : feuille de style commune, logo (goutte traversée par une vague) et icônes.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public final class Theme {

    // Tracés du logo, sur une grille de 64 x 64
    private static final String GOUTTE = "M32 3C32 3 11 27.5 11 40a21 21 0 0 0 42 0C53 27.5 32 3 32 3Z";
    private static final String VAGUE_1 = "M8 41.5c4.6-3.4 9.2-3.4 13.8 0s9.2 3.4 13.8 0 9.2-3.4 13.8 0 9.2 3.4 13.8 0";
    private static final String VAGUE_2 = "M8 51c4.6-3 9.2-3 13.8 0s9.2 3 13.8 0 9.2-3 13.8 0 9.2 3 13.8 0";

    // Icônes au trait (grille 24 x 24), dessinées comme des formes pleines
    public static final String ZONE = "M12 1.5A7.5 7.5 0 0 0 4.5 9C4.5 14.6 12 22.5 12 22.5S19.5 14.6 19.5 9A7.5 7.5 0 0 0 12 1.5ZM12 6A3 3 0 1 1 12 12A3 3 0 1 1 12 6Z";
    public static final String TABLEAU = "M3 3H11V11H3ZM13 3H21V8H13ZM13 10H21V21H13ZM3 13H11V21H3Z";
    public static final String UTILISATEURS = "M9 3A4 4 0 1 1 9 11A4 4 0 1 1 9 3ZM1 21C1 16.6 4.6 13.5 9 13.5C13.4 13.5 17 16.6 17 21ZM16.5 4.2A3.4 3.4 0 1 1 16.5 10.8A5.4 5.4 0 0 0 16.5 4.2ZM18.6 13.8C21.2 14.8 23 17.4 23 21H19C19 18.2 18.9 15.9 18.6 13.8Z";
    public static final String REGLAGES = "M3 5H21V7H3ZM3 11H21V13H3ZM3 17H21V19H3ZM6 3H10V9H6ZM14 9H18V15H14ZM8 15H12V21H8Z";
    public static final String CLOCHE = "M12 2A6.5 6.5 0 0 0 5.5 8.5V13.5L3.5 17H20.5L18.5 13.5V8.5A6.5 6.5 0 0 0 12 2ZM9.5 18.5H14.5A2.5 2.5 0 0 1 9.5 18.5Z";
    public static final String TRIANGLE = "M12 2L1 21.5H23ZM11 9H13V15H11ZM11 17H13V19H11Z";
    public static final String CAMION = "M1 5H14V16H1ZM15 8.5H19L23 12.5V16H15ZM5.5 15A2.5 2.5 0 1 1 5.5 20A2.5 2.5 0 1 1 5.5 15ZM18 15A2.5 2.5 0 1 1 18 20A2.5 2.5 0 1 1 18 15Z";
    public static final String RAPPORT = "M5 2H15L20 7V22H5ZM8 18H10V13H8ZM11.5 18H13.5V10H11.5ZM15 18H17V14.5H15Z";
    public static final String MISSION = "M6 4H8V6H16V4H18V22H6ZM9 2H15V5H9ZM8.5 11.5L10 10L11.3 11.3L14.8 7.8L16.3 9.3L11.3 14.3Z";
    public static final String TENDANCE = "M2 19.5H22V21.5H2ZM3 15.5L9 9.5L13 13.5L19.6 6.9L18 5.3H22.5V9.8L21 8.3L13 16.3L9 12.3L4.4 16.9Z";
    public static final String ENGRENAGE = "M19.6 8.9L22.6 9.9L22.6 14.1L19.6 15.1L21.0 18.0L18.0 21.0L15.2 19.6L14.1 22.6L9.9 22.6L8.9 19.6L6.0 21.0L3.0 18.0L4.4 15.2L1.4 14.1L1.4 9.9L4.4 8.9L3.0 6.0L6.0 3.0L8.8 4.4L9.9 1.4L14.1 1.4L15.1 4.4L18.0 3.0L21.0 6.0ZM12 8.5A3.5 3.5 0 1 0 12 15.5A3.5 3.5 0 1 0 12 8.5Z";

    private Theme() {
    }

    private static Boolean sombreCache;

    /**
     * Applique le thème Aquaguard à une fenêtre : feuille de style, mode sombre et taille du texte
     * choisis dans les Paramètres. Peut être rappelée après un changement de réglage.
     */
    public static void appliquer(Scene scene) {
        URL clair = Theme.class.getResource("aquaguard.css");
        URL sombre = Theme.class.getResource("aquaguard-sombre.css");
        scene.getStylesheets().removeIf(f -> f.endsWith("aquaguard.css") || f.endsWith("aquaguard-sombre.css"));
        if (clair != null) {
            scene.getStylesheets().add(clair.toExternalForm());
        }
        if (sombre != null && estSombre()) {
            scene.getStylesheets().add(sombre.toExternalForm());
        }
        Effets.installer(scene);
        if (scene.getRoot() != null) {
            String style = scene.getRoot().getStyle() == null ? "" : scene.getRoot().getStyle().replaceAll("-fx-font-size: *[0-9]+px;", "");
            scene.getRoot().setStyle(style + "-fx-font-size: " + ParametresService.get().getParametres().getTailleTexte().getPixels() + "px;");
        }
    }

    /** Le mode sombre est-il actif ? (Automatique : lu une fois auprès du système.) */
    public static boolean estSombre() {
        Parametres.Theme t = ParametresService.get().getParametres().getTheme();
        if (t == Parametres.Theme.SOMBRE) {
            return true;
        }
        if (t == Parametres.Theme.CLAIR) {
            return false;
        }
        if (sombreCache == null) {
            sombreCache = ParametresService.systemeEnModeSombre();
        }
        return sombreCache;
    }

    /** Les animations sont-elles réduites ? (réglage d'accessibilité) */
    public static boolean animationsReduites() {
        return ParametresService.get().getParametres().isAnimationsReduites();
    }

    /** Applique la feuille de style à une boîte de dialogue. */
    public static void appliquer(Dialog<?> dialogue) {
        URL css = Theme.class.getResource("aquaguard.css");
        URL sombre = Theme.class.getResource("aquaguard-sombre.css");
        if (css != null) {
            dialogue.getDialogPane().getStylesheets().add(css.toExternalForm());
        }
        if (sombre != null && estSombre()) {
            dialogue.getDialogPane().getStylesheets().add(sombre.toExternalForm());
        }
    }

    /**
     * Le symbole de la marque : une goutte lagune traversée par une vague.
     * @param taille   côté en pixels
     * @param surFonce true sur un fond sombre (goutte claire, vague sombre)
     */
    public static Node logo(double taille, boolean surFonce) {
        SVGPath goutte = new SVGPath();
        goutte.setContent(GOUTTE);
        goutte.setFill(Color.web(surFonce ? "#7CC4BA" : "#10706A"));

        SVGPath vague1 = new SVGPath();
        vague1.setContent(VAGUE_1);
        vague1.setFill(null);
        vague1.setStroke(Color.web(surFonce ? "#0C2D3A" : "#FFFFFF"));
        vague1.setStrokeWidth(4.6);
        vague1.setStrokeLineCap(StrokeLineCap.ROUND);

        SVGPath vague2 = new SVGPath();
        vague2.setContent(VAGUE_2);
        vague2.setFill(null);
        vague2.setStroke(Color.web(surFonce ? "#10706A" : "#7CC4BA"));
        vague2.setStrokeWidth(3);
        vague2.setStrokeLineCap(StrokeLineCap.ROUND);

        SVGPath decoupe = new SVGPath();
        decoupe.setContent(GOUTTE);
        Group vagues = new Group(vague1, vague2);
        vagues.setClip(decoupe);

        Group dessin = new Group(goutte, vagues);
        double echelle = taille / 64.0;
        dessin.setScaleX(echelle);
        dessin.setScaleY(echelle);
        StackPane cadre = new StackPane(new Group(dessin));
        cadre.setMinSize(taille, taille);
        cadre.setPrefSize(taille, taille);
        cadre.setMaxSize(taille, taille);
        return cadre;
    }

    /** Icône de la fenêtre et de la barre des tâches : le symbole sur un carré bleu nuit arrondi. */
    public static void iconeFenetre(Stage stage) {
        if (!stage.getIcons().isEmpty()) {
            return;
        }
        try {
            for (int taille : new int[] {64, 32}) {
                StackPane fond = new StackPane(logo(taille * 0.72, true));
                fond.setStyle("-fx-background-color: #0C2D3A; -fx-background-radius: " + (taille / 4.5) + ";");
                fond.setMinSize(taille, taille);
                fond.setMaxSize(taille, taille);
                new Scene(fond, taille, taille, Color.TRANSPARENT);
                fond.applyCss();
                fond.layout();
                SnapshotParameters parametres = new SnapshotParameters();
                parametres.setFill(Color.TRANSPARENT);
                stage.getIcons().add(fond.snapshot(parametres, new WritableImage(taille, taille)));
            }
        } catch (Exception e) {
            // sans icône si le dessin échoue : aucune incidence sur l'application
        }
    }

    /** Icône vectorielle ; sa couleur vient de la feuille de style (classe « icone »). */
    public static Region icone(String trace, double taille) {
        SVGPath forme = new SVGPath();
        forme.setContent(trace);
        Region icone = new Region();
        icone.setShape(forme);
        icone.setMinSize(taille, taille);
        icone.setPrefSize(taille, taille);
        icone.setMaxSize(taille, taille);
        icone.getStyleClass().add("icone");
        return icone;
    }
}
