package Views;

import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Intro cinématique (environ 6 secondes) : une goutte tombe dans la nuit, touche l'eau, des anneaux
 * s'étendent, la mer se lève sous la lumière de l'aube, puis « Aquaguard » et « Chaque goutte compte. ».
 * Le bouton « Passer l'intro » mène directement à la connexion.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class IntroView {
    private static final double DUREE = 6.2;

    private final Stage stage;
    private final Runnable ensuite;
    private AnimationTimer minuteur;
    private boolean terminee = false;

    public IntroView(Stage stage, Runnable ensuite) {
        this.stage = stage;
        this.ensuite = ensuite;
    }

    public void afficher() {
        Canvas toile = new Canvas(960, 640);
        StackPane racine = new StackPane(toile);
        racine.setStyle("-fx-background-color: #04131A;");
        toile.widthProperty().bind(racine.widthProperty());
        toile.heightProperty().bind(racine.heightProperty());

        // Titre et slogan, qui apparaissent après l'impact
        Label titre = new Label("Aquaguard");
        titre.setStyle("-fx-text-fill: #F2FAF8; -fx-font-size: 72px; -fx-font-weight: bold;");
        Label slogan = new Label("Chaque goutte compte.");
        slogan.setStyle("-fx-text-fill: #E8DCC0; -fx-font-size: 20px;");
        VBox textes = new VBox(10, Theme.logo(58, true), titre, slogan);
        textes.setAlignment(Pos.TOP_CENTER);
        textes.setPadding(new Insets(110, 0, 0, 0));
        textes.setMouseTransparent(true);
        textes.getChildren().forEach(n -> n.setOpacity(0));

        Button passer = new Button("Passer l'intro");
        passer.setStyle("-fx-background-color: rgba(6, 26, 34, 0.6); -fx-border-color: #7CC4BA; -fx-border-radius: 999; "
                + "-fx-background-radius: 999; -fx-text-fill: #F2FAF8; -fx-padding: 8 18 8 18;");
        passer.setOnAction(e -> terminer());
        StackPane.setAlignment(passer, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(passer, new Insets(0, 28, 26, 0));
        racine.getChildren().addAll(textes, passer);

        Scene scene = new Scene(racine, 960, 640);
        stage.setTitle("Aquaguard");
        Theme.iconeFenetre(stage);
        stage.setScene(scene);
        stage.show();

        final long debut = System.nanoTime();
        final boolean[] titreMontre = {false}, sloganMontre = {false};
        minuteur = new AnimationTimer() {
            @Override
            public void handle(long maintenant) {
                double t = (maintenant - debut) / 1e9;
                dessiner(toile.getGraphicsContext2D(), toile.getWidth(), toile.getHeight(), t);
                if (t > 2.6 && !titreMontre[0]) {
                    titreMontre[0] = true;
                    apparaitre(textes.getChildren().get(0), 0);
                    apparaitre(textes.getChildren().get(1), 150);
                }
                if (t > 3.8 && !sloganMontre[0]) {
                    sloganMontre[0] = true;
                    apparaitre(textes.getChildren().get(2), 0);
                }
                if (t > DUREE) {
                    terminer();
                }
            }
        };
        minuteur.start();
        passer.requestFocus();
    }

    private void apparaitre(javafx.scene.Node n, int retardMs) {
        FadeTransition f = new FadeTransition(Duration.millis(1100), n);
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(1200), n);
        n.setTranslateY(20);
        t.setToY(0);
        ParallelTransition p = new ParallelTransition(f, t);
        p.setDelay(Duration.millis(retardMs));
        p.play();
    }

    private void terminer() {
        if (terminee) {
            return;
        }
        terminee = true;
        minuteur.stop();
        FadeTransition f = new FadeTransition(Duration.millis(350), stage.getScene().getRoot());
        f.setToValue(0);
        f.setOnFinished(e -> ensuite.run());
        f.play();
    }

    private static double lisse(double v) {
        v = Math.max(0, Math.min(1, v));
        return v * v * (3 - 2 * v);
    }

    /** Une image de l'intro au temps t (en secondes). */
    static void dessiner(GraphicsContext g, double w, double h, double t) {
        double horizon = h * 0.55;
        double aube = lisse((t - 0.3) / 2.2);
        double levee = 0.06 + 0.94 * lisse((t - 1.7) / 1.8);

        // Ciel de nuit qui s'éclaircit
        g.setFill(new LinearGradient(0, 0, 0, horizon, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#04131A")), new Stop(1, Color.web("#04131A").interpolate(Color.web("#16424C"), aube))));
        g.fillRect(0, 0, w, h);
        g.setFill(new RadialGradient(0, 0, w * 0.34, horizon, w * 0.55, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(232, 220, 192, 0.26 * aube)), new Stop(1, Color.rgb(232, 220, 192, 0))));
        g.fillRect(0, 0, w, h);

        // Huit couches de vagues, du large au rivage
        int n = 8;
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1);
            double base = horizon + 4 + (h - horizon + 40) * Math.pow(f, 1.45);
            double a = (3 + 24 * f) * levee, k = 0.011 - 0.0065 * f, v = 0.5 + 0.55 * f, ph = i * 1.9;
            int points = (int) (w / 8) + 4;
            double[] xs = new double[points + 2], ys = new double[points + 2];
            for (int j = 0; j < points; j++) {
                double x = -16 + j * 8;
                xs[j] = x;
                ys[j] = base + a * (0.62 * Math.sin(k * x - t * v + ph) + 0.38 * Math.sin(k * 2.2 * x + t * v * 1.35 + ph * 1.7));
            }
            xs[points] = xs[points - 1];
            ys[points] = h + 2;
            xs[points + 1] = xs[0];
            ys[points + 1] = h + 2;
            Color c = Color.rgb(34, 98, 104).interpolate(Color.rgb(8, 33, 44), f);
            g.setFill(c);
            g.fillPolygon(xs, ys, points + 2);
            g.setStroke(Color.rgb(207, 233, 228, (0.12 + 0.22 * f) * levee + 0.04));
            g.setLineWidth(1 + 1.2 * f);
            g.strokePolyline(xs, ys, points);
        }

        // Reflets de l'aube
        for (int r = 0; r < 18 && aube > 0; r++) {
            double yy = horizon + 10 + r * 9, xx = w * 0.34 + Math.sin(r * 12.9 + t * 0.9) * (30 + r * 6);
            g.setFill(Color.rgb(232, 220, 192, Math.max(0, 0.16 * aube * (1 - r / 18.0) * (0.6 + 0.4 * Math.sin(t * 2 + r)))));
            g.fillRect(xx - (20 + r * 3), yy, 40 + r * 6, 1.5);
        }

        // La goutte, l'impact et les anneaux
        double ix = w * 0.5, iy = horizon + 18;
        if (t > 0.5 && t < 1.62) {
            double p = (t - 0.5) / 1.12, y = -30 + (iy + 30) * p * p;
            g.setFill(new RadialGradient(0, 0, ix, y, 40, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(124, 196, 186, 0.35)), new Stop(1, Color.rgb(124, 196, 186, 0))));
            g.fillRect(ix - 40, y - 40, 80, 80);
            g.setFill(Color.web("#CFE9E4"));
            g.beginPath();
            g.moveTo(ix, y - 18);
            g.bezierCurveTo(ix + 9, y - 4, ix + 9, y + 8, ix, y + 8);
            g.bezierCurveTo(ix - 9, y + 8, ix - 9, y - 4, ix, y - 18);
            g.fill();
        }
        if (t >= 1.6 && t < 4.2) {
            for (int r = 0; r < 4; r++) {
                double age = t - 1.6 - r * 0.28;
                if (age <= 0) {
                    continue;
                }
                double rayon = age * 330, alpha = Math.max(0, 0.55 * (1 - age / 2.4));
                g.setStroke(Color.rgb(207, 233, 228, alpha));
                g.setLineWidth(2 - r * 0.35);
                g.strokeOval(ix - rayon, iy - rayon * 0.16, rayon * 2, rayon * 0.32);
            }
            double e = t - 1.6;
            for (int s = 0; s < 9 && e < 0.7; s++) {
                double ang = Math.PI * (0.15 + 0.7 * s / 8), vit = 170 + (s % 3) * 50;
                double sx = ix + Math.cos(ang) * vit * e * (s % 2 == 1 ? 1 : -1), sy = iy - Math.sin(ang) * vit * e + 420 * e * e;
                g.setFill(Color.rgb(207, 233, 228, 0.8 * (1 - e / 0.7)));
                g.fillOval(sx - 2.2, sy - 2.2, 4.4, 4.4);
            }
        }
    }
}
