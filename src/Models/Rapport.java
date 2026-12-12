package Models;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;

public class Rapport implements Exportable {
    private int id;
    private String titre;
    private String dateGeneration;
    private String periode;
    private String zone;
    private String auteur;
    private int nbMesures;
    private int nbAlertes;
    private int nbIncidents;
    private int nbInterventions;
    private String contenu;

    public Rapport() {
    }

    public Rapport(int id, String titre, String dateGeneration, String periode, String zone,
                   String auteur, int nbMesures, int nbAlertes, int nbIncidents,
                   int nbInterventions, String contenu) {
        this.id = id;
        this.titre = titre;
        this.dateGeneration = dateGeneration;
        this.periode = periode;
        this.zone = zone;
        this.auteur = auteur;
        this.nbMesures = nbMesures;
        this.nbAlertes = nbAlertes;
        this.nbIncidents = nbIncidents;
        this.nbInterventions = nbInterventions;
        this.contenu = contenu;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDateGeneration() {
        return dateGeneration;
    }

    public void setDateGeneration(String dateGeneration) {
        this.dateGeneration = dateGeneration;
    }

    public String getPeriode() {
        return periode;
    }

    public void setPeriode(String periode) {
        this.periode = periode;
    }

    public String getZone() {
        return zone;
    }

    public void setZone(String zone) {
        this.zone = zone;
    }

    public String getAuteur() {
        return auteur;
    }

    public void setAuteur(String auteur) {
        this.auteur = auteur;
    }

    public int getNbMesures() {
        return nbMesures;
    }

    public void setNbMesures(int nbMesures) {
        this.nbMesures = nbMesures;
    }

    public int getNbAlertes() {
        return nbAlertes;
    }

    public void setNbAlertes(int nbAlertes) {
        this.nbAlertes = nbAlertes;
    }

    public int getNbIncidents() {
        return nbIncidents;
    }

    public void setNbIncidents(int nbIncidents) {
        this.nbIncidents = nbIncidents;
    }

    public int getNbInterventions() {
        return nbInterventions;
    }

    public void setNbInterventions(int nbInterventions) {
        this.nbInterventions = nbInterventions;
    }

    public String getContenu() {
        return contenu;
    }

    public void setContenu(String contenu) {
        this.contenu = contenu;
    }

    public String genererContenuTexte() {
        return "=== RAPPORT AQUAGUARD ===\n"
                + "ID : " + id + "\n"
                + "Titre : " + titre + "\n"
                + "Date de génération : " + dateGeneration + "\n"
                + "Période : " + periode + "\n"
                + "Zone : " + zone + "\n"
                + "Auteur : " + auteur + "\n"
                + "-------------------------\n"
                + "Mesures : " + nbMesures + "\n"
                + "Alertes : " + nbAlertes + "\n"
                + "Incidents : " + nbIncidents + "\n"
                + "Interventions : " + nbInterventions + "\n"
                + "-------------------------\n"
                + contenu + "\n";
    }

    @Override
    public void exporterRapport(String chemin) {
        if (chemin == null || chemin.trim().isEmpty()) {
            return;
        }
        try {
            BufferedWriter bw = new BufferedWriter(new FileWriter(chemin));
            bw.write(genererContenuTexte());
            bw.close();
        } catch (IOException e) {
            System.out.println("Erreur export : " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "[" + dateGeneration + "] " + titre + " (" + zone + ")";
    }
}