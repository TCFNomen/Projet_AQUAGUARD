package Services;
import Models.*;
import java.time.LocalDate;
import java.util.ArrayList;


public class RapportService {
    private ArrayList<Rapport> rapports;
    private PersistanceService persistanceService;
    private UtilisateurService utilisateurService;
    private ZoneService zoneService;
    private AlerteService alerteService;
    private IncidentService incidentService;
    private InterventionService interventionService;
    private int compteurId;

    public RapportService(PersistanceService persistanceService,
                          UtilisateurService utilisateurService,
                          ZoneService zoneService,
                          AlerteService alerteService,
                          IncidentService incidentService,
                          InterventionService interventionService) {
        this.persistanceService = persistanceService;
        this.utilisateurService = utilisateurService;
        this.zoneService = zoneService;
        this.alerteService = alerteService;
        this.incidentService = incidentService;
        this.interventionService = interventionService;
        this.rapports = persistanceService.chargerRapports();
        this.compteurId = 1;

        for (Rapport r : rapports) {
            if (r.getId() >= compteurId) {
                compteurId = r.getId() + 1;
            }
        }
    }

    public int genererId() {
        return compteurId++;
    }

    public ArrayList<Rapport> getRapports() {
        return rapports;
    }

    public int getNombreZonesSuivies() {
        return zoneService.getZones().size();
    }

    public ArrayList<String> getNomsZones() {
        ArrayList<String> noms = new ArrayList<>();
        for (ZoneSurveillance z : zoneService.getZones()) {
            noms.add(z.getNom());
        }
        return noms;
    }

    public int compterAlertesOuvertes() {
        int nb = 0;
        for (Alerte a : alerteService.getAlertes()) {
            if (a.getEtat() == EtatAlerte.OUVERTE) {
                nb++;
            }
        }
        return nb;
    }

    public ArrayList<Incident> getIncidentsEnCours() {
        ArrayList<Incident> liste = new ArrayList<>();
        for (Incident inc : incidentService.getIncidents()) {
            if (inc.getStatut() == StatutIncident.NOUVEAU || inc.getStatut() == StatutIncident.EN_COURS) {
                liste.add(inc);
            }
        }
        return liste;
    }

    /** Toutes les mesures, de la plus récente à la plus ancienne (toutes zones confondues). */
    public ArrayList<MesureEau> getDernieresMesures() {
        ArrayList<MesureEau> resultat = new ArrayList<>(zoneService.getMesures());
        // Tri par date puis par numéro : la liste n'est pas dans l'ordre du temps quand il y a plusieurs zones
        resultat.sort((a, b) -> {
            int c = b.getDate().compareTo(a.getDate());
            return c != 0 ? c : Integer.compare(b.getId(), a.getId());
        });
        return resultat;
    }

    // Accès aux services, pour le tableau de bord
    public ZoneService getZoneService() {
        return zoneService;
    }

    public AlerteService getAlerteService() {
        return alerteService;
    }

    public InterventionService getInterventionService() {
        return interventionService;
    }

    public ArrayList<MesureEau> filtrerMesures(String zone, String periode) {
        ArrayList<MesureEau> resultat = new ArrayList<>();
        for (MesureEau m : zoneService.getMesures()) {
            String nomZone = (m.getZone() != null) ? m.getZone().getNom() : "";
            boolean okZone = zone.equals("Toutes") || nomZone.equalsIgnoreCase(zone);
            boolean okPeriode = periode.isEmpty() || m.getDate().contains(periode);
            if (okZone && okPeriode) {
                resultat.add(m);
            }
        }
        return resultat;
    }

    public ArrayList<Incident> filtrerIncidents(String zone, String periode, String categorie, String statut) {
        ArrayList<Incident> resultat = new ArrayList<>();
        for (Incident inc : incidentService.getIncidents()) {
            String nomZone = (inc.getZone() != null) ? inc.getZone().getNom() : "";
            String typeInc = inc.getClass().getSimpleName();
            boolean okZone = zone.equals("Toutes") || nomZone.equalsIgnoreCase(zone);
            boolean okPeriode = periode.isEmpty() || inc.getDate().contains(periode);
            boolean okCat = categorie.equals("Toutes") || typeInc.equalsIgnoreCase(categorie);
            boolean okStatut = statut.equals("Tous") || inc.getStatut().name().equalsIgnoreCase(statut);
            if (okZone && okPeriode && okCat && okStatut) {
                resultat.add(inc);
            }
        }
        return resultat;
    }

    public ArrayList<Alerte> filtrerAlertes(String zone, String periode) {
        ArrayList<Alerte> resultat = new ArrayList<>();
        for (Alerte a : alerteService.getAlertes()) {
            String nomZone = (a.getZone() != null) ? a.getZone().getNom() : "";
            boolean okZone = zone.equals("Toutes") || nomZone.equalsIgnoreCase(zone);
            boolean okPeriode = periode.isEmpty() || a.getDate().contains(periode);
            if (okZone && okPeriode) {
                resultat.add(a);
            }
        }
        return resultat;
    }

    public ArrayList<Intervention> filtrerInterventions(String zone, String periode) {
        ArrayList<Intervention> resultat = new ArrayList<>();
        for (Intervention itv : interventionService.getInterventions()) {
            String nomZone = (itv.getIncident() != null && itv.getIncident().getZone() != null)
                    ? itv.getIncident().getZone().getNom() : "";
            boolean okZone = zone.equals("Toutes") || nomZone.equalsIgnoreCase(zone);
            boolean okPeriode = periode.isEmpty() || itv.getDate().contains(periode);
            if (okZone && okPeriode) {
                resultat.add(itv);
            }
        }
        return resultat;
    }

    public Rapport genererRapport(String titre, String periode, String zone, Utilisateur auteur,
                                  ArrayList<MesureEau> mesuresFiltrees,
                                  ArrayList<Incident> incidentsFiltres) {
        String dateJour = LocalDate.now().toString();
        String nomAuteur = (auteur != null) ? auteur.getNom() + " (" + auteur.getRole() + ")" : "Système";
        String periodeTexte = periode.isEmpty() ? "Toutes périodes" : periode;

        ArrayList<Alerte> alertesFiltrees = filtrerAlertes(zone, periode);
        ArrayList<Intervention> interventionsFiltrees = filtrerInterventions(zone, periode);

        String details = "MESURES :\n";
        for (MesureEau m : mesuresFiltrees) {
            details = details + "- " + m.toString() + "\n";
        }

        details = details + "\nINCIDENTS :\n";
        for (Incident inc : incidentsFiltres) {
            details = details + "- " + inc.toString()
                    + " | Priorité : " + inc.calculerPriorite()
                    + " | Conseil : " + inc.genererConseil() + "\n";
        }

        details = details + "\nINTERVENTIONS :\n";
        for (Intervention itv : interventionsFiltrees) {
            details = details + "- " + itv.toString() + "\n";
        }

        Rapport r = new Rapport(
                genererId(),
                titre,
                dateJour,
                periodeTexte,
                zone,
                nomAuteur,
                mesuresFiltrees.size(),
                alertesFiltrees.size(),
                incidentsFiltres.size(),
                interventionsFiltrees.size(),
                details
        );

        rapports.add(r);
        persistanceService.sauvegarderRapports(rapports);
        return r;
    }

    public void exporterDocument(Exportable document, String chemin) {
        if (document != null) {
            document.exporterRapport(chemin);
        }
    }

    public void sauvegarderToutesLesDonnees() {
        persistanceService.sauvegarderTout(
                utilisateurService,
                zoneService,
                alerteService,
                incidentService,
                interventionService,
                rapports
        );
    }
}