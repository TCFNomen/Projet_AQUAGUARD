package Models;

public abstract class Incident {
    private int id;
    private String date;
    private ZoneSurveillance zone;   // association avec la zone surveillée (diagramme de classes)
    private int gravite;
    private StatutIncident statut;
    private String description;

    public Incident() {
        this.statut = StatutIncident.NOUVEAU;
    }

    public Incident(int id, String date, ZoneSurveillance zone, int gravite, StatutIncident statut, String description) {
        this.id = id;
        this.date = date;
        this.zone = zone;
        this.gravite = gravite;
        this.statut = (statut != null) ? statut : StatutIncident.NOUVEAU;
        this.description = description;
    }

    public abstract int calculerPriorite();

    public abstract String genererConseil();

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
        this.date = date;
    }

    public ZoneSurveillance getZone() {
        return zone;
    }

    public void setZone(ZoneSurveillance zone) {
        this.zone = zone;
    }

    /** Nom de la zone (ou « zone non précisée »), pour les messages. */
    public String getNomZone() {
        return (zone != null) ? zone.getNom() : "zone non précisée";
    }

    public int getGravite() {
        return gravite;
    }

    public void setGravite(int gravite) {
        this.gravite = gravite;
    }

    public StatutIncident getStatut() {
        return statut;
    }

    public void setStatut(StatutIncident statut) {
        this.statut = statut;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTypeIncident() {
        return getClass().getSimpleName();
    }

    @Override
    public String toString() {
        return "[" + date + "] #" + id + " (" + getTypeIncident() + ") - Zone: " + getNomZone()
                + " | Gravite: " + gravite + " | Priorite: " + calculerPriorite()
                + " | Statut: " + statut;
    }
}