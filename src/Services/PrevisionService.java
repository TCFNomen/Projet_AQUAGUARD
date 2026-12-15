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
        double ecart = ecartMoyen(mesures.subList(debut, mesures.size()));
        java.time.LocalDateTime dateDerniere = date(mesures.get(mesures.size() - 1));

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
                long m = Math.round(mesuresRestantes * ecart);
                // horizon : 6 h pour un capteur toutes les 5 minutes, 12 mesures pour des analyses espacées
                if (mesuresRestantes > 0 && m <= Math.max(HORIZON_MINUTES, 12 * ecart) && m < Integer.MAX_VALUE) {
                    minutes = (int) Math.max(1, m);
                } else {
                    cible = null;
                }
            }
        }
        return new Prevision(parametre, a, b, r2, derniere, cible, minutes, horsSeuil, taille, ecart, dateDerniere);
    }

    /**
     * Écart typique (médiane, en minutes) entre deux mesures consécutives, lu dans leurs dates :
     * 5 minutes pour le capteur simulé, environ un mois pour des analyses de laboratoire.
     */
    static double ecartMoyen(List<MesureEau> mesures) {
        List<Long> ecarts = new java.util.ArrayList<Long>();
        for (int i = 1; i < mesures.size(); i++) {
            java.time.LocalDateTime a = date(mesures.get(i - 1)), b = date(mesures.get(i));
            if (a != null && b != null) {
                long e = java.time.temporal.ChronoUnit.MINUTES.between(a, b);
                if (e > 0) {
                    ecarts.add(e);
                }
            }
        }
        if (ecarts.isEmpty()) {
            return MINUTES_ENTRE_MESURES;
        }
        java.util.Collections.sort(ecarts);
        return ecarts.get(ecarts.size() / 2);
    }

    private static java.time.LocalDateTime date(MesureEau m) {
        try {
            return java.time.LocalDateTime.parse(m.getDate(), MesureEau.FORMAT_DATE);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
