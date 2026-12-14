package Models;

public class PollutionOrganique extends IncidentPollution {
    private double niveauTurbidite;

    public PollutionOrganique() {
        super();
    }

    public PollutionOrganique(int id, String date, ZoneSurveillance zone, int gravite, StatutIncident statut,
                              String description, String sourcePresumee, double niveauTurbidite) {
        super(id, date, zone, gravite, statut, description, sourcePresumee);
        this.niveauTurbidite = niveauTurbidite;
    }

    @Override
    public int calculerPriorite() {
        int bonusTurbidite = (niveauTurbidite >= 5.0) ? 15 : 5;
        return getGravite() * 15 + bonusTurbidite;
    }

    @Override
    public String genererConseil() {
        return "Verifier les rejets agricoles ou domestiques autour de " + getNomZone()
                + " (turbidite: " + niveauTurbidite + " NTU) et renforcer la filtration.";
    }

    public double getNiveauTurbidite() {
        return niveauTurbidite;
    }

    public void setNiveauTurbidite(double niveauTurbidite) {
        this.niveauTurbidite = niveauTurbidite;
    }
}