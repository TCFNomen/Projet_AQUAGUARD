package Views;

import Models.Prevision;
import Models.Seuil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

/**
 * Graphique de l'écran Tendance et prévision : les dernières mesures (trait plein), la plage normale
 * (bande verte), la prévision (tirets) prolongée d'une heure et le point où elle franchit un seuil.
 * Dessiné avec des formes JavaFX ; les couleurs viennent de la feuille de style (mode clair ou sombre).
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class GraphiquePrevision extends Pane {
    /** Nombre de mesures futures représentées (12 x 5 minutes = 1 heure). */
    public static final int FUTUR = 12;

    private List<Double> valeurs = new ArrayList<Double>();
    private Seuil seuil;
    private Prevision prevision;
    private String unite = "";
    private int decimales = 1;

    public GraphiquePrevision() {
        setMinHeight(240);
        setPrefHeight(300);
    }

    public void setDonnees(List<Double> valeurs, Seuil seuil, Prevision prevision, String unite, int decimales) {
        this.valeurs = valeurs;
        this.seuil = seuil;
        this.prevision = prevision;
        this.unite = unite;
        this.decimales = decimales;
        requestLayout();
    }

    @Override
    protected void layoutChildren() {
        getChildren().clear();
        double w = getWidth(), h = getHeight();
        if (w < 50 || h < 50 || valeurs.isEmpty()) {
            return;
        }
        double gauche = 48, droite = w - 14, haut = 18, bas = h - 30;
        int passe = valeurs.size();
        int total = passe - 1 + FUTUR;
        double pasX = (droite - gauche) / Math.max(1, total);

        // Échelle verticale : les mesures, les seuils et la prévision restent visibles
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (double v : valeurs) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (seuil != null) {
            min = Math.min(min, seuil.getValeurMin());
            max = Math.max(max, seuil.getValeurMax());
        }
        if (prevision != null) {
            double fin = prevision.valeurPrevue(prevision.getNombreMesures() - 1 + FUTUR);
            min = Math.min(min, fin);
            max = Math.max(max, fin);
        }
        double marge = Math.max((max - min) * 0.12, 0.5);
        // l'axe ne descend pas sous la plus petite valeur possible (pas de conductivité négative)
        Models.Parametre param = seuil != null ? seuil.getParametre() : (prevision != null ? prevision.getParametre() : null);
        double plancher = param == null ? -Double.MAX_VALUE : param.getBornePlausibleMin();
        final double yMin = Math.max(min - marge, Math.min(min, plancher)), yMax = max + marge;
        java.util.function.DoubleUnaryOperator Y = v -> bas - (v - yMin) / (yMax - yMin) * (bas - haut);
        java.util.function.IntToDoubleFunction X = i -> gauche + i * pasX;

        // Grille et graduations
        for (int k = 0; k <= 4; k++) {
            double v = yMin + k * (yMax - yMin) / 4;
            double y = Y.applyAsDouble(v);
            Line l = new Line(gauche, y, droite, y);
            l.getStyleClass().add("g-grille");
            Text t = new Text(4, y + 4, format(v));
            t.getStyleClass().add("graduation");
            getChildren().addAll(l, t);
        }

        // Plage normale
        if (seuil != null) {
            double yH = Y.applyAsDouble(seuil.getValeurMax()), yB = Y.applyAsDouble(seuil.getValeurMin());
            Rectangle bande = new Rectangle(gauche, Math.min(yH, yB), droite - gauche, Math.abs(yB - yH));
            bande.getStyleClass().add("g-bande");
            Line lh = new Line(gauche, yH, droite, yH);
            Line lb = new Line(gauche, yB, droite, yB);
            lh.getStyleClass().add("g-seuil");
            lb.getStyleClass().add("g-seuil");
            getChildren().addAll(bande, lh, lb);
        }

        // « maintenant » et repères de temps
        double xMaintenant = X.applyAsDouble(passe - 1);
        Line maintenant = new Line(xMaintenant, haut - 6, xMaintenant, bas);
        maintenant.getStyleClass().add("g-maintenant");
        getChildren().add(maintenant);
        double ecart = prevision == null ? 5 : prevision.getMinutesParMesure();
        boolean ancienne = prevision != null && prevision.isAncienne();
        getChildren().add(texteCentre(ancienne ? "dernière mesure" : "maintenant", xMaintenant, h - 10));
        Text debut = new Text(gauche, h - 10, (ancienne ? "" : "il y a ") + duree((long) ((passe - 1) * ecart)) + (ancienne ? " avant" : ""));
        debut.getStyleClass().add("graduation");
        Text fin = new Text(0, h - 10, (ancienne ? "" : "dans ") + duree((long) (FUTUR * ecart)) + (ancienne ? " après" : ""));
        fin.getStyleClass().add("graduation");
        fin.setX(droite - fin.getLayoutBounds().getWidth());
        getChildren().addAll(debut, fin);

        // Prévision (tirets) sur les mesures utilisées, prolongée d'une heure
        String niveau = "normal";
        if (prevision != null) {
            niveau = prevision.getNiveau() == Prevision.Niveau.ALERTE ? "alerte"
                    : (prevision.getNiveau() == Prevision.Niveau.AVERTISSEMENT ? "avert" : "normal");
            int premier = passe - prevision.getNombreMesures();
            int dernier = passe - 1 + FUTUR;
            Line ligne = new Line(X.applyAsDouble(premier), Y.applyAsDouble(prevision.valeurPrevue(0)),
                    X.applyAsDouble(dernier), Y.applyAsDouble(prevision.valeurPrevue(dernier - premier)));
            ligne.getStyleClass().addAll("g-prevision", "g-prevision-" + niveau);
            getChildren().add(ligne);
        }

        // Mesures (trait plein et points ; corail = hors seuil)
        Polyline courbe = new Polyline();
        courbe.getStyleClass().add("g-courbe");
        for (int i = 0; i < passe; i++) {
            courbe.getPoints().addAll(X.applyAsDouble(i), Y.applyAsDouble(valeurs.get(i)));
        }
        getChildren().add(courbe);
        for (int i = 0; i < passe; i++) {
            double v = valeurs.get(i);
            Circle c = new Circle(X.applyAsDouble(i), Y.applyAsDouble(v), i == passe - 1 ? 5 : 3);
            c.getStyleClass().add(seuil != null && seuil.estDepasse(v) ? "g-point-hors" : "g-point");
            getChildren().add(c);
        }

        // Franchissement prévu
        if (prevision != null && prevision.getSeuilFranchi() != null) {
            double mesuresRestantes = prevision.getMinutesAvantFranchissement() / prevision.getMinutesParMesure();
            double xc = X.applyAsDouble(passe - 1) + mesuresRestantes * pasX;
            if (xc <= droite + 1) {
                double yc = Y.applyAsDouble(prevision.getSeuilFranchi());
                Circle rond = new Circle(xc, yc, 8);
                rond.getStyleClass().addAll("g-croisement", "g-prevision-" + niveau);
                java.time.LocalDateTime depart = prevision.isAncienne() ? prevision.getDateDerniere() : java.time.LocalDateTime.now();
                java.time.LocalDateTime quand = depart.plusMinutes(prevision.getMinutesAvantFranchissement());
                Text t = new Text(prevision.getMinutesAvantFranchissement() < 24 * 60 && !prevision.isAncienne()
                        ? "seuil franchi vers " + quand.getHour() + " h " + String.format("%02d", quand.getMinute())
                        : "seuil franchi vers le " + quand.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                t.getStyleClass().addAll("g-texte-croisement", "prevision-" + niveau);
                double largeur = t.getLayoutBounds().getWidth();
                t.setX(Math.max(gauche, Math.min(xc - largeur / 2, droite - largeur)));
                t.setY(yc < haut + 24 ? yc + 24 : yc - 14);
                getChildren().addAll(rond, t);
            }
        }
    }

    private Text texteCentre(String texte, double x, double y) {
        Text t = new Text(texte);
        t.getStyleClass().add("graduation");
        t.setX(x - t.getLayoutBounds().getWidth() / 2);
        t.setY(y);
        return t;
    }

    private String format(double v) {
        return String.format(Locale.FRENCH, "%." + decimales + "f", v);
    }

    /** Durée lisible : « 25 min », « 1 h 30 », « 3 jours », « 2 mois », « 3 ans ». */
    static String duree(long minutes) {
        if (minutes < 60) {
            return minutes + " min";
        }
        if (minutes < 48 * 60) {
            long m = minutes % 60;
            return (minutes / 60) + " h" + (m == 0 ? "" : " " + String.format("%02d", m));
        }
        long jours = Math.round(minutes / 1440.0);
        if (jours < 60) {
            return jours + " jours";
        }
        long mois = Math.round(jours / 30.44);
        if (mois < 24) {
            return mois + " mois";
        }
        return Math.round(jours / 365.25) + " ans";
    }
}
