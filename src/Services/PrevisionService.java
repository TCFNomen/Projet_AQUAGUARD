package Services;

import Models.MesureEau;
import Models.Parametre;
import Models.Prevision;
import Models.Seuil;
import java.util.List;

/**
 * Prévision de tendance : droite des moindres carrés sur les n dernières mesures d'un paramètre,
 * prolongée pour estimer quand elle croisera un seuil.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class PrevisionService {
    /** Écart supposé entre deux mesures, en minutes (simulation : une mesure toutes les 5 minutes). */
    public static final int MINUTES_ENTRE_MESURES = 5;
    /** Au-delà de cet horizon, on ne prévoit rien. */
    public static final int HORIZON_MINUTES = 360;
    /** En dessous de cette fiabilité, la tendance est trop incertaine pour prévoir un franchissement. */
    public static final double R2_MINIMUM = 0.4;

    /**
     * @param mesures toutes les mesures de la zone, de la plus ancienne à la plus récente
     * @param n       nombre de mesures récentes à utiliser
     * @return la prévision, ou null s'il y a moins de 3 mesures
     */
    public Prevision prevoir(List<MesureEau> mesures, Parametre parametre, Seuil seuil, int n) {
        if (mesures == null || mesures.size() < 3) {
            return null;
        }
        int debut = Math.max(0, mesures.size() - n);
        int taille = mesures.size() - debut;
        double[] y = new double[taille];
        for (int i = 0; i < taille; i++) {
            y[i] = mesures.get(debut + i).getValeur(parametre);
        }
        // Moindres carrés : b = Σ(x - x̄)(y - ȳ) / Σ(x - x̄)²,  a = ȳ - b·x̄
        double mx = (taille - 1) / 2.0, my = 0;
        for (double v : y) {
            my += v;
        }
        my /= taille;
        double sxy = 0, sxx = 0, syy = 0;
        for (int i = 0; i < taille; i++) {
            sxy += (i - mx) * (y[i] - my);
            sxx += (i - mx) * (i - mx);
            syy += (y[i] - my) * (y[i] - my);
        }
        double b = sxy / sxx;
        double a = my - b * mx;
        double r2 = syy == 0 ? 1 : (sxy * sxy) / (sxx * syy);
        double derniere = y[taille - 1];

        boolean horsSeuil = seuil != null && seuil.estDepasse(derniere);
        Double cible = null;
        Integer minutes = null;
        if (seuil != null && !horsSeuil && r2 >= R2_MINIMUM && Math.abs(b) > 1e-9) {
            if (b > 0) {
                cible = seuil.getValeurMax();
            } else if (seuil.getValeurMin() > 0) {
                cible = seuil.getValeurMin();   // un seuil bas à 0 ne peut pas être franchi vers le bas
            }
            if (cible != null) {
                double x = (cible - a) / b;                       // indice où la droite croise le seuil
                double mesuresRestantes = x - (taille - 1);
                int m = (int) Math.round(mesuresRestantes * MINUTES_ENTRE_MESURES);
                if (mesuresRestantes > 0 && m <= HORIZON_MINUTES) {
                    minutes = Math.max(1, m);
                } else {
                    cible = null;
                }
            }
        }
        return new Prevision(parametre, a, b, r2, derniere, cible, minutes, horsSeuil, taille);
    }
}
