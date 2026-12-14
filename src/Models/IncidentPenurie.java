package Models;

public class IncidentPenurie extends Incident {
    private double baisseDebitPourcentage;

    public IncidentPenurie() {
        super();
    }

    public IncidentPenurie(int id, String date, ZoneSurveillance zone, int gravite, StatutIncident statut,
                           String description, double baisseDebitPourcentage) {
        super(id, date, zone, gravite, statut, description);
        this.baisseDebitPourcentage = baisseDebitPourcentage;
    }

    @Override
    public int calculerPriorite() {
        int bonusDebit = (baisseDebitPourcentage >= 40.0) ? 20 : 10;
        return getGravite() * 15 + bonusDebit;
    }

    @Override
    public String genererConseil() {
        return "Activer la distribution alternative ou le secours en eau pour " + getNomZone()
                + " (baisse de debit estimee: " + baisseDebitPourcentage + "%).";
    }

    public double getBaisseDebitPourcentage() {
        return baisseDebitPourcentage;
    }

    public void setBaisseDebitPourcentage(double baisseDebitPourcentage) {
        this.baisseDebitPourcentage = baisseDebitPourcentage;
    }
}