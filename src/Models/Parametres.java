package Models;

/**
 * Réglages de l'application (écran Paramètres), enregistrés dans data/parametres.properties.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class Parametres {

    /** Apparence de l'application. */
    public enum Theme {
        AUTOMATIQUE("Automatique (comme le système)"), CLAIR("Clair"), SOMBRE("Sombre");

        private final String libelle;

        Theme(String libelle) {
            this.libelle = libelle;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    /** Taille du texte de toute l'application. */
    public enum TailleTexte {
        NORMALE("Normale", 13), GRANDE("Grande", 15), TRES_GRANDE("Très grande", 17);

        private final String libelle;
        private final int pixels;

        TailleTexte(String libelle, int pixels) {
            this.libelle = libelle;
            this.pixels = pixels;
        }

        public int getPixels() {
            return pixels;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    public static final int MESURES_PREVISION_MIN = 6;
    public static final int MESURES_PREVISION_MAX = 30;

    private Theme theme = Theme.SOMBRE;
    private TailleTexte tailleTexte = TailleTexte.NORMALE;
    private boolean introAuDemarrage = true;
    private boolean animationsReduites = false;
    private int probabiliteAnomalie = 30;        // en %, pour les mesures simulées
    private int mesuresPrevision = 12;           // nombre de mesures utilisées pour la prévision
    private int intervalleDirectSecondes = 3;    // une mesure simulée toutes les N secondes en direct

    public Theme getTheme() {
        return theme;
    }

    public void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Choisissez un thème.");
        }
        this.theme = theme;
    }

    public TailleTexte getTailleTexte() {
        return tailleTexte;
    }

    public void setTailleTexte(TailleTexte tailleTexte) {
        if (tailleTexte == null) {
            throw new IllegalArgumentException("Choisissez une taille de texte.");
        }
        this.tailleTexte = tailleTexte;
    }

    public boolean isIntroAuDemarrage() {
        return introAuDemarrage;
    }

    public void setIntroAuDemarrage(boolean introAuDemarrage) {
        this.introAuDemarrage = introAuDemarrage;
    }

    public boolean isAnimationsReduites() {
        return animationsReduites;
    }

    public void setAnimationsReduites(boolean animationsReduites) {
        this.animationsReduites = animationsReduites;
    }

    public int getProbabiliteAnomalie() {
        return probabiliteAnomalie;
    }

    public void setProbabiliteAnomalie(int probabiliteAnomalie) {
        if (probabiliteAnomalie < 0 || probabiliteAnomalie > 100) {
            throw new IllegalArgumentException("La probabilité d'anomalie doit être comprise entre 0 et 100 %.");
        }
        this.probabiliteAnomalie = probabiliteAnomalie;
    }

    public int getMesuresPrevision() {
        return mesuresPrevision;
    }

    public void setMesuresPrevision(int mesuresPrevision) {
        if (mesuresPrevision < MESURES_PREVISION_MIN || mesuresPrevision > MESURES_PREVISION_MAX) {
            throw new IllegalArgumentException("La prévision utilise entre " + MESURES_PREVISION_MIN
                    + " et " + MESURES_PREVISION_MAX + " mesures.");
        }
        this.mesuresPrevision = mesuresPrevision;
    }

    public int getIntervalleDirectSecondes() {
        return intervalleDirectSecondes;
    }

    public void setIntervalleDirectSecondes(int intervalleDirectSecondes) {
        if (intervalleDirectSecondes < 1 || intervalleDirectSecondes > 60) {
            throw new IllegalArgumentException("L'intervalle du mode direct doit être compris entre 1 et 60 secondes.");
        }
        this.intervalleDirectSecondes = intervalleDirectSecondes;
    }
}
