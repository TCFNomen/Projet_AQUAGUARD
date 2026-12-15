package Models;

import java.util.Random;

/**
 * Générateur de mesures fictives (acteur secondaire « Générateur de données fictives »).
 * Produit le plus souvent des valeurs normales et, de temps en temps, une valeur
 * anormale afin de pouvoir démontrer le déclenchement des alertes.
 * Les valeurs sont purement pédagogiques.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class GenerateurMesures {
    private Random aleatoire;
    private double probabiliteAnomalie;

    public GenerateurMesures() {
        this(new Random(), 0.3);
    }

    /**
     * @param aleatoire           source de hasard (permet des tests reproductibles)
     * @param probabiliteAnomalie probabilité (0 à 1) qu'une mesure contienne une anomalie
     */
    public GenerateurMesures(Random aleatoire, double probabiliteAnomalie) {
        this.aleatoire = (aleatoire != null) ? aleatoire : new Random();
        setProbabiliteAnomalie(probabiliteAnomalie);
    }

    public double getProbabiliteAnomalie() {
        return probabiliteAnomalie;
    }

    public void setProbabiliteAnomalie(double probabiliteAnomalie) {
        if (probabiliteAnomalie < 0 || probabiliteAnomalie > 1) {
            throw new IllegalArgumentException("La probabilité d'anomalie doit être comprise entre 0 et 1.");
        }
        this.probabiliteAnomalie = probabiliteAnomalie;
    }

    /** Génère une mesure fictive pour la zone donnée (l'identifiant est attribué par le service). */
    public MesureEau genererMesure(ZoneSurveillance zone) {
        double ph = arrondir(entre(6.5, 8.5));
        double temperature = arrondir(entre(14, 26));
        double turbidite = arrondir(entre(0.5, 5));
        double conductivite = Math.round(entre(400, 1500));

        if (aleatoire.nextDouble() < probabiliteAnomalie) {
            switch (aleatoire.nextInt(3)) {
                case 0:
                    ph = arrondir(aleatoire.nextBoolean() ? entre(4.5, 6.0) : entre(9.0, 10.5));
                    break;
                case 1:
                    turbidite = arrondir(entre(30, 80));
                    break;
                default:
                    conductivite = Math.round(entre(3000, 6000));
                    break;
            }
        }

        return new MesureEau(0, MesureEau.maintenant(), zone, ph, temperature, turbidite, conductivite, true);
    }

    /**
     * Mesure suivante d'un capteur qui dérive lentement (scénario « pollution progressive ») :
     * chaque valeur reste proche de la précédente, et le paramètre choisi avance de « derive » par mesure.
     * Les valeurs restent dans les bornes plausibles de chaque paramètre.
     */
    public MesureEau genererMesureEnDerive(ZoneSurveillance zone, MesureEau precedente, Parametre enDerive, double derive) {
        MesureEau base = (precedente != null) ? precedente : genererMesureNormale(zone);
        double ph = suivante(Parametre.PH, base.getPh(), enDerive, derive, 0.06);
        double temperature = suivante(Parametre.TEMPERATURE, base.getTemperature(), enDerive, derive, 0.3);
        double turbidite = suivante(Parametre.TURBIDITE, base.getTurbidite(), enDerive, derive, 0.5);
        double conductivite = Math.round(suivante(Parametre.CONDUCTIVITE, base.getConductivite(), enDerive, derive, 20));
        return new MesureEau(0, MesureEau.maintenant(), zone, ph, temperature, turbidite, conductivite, true);
    }

    private MesureEau genererMesureNormale(ZoneSurveillance zone) {
        return new MesureEau(0, MesureEau.maintenant(), zone, arrondir(entre(7.0, 7.6)), arrondir(entre(18, 22)),
                arrondir(entre(1, 4)), Math.round(entre(700, 1100)), true);
    }

    private double suivante(Parametre p, double valeur, Parametre enDerive, double derive, double bruit) {
        double v = valeur + (p == enDerive ? derive : 0) + (aleatoire.nextDouble() - 0.5) * 2 * bruit;
        v = Math.max(p.getBornePlausibleMin(), Math.min(p.getBornePlausibleMax(), v));
        return arrondir(v);
    }

    private double entre(double min, double max) {
        return min + (max - min) * aleatoire.nextDouble();
    }

    private static double arrondir(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
