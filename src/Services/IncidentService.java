package Services;

import java.util.ArrayList;
import java.util.List;
import Models.Incident;
import Models.StatutIncident;

public class IncidentService {
    private final List<Incident> incidents = new ArrayList<>();
    private int prochainId = 1;

    public ArrayList<Incident> getIncidents() {
        return new ArrayList<>(incidents);
    }

    public void ajouterIncident(Incident incident) {
        if (incident == null) {
            return;
        }
        if (incident.getId() <= 0) {
            incident.setId(prochainId++);
        } else if (incident.getId() >= prochainId) {
            prochainId = incident.getId() + 1;
        }
        incidents.add(incident);
    }

    public void modifierStatut(int idIncident, StatutIncident nouveauStatut) {
        if (nouveauStatut == null) {
            return;
        }
        for (Incident inc : incidents) {
            if (inc.getId() == idIncident) {
                inc.setStatut(nouveauStatut);
                break;
            }
        }
    }

    public void qualifierIncident(int idIncident, int nouvelleGravite, String nouvelleDescription) {
        for (Incident inc : incidents) {
            if (inc.getId() == idIncident) {
                inc.setGravite(nouvelleGravite);
                if (nouvelleDescription != null && !nouvelleDescription.isBlank()) {
                    inc.setDescription(nouvelleDescription);
                }
                break;
            }
        }
    }
}