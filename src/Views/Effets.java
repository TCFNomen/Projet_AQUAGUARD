package Views;

import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.event.EventHandler;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.util.Duration;

/**
 * Interface vivante : réactions au curseur, installées une fois par fenêtre (Theme.appliquer).
 * - les boutons grossissent légèrement au survol et s'enfoncent au clic ;
 * - les entrées de la barre latérale glissent vers la droite ;
 * - les cartes (classe « carte-vivante ») sont éclairées par une lueur lagune qui suit la souris.
 * Rien ne bouge si « Réduire les animations » est coché dans les Paramètres.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public final class Effets {
    public static final String CARTE = "carte-vivante";
    private static final String CLE = "aquaguard.effets";
    private static final Duration DUREE = Duration.millis(140);

    private Effets() {
    }

    /** Installe les réactions au curseur sur une fenêtre (sans effet si déjà fait). */
    public static void installer(Scene scene) {
        if (scene.getProperties().containsKey(CLE)) {
            return;
        }
        Suivi suivi = new Suivi();
        scene.getProperties().put(CLE, suivi);
        scene.addEventFilter(MouseEvent.MOUSE_MOVED, suivi);
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, suivi);
        scene.addEventFilter(MouseEvent.MOUSE_EXITED_TARGET, e -> {
            if (e.getTarget() == scene.getRoot()) {
                suivi.quitterTout();
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            ButtonBase b = ancetre(e.getPickResult().getIntersectedNode(), ButtonBase.class);
            if (b != null && !Theme.animationsReduites() && !estLateral(b)) {
                echelle(b, 0.96, 70);
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> {
            ButtonBase b = ancetre(e.getPickResult().getIntersectedNode(), ButtonBase.class);
            if (b != null && !estLateral(b)) {
                echelle(b, b.isHover() && !Theme.animationsReduites() ? 1.04 : 1.0, 110);
            }
        });
    }

    /** Ce qui est sous le curseur : un bouton et/ou une carte. */
    private static final class Suivi implements EventHandler<MouseEvent> {
        private ButtonBase bouton;
        private Region carte;

        @Override
        public void handle(MouseEvent e) {
            Node sous = e.getPickResult().getIntersectedNode();
            ButtonBase b = ancetre(sous, ButtonBase.class);
            if (b != bouton) {
                if (bouton != null) {
                    sortir(bouton);
                }
                bouton = b;
                if (b != null && !b.isDisabled() && !Theme.animationsReduites()) {
                    entrer(b);
                }
            }
            Region c = carte(sous);
            if (c != carte) {
                if (carte != null) {
                    eteindre(carte);
                }
                carte = c;
            }
            if (c != null && !Theme.animationsReduites()) {
                Point2D p = c.sceneToLocal(e.getSceneX(), e.getSceneY());
                eclairer(c, p.getX(), p.getY());
            }
        }

        void quitterTout() {
            if (bouton != null) {
                sortir(bouton);
                bouton = null;
            }
            if (carte != null) {
                eteindre(carte);
                carte = null;
            }
        }
    }

    private static boolean estLateral(Node n) {
        return n.getStyleClass().contains("element-lateral");
    }

    private static void entrer(ButtonBase b) {
        if (estLateral(b)) {
            glisser(b, 4);
        } else {
            echelle(b, 1.04, 140);
        }
    }

    private static void sortir(ButtonBase b) {
        if (estLateral(b)) {
            glisser(b, 0);
        } else {
            echelle(b, 1.0, 140);
        }
    }

    private static void echelle(Node n, double v, int ms) {
        ScaleTransition t = new ScaleTransition(Duration.millis(ms), n);
        t.setToX(v);
        t.setToY(v);
        t.setInterpolator(Interpolator.EASE_OUT);
        t.play();
    }

    private static void glisser(Node n, double x) {
        TranslateTransition t = new TranslateTransition(DUREE, n);
        t.setToX(x);
        t.setInterpolator(Interpolator.EASE_OUT);
        t.play();
    }

    /** Lueur radiale centrée sur le curseur, par-dessus le fond de la carte. */
    private static void eclairer(Region c, double x, double y) {
        String lueur = Theme.estSombre() ? "rgba(79, 179, 166, 0.13)" : "rgba(16, 112, 106, 0.07)";
        c.setStyle("-fx-background-color: -ag-surface, radial-gradient(center " + Math.round(x) + "px " + Math.round(y)
                + "px, radius 280px, " + lueur + " 0%, transparent 100%);"
                + "-fx-background-insets: 0, 0; -fx-background-radius: 12, 12;"
                + "-fx-border-color: -ag-lagune; -fx-border-radius: 12; -fx-border-width: 1;");
    }

    private static void eteindre(Region c) {
        c.setStyle("");
    }

    private static Region carte(Node n) {
        while (n != null) {
            if (n instanceof Region && n.getStyleClass().contains(CARTE)) {
                return (Region) n;
            }
            n = n.getParent();
        }
        return null;
    }

    private static <T> T ancetre(Node n, Class<T> type) {
        while (n != null) {
            if (type.isInstance(n)) {
                return type.cast(n);
            }
            Parent p = n.getParent();
            n = p;
        }
        return null;
    }
}
