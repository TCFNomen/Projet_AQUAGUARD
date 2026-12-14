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

        // Attribue un nouvel identifiant si l'ID est invalide ou déjà utilisé.
        if (incident.getId() <= 0 || trouverIncident(incident.getId()) != null) {
            while (trouverIncident(prochainId) != null) {
                prochainId++;
            }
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

        Incident incident = trouverIncident(idIncident);
        if (incident != null) {
            incident.setStatut(nouveauStatut);
        }
    }

    public void qualifierIncident(
            int idIncident,
            int nouvelleGravite,
            String nouvelleDescription) {

        Incident incident = trouverIncident(idIncident);
        if (incident == null) {
            return;
        }

        incident.setGravite(nouvelleGravite);

        if (nouvelleDescription != null && !nouvelleDescription.trim().isEmpty()) {
            incident.setDescription(nouvelleDescription);
        }
    }

    private Incident trouverIncident(int idIncident) {
        for (Incident incident : incidents) {
            if (incident.getId() == idIncident) {
                return incident;
            }
        }
        return null;
    }
}