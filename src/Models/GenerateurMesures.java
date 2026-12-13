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
                    turbidite = arrondir(entre(20, 80));
                    break;
                default:
                    conductivite = Math.round(entre(3000, 6000));
                    break;
            }
        }

        return new MesureEau(0, MesureEau.maintenant(), zone, ph, temperature, turbidite, conductivite, true);
    }

    private double entre(double min, double max) {
        return min + (max - min) * aleatoire.nextDouble();
    }

    private static double arrondir(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
