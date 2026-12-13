package Models;

import Models.StatutIntervention;

public class Intervention {
    private int id;
    private String date;
    private Incident incident;
    private EquipeIntervention equipe;
    private String priorite;
    private StatutIntervention statut;
    private String compteRendu;

    public Intervention() {
    }

    public Intervention(int id, String date, Incident incident, EquipeIntervention equipe,
                        String priorite, StatutIntervention statut, String compteRendu) {
        this.id = id;
        this.date = date;
        this.incident = incident;
        this.equipe = equipe;
        this.priorite = priorite;
        this.statut = statut;
        if (compteRendu != null) {
            this.compteRendu = compteRendu;
        } else {
            this.compteRendu = "";
        }
    }

    public int getId() {
        return this.id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDate() {
        return this.date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public Incident getIncident() {
        return this.incident;
    }

    public void setIncident(Incident incident) {
        this.incident = incident;
    }

    public EquipeIntervention getEquipe() {
        return this.equipe;
    }

    public void setEquipe(EquipeIntervention equipe) {
        this.equipe = equipe;
    }

    public String getPriorite() {
        return this.priorite;
    }

    public void setPriorite(String priorite) {
        this.priorite = priorite;
    }

    public StatutIntervention getStatut() {
        return this.statut;
    }

    public void setStatut(StatutIntervention statut) {
        this.statut = statut;
    }

    public String getCompteRendu() {
        return this.compteRendu;
    }

    public void setCompteRendu(String compteRendu) {
        this.compteRendu = compteRendu;
    }

    @Override
    public String toString() {
        String nomEquipe = "Non affectée";
        if (this.equipe != null) {
            nomEquipe = this.equipe.getNom();
        }
        String idIncident = "N/A";
        if (this.incident != null) {
            idIncident = "#" + this.incident.getId();
        }
        return "[" + this.date + "] Intervention #" + this.id + " | Incident " + idIncident + " | Équipe: " + nomEquipe + " | " + this.statut;
    }
}