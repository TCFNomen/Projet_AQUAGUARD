package Services;

import Models.EquipeIntervention;
import Models.Incident;
import Models.Intervention;
import Models.StatutIntervention;
import java.time.LocalDate;
import java.util.ArrayList;

public class InterventionService {
    private ArrayList<Intervention> interventions;
    private ArrayList<EquipeIntervention> equipes;
    private int compteurId;

    public InterventionService() {
        this.interventions = new ArrayList<Intervention>();
        this.equipes = new ArrayList<EquipeIntervention>();
        this.compteurId = 1;
        initialiserEquipes();
    }

    private void initialiserEquipes() {
        this.equipes.add(new EquipeIntervention(1, "Équipe Alpha", "Pollution Chimique", true));
        this.equipes.add(new EquipeIntervention(2, "Équipe Bêta", "Pollution Organique", true));
        this.equipes.add(new EquipeIntervention(3, "Équipe Gamma", "Urgence & Pénurie", true));
    }

    public ArrayList<Intervention> getInterventions() {
        return this.interventions;
    }

    public ArrayList<EquipeIntervention> getEquipes() {
        return this.equipes;
    }

    /** Vrai si l'incident a déjà une intervention planifiée ou en cours (pas de doublon). */
    public boolean aUneInterventionActive(Incident incident) {
        for (Intervention itv : this.interventions) {
            if (itv.getIncident() == incident
                    && (itv.getStatut() == StatutIntervention.PLANIFIEE || itv.getStatut() == StatutIntervention.EN_COURS)) {
                return true;
            }
        }
        return false;
    }

    public boolean creerIntervention(Incident incident, EquipeIntervention equipe, String priorite) {
        if (incident == null || equipe == null || aUneInterventionActive(incident)) {
            return false;
        }
        String dateAujourdhui = LocalDate.now().toString();
        Intervention nouvelle = new Intervention(
                this.compteurId,
                dateAujourdhui,
                incident,
                equipe,
                priorite,
                StatutIntervention.PLANIFIEE,
                ""
        );
        this.compteurId++;
        this.interventions.add(nouvelle);
        return true;
    }

    /** Ajoute une intervention relue depuis le fichier (le prochain identifiant reste unique). */
    public void ajouterInterventionChargee(Intervention intervention) {
        if (intervention == null) {
            return;
        }
        this.interventions.add(intervention);
        if (intervention.getId() >= this.compteurId) {
            this.compteurId = intervention.getId() + 1;
        }
    }

    public boolean mettreAJourMission(Intervention intervention, StatutIntervention nouveauStatut, String compteRendu) {
        if (intervention == null || nouveauStatut == null) {
            return false;
        }
        intervention.setStatut(nouveauStatut);
        intervention.setCompteRendu(compteRendu);
        return true;
    }

    public ArrayList<Intervention> rechercherMissionsParEquipe(EquipeIntervention equipe) {
        ArrayList<Intervention> resultat = new ArrayList<Intervention>();
        if (equipe == null) {
            return resultat;
        }
        for (int i = 0; i < this.interventions.size(); i++) {
            Intervention inter = this.interventions.get(i);
            if (inter.getEquipe() != null && inter.getEquipe().getNom().equals(equipe.getNom())) {
                resultat.add(inter);
            }
        }
        return resultat;
    }
}