package Views;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

/**
 * Fond animé de l'écran de connexion : la mer au lever du jour, qui réagit au curseur.
 * - les vagues se soulèvent là où passe la souris et suivent légèrement ses mouvements ;
 * - au-dessus de l'eau, le curseur laisse des ronds dans l'eau ;
 * - une lumière douce suit la souris.
 * Avec « Réduire les animations », la mer est dessinée une seule fois, immobile.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class MerVivante extends Pane {
    private static final int COUCHES = 7;

    private final Canvas toile = new Canvas();
    private final List<double[]> ronds = new ArrayList<double[]>();   // x, y, âge (s)
    private double sourisX = -1;
    private double sourisY = -1;
    private double suiviX = -1;          // position lissée (les vagues suivent avec douceur)
    private double houle = 0;            // intensité de la réaction au curseur (0 à 1)
    private double dernierRond = 0;
    private double temps = 0;
    private long precedent = 0;
    private final AnimationTimer minuteur;

    public MerVivante() {
        getChildren().add(toile);
        setMouseTransparent(true);
        minuteur = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (getScene() == null || getScene().getWindow() == null || !getScene().getWindow().isShowing()) {
                    stop();      // l'écran a été quitté : l'animation s'arrête
                    return;
                }
                double dt = precedent == 0 ? 0.016 : Math.min(0.05, (now - precedent) / 1e9);
                precedent = now;
                temps += dt;
                avancer(dt);
                dessiner();
            }
        };
        sceneProperty().addListener((o, a, scene) -> {
            if (scene != null) {
                // Le curseur est suivi sur toute la fenêtre (la carte de connexion est au-dessus du fond)
                scene.addEventFilter(MouseEvent.MOUSE_MOVED, e -> {
                    sourisX = e.getSceneX();
                    sourisY = e.getSceneY();
                });
                scene.addEventFilter(MouseEvent.MOUSE_EXITED_TARGET, e -> {
                    if (e.getTarget() == scene.getRoot()) {
                        sourisX = -1;
                    }
                });
                if (Theme.animationsReduites()) {
                    dessiner();
                } else {
                    minuteur.start();
                }
            }
        });
    }

    @Override
    protected void layoutChildren() {
        toile.setWidth(getWidth());
        toile.setHeight(getHeight());
        dessiner();
    }

    private double horizon() {
        return getHeight() * 0.62;
    }

    /** Fait évoluer la houle et les ronds dans l'eau. */
    private void avancer(double dt) {
        boolean present = sourisX >= 0;
        houle += ((present ? 1 : 0) - houle) * Math.min(1, dt * 2.5);
        if (present) {
            suiviX = suiviX < 0 ? sourisX : suiviX + (sourisX - suiviX) * Math.min(1, dt * 4);
            if (sourisY > horizon() && temps - dernierRond > 0.14) {
                ronds.add(new double[] {sourisX, sourisY, 0});
                dernierRond = temps;
            }
        }
        for (Iterator<double[]> it = ronds.iterator(); it.hasNext();) {
            double[] r = it.next();
            r[2] += dt;
            if (r[2] > 1.6) {
                it.remove();
            }
        }
        while (ronds.size() > 14) {
            ronds.remove(0);
        }
    }

    private void dessiner() {
        double w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        GraphicsContext g = toile.getGraphicsContext2D();
        double hz = horizon();

        // Ciel du lever du jour
        g.setFill(new LinearGradient(0, 0, 0, hz, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#04131A")), new Stop(0.7, Color.web("#0C2D3A")), new Stop(1, Color.web("#16424C"))));
        g.fillRect(0, 0, w, h);
        double lx = sourisX >= 0 ? sourisX : w * 0.5;
        double ly = sourisX >= 0 ? Math.min(sourisY, hz) : hz;
        g.setFill(new RadialGradient(0, 0, lx, ly, Math.max(w, h) * 0.45, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(232, 220, 192, 0.10 + 0.06 * houle)), new Stop(1, Color.rgb(232, 220, 192, 0))));
        g.fillRect(0, 0, w, h);

        // Couches de vagues, du large au rivage
        double decalage = suiviX < 0 ? 0 : (suiviX - w / 2) / w;
        for (int i = 0; i < COUCHES; i++) {
            double f = i / (double) (COUCHES - 1);
            double base = hz + 2 + (h - hz + 30) * Math.pow(f, 1.4);
            double a = 3 + 18 * f, k = 0.011 - 0.006 * f, v = 0.45 + 0.5 * f, ph = i * 1.9 + decalage * (1 + 3 * f);
            int n = (int) (w / 10) + 4;
            double[] xs = new double[n + 2], ys = new double[n + 2];
            for (int j = 0; j < n; j++) {
                double x = -20 + j * 10;
                double bosse = suiviX < 0 ? 0 : Math.exp(-Math.pow((x - suiviX) / (110 + 90 * f), 2)) * houle;
                double amp = a * (1 + 1.6 * bosse);
                xs[j] = x;
                ys[j] = base - bosse * (6 + 10 * f)
                        + amp * (0.62 * Math.sin(k * x - temps * v + ph) + 0.38 * Math.sin(k * 2.2 * x + temps * v * 1.3 + ph * 1.7));
            }
            xs[n] = xs[n - 1];
            ys[n] = h + 2;
            xs[n + 1] = xs[0];
            ys[n + 1] = h + 2;
            g.setFill(Color.rgb(34, 104, 108).interpolate(Color.rgb(12, 52, 62), f).interpolate(Color.web("#10706A"), 0.15 * (1 - f)));
            g.fillPolygon(xs, ys, n + 2);
            g.setStroke(Color.rgb(207, 233, 228, 0.10 + 0.18 * f));
            g.setLineWidth(1 + f);
            g.strokePolyline(xs, ys, n);
        }

        // Ronds dans l'eau laissés par le curseur
        for (double[] r : ronds) {
            double age = r[2];
            double rayon = 6 + age * 70;
            double alpha = Math.max(0, 0.45 * (1 - age / 1.6));
            g.setStroke(Color.rgb(207, 233, 228, alpha));
            g.setLineWidth(1.4);
            g.strokeOval(r[0] - rayon, r[1] - rayon * 0.28, rayon * 2, rayon * 0.56);
        }
    }
}
