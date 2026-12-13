package Models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Mesure de qualité de l'eau relevée dans une zone de surveillance.
 * Les valeurs sont contrôlées (bornes plausibles) pour éviter les saisies erronées.
 * La date est stockée sous forme de texte « aaaa-MM-jj HH:mm » pour faciliter
 * la recherche par période (ex. : "2026-12").
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class MesureEau {
    public static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Bornes physiquement plausibles (contrôle de saisie, pas des seuils d'alerte).
    public static final double PH_MIN = 0, PH_MAX = 14;
    public static final double TEMPERATURE_MIN = -5, TEMPERATURE_MAX = 50;
    public static final double TURBIDITE_MIN = 0, TURBIDITE_MAX = 1000;
    public static final double CONDUCTIVITE_MIN = 0, CONDUCTIVITE_MAX = 100000;

    private int id;
    private String date;
    private ZoneSurveillance zone;
    private double ph;
    private double temperature;   // °C
    private double turbidite;     // NTU
    private double conductivite;  // µS/cm
    private boolean simulee;

    public MesureEau() {
        this.date = maintenant();
    }

    /** Constructeur utilisé par la persistance (mesure saisie manuellement par défaut). */
    public MesureEau(int id, String date, ZoneSurveillance zone,
                     double ph, double temperature, double turbidite, double conductivite) {
        this(id, date, zone, ph, temperature, turbidite, conductivite, false);
    }

    public MesureEau(int id, String date, ZoneSurveillance zone,
                     double ph, double temperature, double turbidite, double conductivite,
                     boolean simulee) {
        this.id = id;
        this.date = (date == null || date.trim().isEmpty()) ? maintenant() : date.trim();
        setPh(ph);
        setTemperature(temperature);
        setTurbidite(turbidite);
        setConductivite(conductivite);
        this.simulee = simulee;
        setZone(zone);
    }

    /** Date et heure actuelles au format utilisé par l'application. */
    public static String maintenant() {
        return LocalDateTime.now().format(FORMAT_DATE);
    }

    private static void verifierBornes(String nom, double valeur, double min, double max) {
        if (Double.isNaN(valeur) || valeur < min || valeur > max) {
            throw new IllegalArgumentException(
                    nom + " invalide : doit être compris(e) entre " + format(min) + " et " + format(max) + ".");
        }
    }

    private static String format(double v) {
        return String.format(Locale.US, "%.2f", v).replaceAll("\\.?0+$", "");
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

    public void setDate(String date) {
        if (date == null || date.trim().isEmpty()) {
            throw new IllegalArgumentException("La date de la mesure est obligatoire.");
        }
        this.date = date.trim();
    }

    public ZoneSurveillance getZone() {
        return zone;
    }

    /** Rattache la mesure à une zone (et l'ajoute à la liste de la zone). */
    public void setZone(ZoneSurveillance zone) {
        if (this.zone != null && this.zone != zone) {
            this.zone.retirerMesure(this);
        }
        this.zone = zone;
        if (zone != null) {
            zone.ajouterMesure(this);
        }
    }

    public double getPh() {
        return ph;
    }

    public void setPh(double ph) {
        verifierBornes("pH", ph, PH_MIN, PH_MAX);
        this.ph = ph;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        verifierBornes("Température", temperature, TEMPERATURE_MIN, TEMPERATURE_MAX);
        this.temperature = temperature;
    }

    public double getTurbidite() {
        return turbidite;
    }

    public void setTurbidite(double turbidite) {
        verifierBornes("Turbidité", turbidite, TURBIDITE_MIN, TURBIDITE_MAX);
        this.turbidite = turbidite;
    }

    public double getConductivite() {
        return conductivite;
    }

    public void setConductivite(double conductivite) {
        verifierBornes("Conductivité", conductivite, CONDUCTIVITE_MIN, CONDUCTIVITE_MAX);
        this.conductivite = conductivite;
    }

    public boolean isSimulee() {
        return simulee;
    }

    public void setSimulee(boolean simulee) {
        this.simulee = simulee;
    }

    /** Libellé de l'origine de la mesure, utilisé dans le tableau JavaFX. */
    public String getSource() {
        return simulee ? "Simulée" : "Manuelle";
    }

    @Override
    public String toString() {
        String nomZone = (zone != null) ? zone.getNom() : "Sans zone";
        return "[" + date + "] " + nomZone
                + " | pH " + format(ph)
                + " | T " + format(temperature) + " °C"
                + " | Turbidité " + format(turbidite) + " NTU"
                + " | Conductivité " + format(conductivite) + " µS/cm"
                + (simulee ? " (simulée)" : "");
    }
}
