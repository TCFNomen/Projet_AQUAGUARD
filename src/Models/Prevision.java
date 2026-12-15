package Models;

/**
 * Résultat d'une prévision : la droite de tendance y = a + b·x calculée sur les dernières mesures
 * d'un paramètre, sa fiabilité (r²) et, s'il y en a un, le seuil qu'elle franchira bientôt.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class Prevision {
    /** Niveau d'urgence de la prévision. */
    public enum Niveau { NORMAL, AVERTISSEMENT, ALERTE }

    private final Parametre parametre;
    private final double ordonnee;        // a
    private final double pente;           // b, par mesure
    private final double r2;              // fiabilité, de 0 à 1
    private final double derniereValeur;
    private final Double seuilFranchi;    // null : aucun franchissement prévu
    private final Integer minutesAvantFranchissement;
    private final boolean dejaHorsSeuil;
    private final int nombreMesures;
    private double minutesParMesure = 5;                 // écart moyen entre deux mesures
    private java.time.LocalDateTime dateDerniere;        // date de la dernière mesure (null : inconnue)

    /** Prévision sur des mesures espacées de minutesParMesure minutes, la dernière datée dateDerniere. */
    public Prevision(Parametre parametre, double ordonnee, double pente, double r2, double derniereValeur,
                     Double seuilFranchi, Integer minutesAvantFranchissement, boolean dejaHorsSeuil, int nombreMesures,
                     double minutesParMesure, java.time.LocalDateTime dateDerniere) {
        this(parametre, ordonnee, pente, r2, derniereValeur, seuilFranchi, minutesAvantFranchissement, dejaHorsSeuil, nombreMesures);
        this.minutesParMesure = minutesParMesure;
        this.dateDerniere = dateDerniere;
    }

    public Prevision(Parametre parametre, double ordonnee, double pente, double r2, double derniereValeur,
                     Double seuilFranchi, Integer minutesAvantFranchissement, boolean dejaHorsSeuil, int nombreMesures) {
        this.parametre = parametre;
        this.ordonnee = ordonnee;
        this.pente = pente;
        this.r2 = r2;
        this.derniereValeur = derniereValeur;
        this.seuilFranchi = seuilFranchi;
        this.minutesAvantFranchissement = minutesAvantFranchissement;
        this.dejaHorsSeuil = dejaHorsSeuil;
        this.nombreMesures = nombreMesures;
    }

    public Parametre getParametre() { return parametre; }
    public double getOrdonnee() { return ordonnee; }
    public double getPente() { return pente; }
    public double getR2() { return r2; }
    public double getDerniereValeur() { return derniereValeur; }
    public Double getSeuilFranchi() { return seuilFranchi; }
    public Integer getMinutesAvantFranchissement() { return minutesAvantFranchissement; }
    public boolean isDejaHorsSeuil() { return dejaHorsSeuil; }
    public int getNombreMesures() { return nombreMesures; }
    public double getMinutesParMesure() { return minutesParMesure; }
    public java.time.LocalDateTime getDateDerniere() { return dateDerniere; }

    /** Vrai si la dernière mesure date de plus d'un jour : la prévision part de cette date, pas de maintenant. */
    public boolean isAncienne() {
        return dateDerniere != null && dateDerniere.isBefore(java.time.LocalDateTime.now().minusDays(1));
    }

    /** Valeur prévue par la droite pour la mesure d'indice x (0 = la plus ancienne utilisée). */
    public double valeurPrevue(double x) {
        return ordonnee + pente * x;
    }

    /** Fiabilité en mots : bonne (r² >= 0,7), moyenne (>= 0,4) ou faible. */
    public String fiabiliteTexte() {
        return r2 >= 0.7 ? "Bonne" : (r2 >= 0.4 ? "Moyenne" : "Faible");
    }

    public Niveau getNiveau() {
        if (dejaHorsSeuil) {
            return Niveau.ALERTE;
        }
        if (minutesAvantFranchissement == null) {
            return Niveau.NORMAL;
        }
        // alerte si le seuil est franchi dans les 6 prochaines mesures (30 minutes pour un capteur à 5 minutes)
        return minutesAvantFranchissement <= 6 * minutesParMesure ? Niveau.ALERTE : Niveau.AVERTISSEMENT;
    }
}
