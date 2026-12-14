package Models;

public abstract class IncidentPollution extends Incident {
    private String sourcePresumee;

    public IncidentPollution() {
        super();
    }

    public IncidentPollution(int id, String date, ZoneSurveillance zone, int gravite, StatutIncident statut,
                             String description, String sourcePresumee) {
        super(id, date, zone, gravite, statut, description);
        this.sourcePresumee = sourcePresumee;
    }

    public String getSourcePresumee() {
        return sourcePresumee;
    }

    public void setSourcePresumee(String sourcePresumee) {
        this.sourcePresumee = sourcePresumee;
    }
}