package Views;

import java.util.List;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;

/**
 * Petite courbe (sans axes) : bande de la plage normale, tracé des valeurs, dernier point coloré.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class MiniCourbe extends Region {
    private final Rectangle bande = new Rectangle();
    private final Polyline trace = new Polyline();
    private final Circle dernier = new Circle(3.5);
    private List<Double> valeurs;
    private Double min;
    private Double max;

    public MiniCourbe() {
        bande.getStyleClass().add("g-bande");
        trace.getStyleClass().add("g-courbe");
        trace.setStyle("-fx-stroke-width: 1.6;");
        dernier.getStyleClass().add("g-point");
        getChildren().addAll(bande, trace, dernier);
        setPrefSize(160, 42);
        setMinHeight(36);
        setMouseTransparent(true);
    }

    /** Valeurs dans l'ordre du temps ; min / max : plage normale (null : pas de bande). */
    public void setDonnees(List<Double> valeurs, Double min, Double max) {
        this.valeurs = valeurs;
        this.min = min;
        this.max = max;
        requestLayout();
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth(), h = getHeight();
        trace.getPoints().clear();
        boolean vide = valeurs == null || valeurs.size() < 2;
        trace.setVisible(!vide);
        dernier.setVisible(!vide);
        bande.setVisible(!vide && min != null && max != null);
        if (vide) {
            return;
        }
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (double v : valeurs) {
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        if (min != null && max != null) {
            // la bande reste visible, sans écraser la courbe
            double amp = Math.max(max - min, 1e-6);
            lo = Math.min(lo, Math.max(min, lo - amp * 0.15));
            hi = Math.max(hi, Math.min(max, hi + amp * 0.15));
        }
        double marge = (hi - lo) * 0.12 + 1e-6;
        final double a = lo - marge, b = hi + marge;
        java.util.function.DoubleUnaryOperator y = v -> h - 3 - (v - a) / (b - a) * (h - 6);
        if (min != null && max != null) {
            double y1 = Math.max(0, Math.min(h, y.applyAsDouble(max)));
            double y2 = Math.max(0, Math.min(h, y.applyAsDouble(min)));
            bande.setX(0);
            bande.setY(y1);
            bande.setWidth(w);
            bande.setHeight(Math.max(0, y2 - y1));
        }
        int n = valeurs.size();
        for (int i = 0; i < n; i++) {
            trace.getPoints().addAll(3 + i * (w - 8) / (n - 1), y.applyAsDouble(valeurs.get(i)));
        }
        double vDernier = valeurs.get(n - 1);
        dernier.setCenterX(3 + (w - 8));
        dernier.setCenterY(y.applyAsDouble(vDernier));
        dernier.getStyleClass().setAll(min != null && max != null && (vDernier < min || vDernier > max) ? "g-point-hors" : "g-point");
    }
}
