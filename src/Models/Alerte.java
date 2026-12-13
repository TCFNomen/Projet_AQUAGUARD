package Models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Alerte {
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private int id;
    private String date;
    private ZoneSurveillance zone;
    private Parametre parametre;
    private double valeurObservee;
    private NiveauAlerte niveau;
    private EtatAlerte etat;

    // Constructeur 1 : nouvelle alerte, créée par verifierAnomalie()
    // L'id vaut 0 : c'est AlerteService qui l'attribue à l'enregistrement.
    public Alerte(ZoneSurveillance zone, Parametre parametre, double valeurObservee, NiveauAlerte niveau) {
        this.id = 0;
        this.date = LocalDateTime.now().format(FORMAT_DATE);
        this.zone = zone;
        this.parametre = parametre;
        this.valeurObservee = valeurObservee;
        this.niveau = niveau;
        this.etat = EtatAlerte.OUVERTE;
    }

    // Constructeur 2 : alerte relue depuis un fichier (utilisé par PersistanceService)
    public Alerte(int id, String date, ZoneSurveillance zone, Parametre parametre,
                  double valeurObservee, NiveauAlerte niveau, EtatAlerte etat) {
        this.id = id;
        this.date = date;
        this.zone = zone;
        this.parametre = parametre;
        this.valeurObservee = valeurObservee;
        this.niveau = niveau;
        this.etat = etat;
    }

    public void valider() {
        if (etat != EtatAlerte.OUVERTE) {
            throw new IllegalStateException("Cette alerte a déjà été traitée.");
        }
        etat = EtatAlerte.VERIFIEE;
    }

    public void ignorer() {
        if (etat != EtatAlerte.OUVERTE) {
            throw new IllegalStateException("Cette alerte a déjà été traitée.");
        }
        etat = EtatAlerte.IGNOREE;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDate() {
        return date;
    }

    public ZoneSurveillance getZone() {
        return zone;
    }

    public Parametre getParametre() {
        return parametre;
    }

    public double getValeurObservee() {
        return valeurObservee;
    }

    public NiveauAlerte getNiveau() {
        return niveau;
    }

    public EtatAlerte getEtat() {
        return etat;
    }

    @Override
    public String toString() {
        String nomZone = (zone != null) ? zone.getNom() : "?";
        return "[" + date + "] " + nomZone + " - " + parametre.getLibelle()
                + " = " + valeurObservee + " (" + niveau + ", " + etat + ")";
    }
}