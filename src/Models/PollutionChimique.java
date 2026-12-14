package Models;

public class PollutionChimique extends IncidentPollution {
    private String substanceIdentifiee;

    public PollutionChimique() {
        super();
    }

    public PollutionChimique(int id, String date, ZoneSurveillance zone, int gravite, StatutIncident statut,
                             String description, String sourcePresumee, String substanceIdentifiee) {
        super(id, date, zone, gravite, statut, description, sourcePresumee);
        this.substanceIdentifiee = substanceIdentifiee;
    }

    @Override
    public int calculerPriorite() {
        return getGravite() * 20 + 25;
    }

    @Override
    public String genererConseil() {
        String substance = (substanceIdentifiee != null && !substanceIdentifiee.trim().isEmpty())
                ? substanceIdentifiee : "substance inconnue";
        return "Isoler immediatement la zone " + getNomZone()
                + ", stopper les captages et lancer une analyse toxicologique (" + substance + ").";
    }

    public String getSubstanceIdentifiee() {
        return substanceIdentifiee;
    }

    public void setSubstanceIdentifiee(String substanceIdentifiee) {
        this.substanceIdentifiee = substanceIdentifiee;
    }
}