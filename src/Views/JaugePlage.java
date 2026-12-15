package Views;

import Models.NiveauAlerte;
import Models.Parametre;
import Models.Seuil;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;

/**
 * Jauge horizontale d'un paramètre :
 * bande verte = plage normale du seuil, bandes ambre = marge d'avertissement (10 % de la plage),
 * trait plein = dernière mesure, trait en tirets = valeur en cours de saisie.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class JaugePlage extends Region {
    private static final double HAUT_TEXTE = 16;
    private static final double EPAISSEUR = 8;

    private final Rectangle piste = rect("jauge-piste");
    private final Rectangle avertBas = rect("jauge-avert");
    private final Rectangle avertHaut = rect("jauge-avert");
    private final Rectangle bande = rect("jauge-bande");
    private final Line trait = new Line();
    private final Label texteTrait = new Label();
    private final Line apercu = new Line();
    private final Label texteApercu = new Label();
    private final Label gradMin = new Label();
    private final Label gradMax = new Label();

    private Parametre parametre;
    private Double min;
    private Double max;
    private Double valeur;
    private Double saisie;
    private boolean graduations;

    public JaugePlage() {
        trait.getStyleClass().add("jauge-trait");
        trait.setStrokeWidth(2.5);
        apercu.getStyleClass().add("jauge-apercu");
        apercu.setStrokeWidth(2);
        apercu.getStrokeDashArray().addAll(3.0, 2.0);
        texteTrait.getStyleClass().add("jauge-texte");
        texteApercu.getStyleClass().addAll("jauge-texte", "jauge-texte-apercu");
        gradMin.getStyleClass().add("graduation");
        gradMax.getStyleClass().add("graduation");
        getChildren().addAll(piste, avertBas, avertHaut, bande, trait, apercu, texteTrait, texteApercu, gradMin, gradMax);
        setMinHeight(HAUT_TEXTE + EPAISSEUR + 4);
        setPrefHeight(HAUT_TEXTE + EPAISSEUR + 4);
        setPrefWidth(260);
        setMinWidth(120);
        setMouseTransparent(true);
    }

    private static Rectangle rect(String classe) {
        Rectangle r = new Rectangle();
        r.getStyleClass().add(classe);
        r.setArcWidth(EPAISSEUR);
        r.setArcHeight(EPAISSEUR);
        return r;
    }

    /** Paramètre et seuil (seuil null : pas de bande). */
    public void setPlage(Parametre p, Seuil s) {
        setPlage(p, s == null ? null : s.getValeurMin(), s == null ? null : s.getValeurMax());
    }

    public void setPlage(Parametre p, Double mini, Double maxi) {
        this.parametre = p;
        this.min = mini;
        this.max = maxi;
        requestLayout();
    }

    public void setValeur(Double v) {
        this.valeur = v;
        requestLayout();
    }

    public void setSaisie(Double v) {
        this.saisie = v;
        requestLayout();
    }

    /** Affiche le minimum et le maximum sous la bande. */
    public void setGraduations(boolean oui) {
        this.graduations = oui;
        double h = HAUT_TEXTE + EPAISSEUR + 4 + (oui ? 16 : 0);
        setMinHeight(h);
        setPrefHeight(h);
        requestLayout();
    }

    /** Niveau d'une valeur par rapport au seuil (null : dans la plage ou pas de seuil). */
    public static NiveauAlerte niveau(Double v, Double mini, Double maxi) {
        if (v == null || mini == null || maxi == null || (v >= mini && v <= maxi)) {
            return null;
        }
        double ecart = v < mini ? mini - v : v - maxi;
        return ecart <= 0.10 * (maxi - mini) ? NiveauAlerte.AVERTISSEMENT : NiveauAlerte.ALERTE;
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        double y = HAUT_TEXTE + 2;
        double lo, hi;
        if (min != null && max != null) {
            double amp = Math.max(max - min, 1e-6);
            lo = min - amp * 0.7;
            hi = max + amp * 0.7;
        } else {
            lo = parametre == null ? 0 : parametre.getBornePlausibleMin();
            hi = parametre == null ? 1 : parametre.getBornePlausibleMax();
        }
        for (Double v : new Double[] {valeur, saisie}) {
            if (v != null) {
                lo = Math.min(lo, v);
                hi = Math.max(hi, v);
            }
        }
        if (parametre != null) {
            lo = Math.max(lo, parametre.getBornePlausibleMin());
            hi = Math.min(hi, parametre.getBornePlausibleMax());
        }
        if (hi <= lo) {
            hi = lo + 1;
        }
        final double a = lo, b = hi;
        java.util.function.DoubleUnaryOperator x = v -> Math.max(0, Math.min(w, (v - a) / (b - a) * w));

        place(piste, 0, y, w);
        boolean aSeuil = min != null && max != null;
        bande.setVisible(aSeuil);
        avertBas.setVisible(aSeuil);
        avertHaut.setVisible(aSeuil);
        gradMin.setVisible(aSeuil && graduations);
        gradMax.setVisible(aSeuil && graduations);
        if (aSeuil) {
            double marge = 0.10 * (max - min);
            place(avertBas, x.applyAsDouble(min - marge), y, x.applyAsDouble(min) - x.applyAsDouble(min - marge));
            place(avertHaut, x.applyAsDouble(max), y, x.applyAsDouble(max + marge) - x.applyAsDouble(max));
            place(bande, x.applyAsDouble(min), y, x.applyAsDouble(max) - x.applyAsDouble(min));
            if (graduations) {
                gradMin.setText(Saisie.format(min));
                gradMax.setText(Saisie.format(max));
                poserTexte(gradMin, x.applyAsDouble(min), y + EPAISSEUR + 2, w);
                poserTexte(gradMax, x.applyAsDouble(max), y + EPAISSEUR + 2, w);
            }
        }
        poserTrait(trait, texteTrait, valeur, x, y, w, "jauge-niveau");
        poserTrait(apercu, texteApercu, saisie, x, y, w, "jauge-niveau-apercu");
    }

    private void poserTrait(Line l, Label t, Double v, java.util.function.DoubleUnaryOperator x, double y, double w, String prefixe) {
        l.setVisible(v != null);
        t.setVisible(v != null);
        if (v == null) {
            return;
        }
        double px = Math.round(x.applyAsDouble(v)) + 0.5;
        l.setStartX(px);
        l.setEndX(px);
        l.setStartY(y - 4);
        l.setEndY(y + EPAISSEUR + 4);
        NiveauAlerte n = niveau(v, min, max);
        l.getStyleClass().removeAll("niveau-alerte", "niveau-avert");
        t.getStyleClass().removeAll("niveau-alerte", "niveau-avert");
        if (n != null) {
            String c = n == NiveauAlerte.ALERTE ? "niveau-alerte" : "niveau-avert";
            l.getStyleClass().add(c);
            t.getStyleClass().add(c);
        }
        t.setText(Saisie.format(v));
        poserTexte(t, px, -1, w);
    }

    private void poserTexte(Label t, double cx, double y, double w) {
        t.autosize();
        double lw = t.prefWidth(-1);
        t.resizeRelocate(Math.max(0, Math.min(w - lw, cx - lw / 2)), y, lw, t.prefHeight(-1));
    }

    private static void place(Rectangle r, double x, double y, double largeur) {
        r.setX(x);
        r.setY(y);
        r.setWidth(Math.max(0, largeur));
        r.setHeight(EPAISSEUR);
    }
}
