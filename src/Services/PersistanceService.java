package Services;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import Models.Administrateur;
import Models.*;

public class PersistanceService {
    private String dossier;

    public PersistanceService() {
        this.dossier = "data";
        File rep = new File(dossier);
        if (!rep.exists()) {
            rep.mkdirs();
        }
    }

    public void sauvegarderLignes(String nomFichier, ArrayList<String> lignes) {
        try {
            BufferedWriter bw = new BufferedWriter(new FileWriter(dossier + "/" + nomFichier));
            for (String ligne : lignes) {
                bw.write(ligne);
                bw.newLine();
            }
            bw.close();
        } catch (IOException e) {
            System.out.println("Erreur sauvegarde : " + e.getMessage());
        }
    }

    public ArrayList<String> chargerLignes(String nomFichier) {
        ArrayList<String> lignes = new ArrayList<>();
        File fichier = new File(dossier + "/" + nomFichier);
        if (!fichier.exists()) {
            return lignes;
        }
        try {
            BufferedReader br = new BufferedReader(new FileReader(fichier));
            String ligne;
            while ((ligne = br.readLine()) != null) {
                if (!ligne.trim().isEmpty()) {
                    lignes.add(ligne);
                }
            }
            br.close();
        } catch (IOException e) {
            System.out.println("Erreur chargement : " + e.getMessage());
        }
        return lignes;
    }

    public void sauvegarderUtilisateurs(ArrayList<Utilisateur> utilisateurs) {
        ArrayList<String> lignes = new ArrayList<>();
        for (Utilisateur u : utilisateurs) {
            String matricule = "";
            if (u instanceof AgentSurveillance) {
                matricule = ((AgentSurveillance) u).getMatricule();
            }
            String ligne = u.getId() + ";"
                    + u.getRole() + ";"
                    + u.getNom() + ";"
                    + u.getEmail() + ";"
                    + u.getMotDePasse() + ";"
                    + matricule;
            lignes.add(ligne);
        }
        sauvegarderLignes("utilisateurs.txt", lignes);
    }

    public ArrayList<Utilisateur> chargerUtilisateurs() {
        ArrayList<Utilisateur> utilisateurs = new ArrayList<>();
        for (String ligne : chargerLignes("utilisateurs.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 6) {
                int id = Integer.parseInt(p[0]);
                String role = p[1];
                if (role.equals("Administrateur")) {
                    utilisateurs.add(new Administrateur(id, p[2], p[3], p[4]));
                } else if (role.equals("Agent de surveillance")) {
                    utilisateurs.add(new AgentSurveillance(id, p[2], p[3], p[4], p[5]));
                } else if (role.equals("Responsable environnemental")) {
                    utilisateurs.add(new ResponsableEnvironnemental(id, p[2], p[3], p[4]));
                } else if (role.equals("Membre d'équipe")) {
                    utilisateurs.add(new MembreEquipe(id, p[2], p[3], p[4]));
                }
            }
        }
        return utilisateurs;
    }

    public void sauvegarderZones(ArrayList<ZoneSurveillance> zones) {
        ArrayList<String> lignes = new ArrayList<>();
        for (ZoneSurveillance z : zones) {
            String ligne = z.getId() + ";"
                    + z.getNom() + ";"
                    + z.getLocalisation() + ";"
                    + z.getType().name() + ";"
                    + z.getPriorite() + ";"
                    + (z.aDesCoordonnees() ? z.getLatitude() + ";" + z.getLongitude() : ";");
            lignes.add(ligne);
        }
        sauvegarderLignes("zones.txt", lignes);
    }

    public ArrayList<ZoneSurveillance> chargerZones() {
        ArrayList<ZoneSurveillance> zones = new ArrayList<>();
        for (String ligne : chargerLignes("zones.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 5) {
                int id = Integer.parseInt(p[0]);
                TypeZone type = TypeZone.valueOf(p[3]);
                int priorite = Integer.parseInt(p[4]);
                ZoneSurveillance z = new ZoneSurveillance(id, p[1], p[2], type, priorite);
                // Coordonnées (colonnes 6 et 7) : absentes dans les anciens fichiers
                if (p.length >= 7 && !p[5].isEmpty() && !p[6].isEmpty()) {
                    try {
                        z.setCoordonnees(Double.parseDouble(p[5]), Double.parseDouble(p[6]));
                    } catch (IllegalArgumentException e) {
                        // coordonnées illisibles : la zone reste sans position
                    }
                }
                zones.add(z);
            }
        }
        return zones;
    }

    public void sauvegarderMesures(ArrayList<MesureEau> mesures) {
        ArrayList<String> lignes = new ArrayList<>();
        for (MesureEau m : mesures) {
            String nomZone = (m.getZone() != null) ? m.getZone().getNom() : "";
            String ligne = m.getId() + ";"
                    + m.getDate() + ";"
                    + nomZone + ";"
                    + m.getPh() + ";"
                    + m.getTemperature() + ";"
                    + m.getTurbidite() + ";"
                    + m.getConductivite() + ";"
                    + m.isSimulee();
            lignes.add(ligne);
        }
        sauvegarderLignes("mesures.txt", lignes);
    }

    public ArrayList<MesureEau> chargerMesures(ArrayList<ZoneSurveillance> zones) {
        ArrayList<MesureEau> mesures = new ArrayList<>();
        for (String ligne : chargerLignes("mesures.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 7) {
                int id = Integer.parseInt(p[0]);
                ZoneSurveillance z = trouverZoneParNom(zones, p[2]);
                double ph = Double.parseDouble(p[3]);
                double temp = Double.parseDouble(p[4]);
                double turb = Double.parseDouble(p[5]);
                double cond = Double.parseDouble(p[6]);
                // 8e champ facultatif : compatibilité avec les anciens fichiers sans « simulee ».
                boolean simulee = p.length >= 8 && Boolean.parseBoolean(p[7]);
                mesures.add(new MesureEau(id, p[1], z, ph, temp, turb, cond, simulee));
            }
        }
        return mesures;
    }

    public void sauvegarderSeuils(ArrayList<Seuil> seuils) {
        ArrayList<String> lignes = new ArrayList<>();
        for (Seuil s : seuils) {
            String ligne = s.getId() + ";"
                    + s.getParametre().name() + ";"
                    + s.getValeurMin() + ";"
                    + s.getValeurMax();
            lignes.add(ligne);
        }
        sauvegarderLignes("seuils.txt", lignes);
    }

    public ArrayList<Seuil> chargerSeuils() {
        ArrayList<Seuil> seuils = new ArrayList<>();
        for (String ligne : chargerLignes("seuils.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 4) {
                int id = Integer.parseInt(p[0]);
                Parametre param = Parametre.valueOf(p[1]);
                double min = Double.parseDouble(p[2]);
                double max = Double.parseDouble(p[3]);
                seuils.add(new Seuil(id, param, min, max));
            }
        }
        return seuils;
    }

    public void sauvegarderAlertes(ArrayList<Alerte> alertes) {
        ArrayList<String> lignes = new ArrayList<>();
        for (Alerte a : alertes) {
            String nomZone = (a.getZone() != null) ? a.getZone().getNom() : "";
            String ligne = a.getId() + ";"
                    + a.getDate() + ";"
                    + nomZone + ";"
                    + a.getParametre().name() + ";"
                    + a.getValeurObservee() + ";"
                    + a.getNiveau().name() + ";"
                    + a.getEtat().name();
            lignes.add(ligne);
        }
        sauvegarderLignes("alertes.txt", lignes);
    }

    public ArrayList<Alerte> chargerAlertes(ArrayList<ZoneSurveillance> zones) {
        ArrayList<Alerte> alertes = new ArrayList<>();
        for (String ligne : chargerLignes("alertes.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 7) {
                int id = Integer.parseInt(p[0]);
                ZoneSurveillance z = trouverZoneParNom(zones, p[2]);
                Parametre param = Parametre.valueOf(p[3]);
                double valeur = Double.parseDouble(p[4]);
                NiveauAlerte niveau = NiveauAlerte.valueOf(p[5]);
                EtatAlerte etat = EtatAlerte.valueOf(p[6]);
                alertes.add(new Alerte(id, p[1], z, param, valeur, niveau, etat));
            }
        }
        return alertes;
    }

    public void sauvegarderIncidents(ArrayList<Incident> incidents) {
        ArrayList<String> lignes = new ArrayList<>();
        for (Incident inc : incidents) {
            String nomZone = (inc.getZone() != null) ? inc.getZone().getNom() : "";
            String type = inc.getClass().getSimpleName();
            String description = (inc.getDescription() != null) ? inc.getDescription().replace(";", ",") : "";
            String ligne = inc.getId() + ";"
                    + type + ";"
                    + inc.getDate() + ";"
                    + nomZone + ";"
                    + inc.getGravite() + ";"
                    + inc.getStatut().name() + ";"
                    + description
                    + detailsSpecifiques(inc);
            lignes.add(ligne);
        }
        sauvegarderLignes("incidents.txt", lignes);
    }

    /**
     * Champs propres à chaque type d'incident, ajoutés en fin de ligne :
     * pollution chimique : source;substance - pollution organique : source;turbidité - pénurie : baisse de débit.
     */
    private String detailsSpecifiques(Incident inc) {
        if (inc instanceof PollutionChimique) {
            PollutionChimique pc = (PollutionChimique) inc;
            return ";" + nettoyer(pc.getSourcePresumee()) + ";" + nettoyer(pc.getSubstanceIdentifiee());
        }
        if (inc instanceof PollutionOrganique) {
            PollutionOrganique po = (PollutionOrganique) inc;
            return ";" + nettoyer(po.getSourcePresumee()) + ";" + po.getNiveauTurbidite();
        }
        if (inc instanceof IncidentPenurie) {
            return ";" + ((IncidentPenurie) inc).getBaisseDebitPourcentage();
        }
        return "";
    }

    private String nettoyer(String texte) {
        return (texte != null) ? texte.replace(";", ",") : "";
    }

    private String champ(String[] p, int i, String defaut) {
        return (p.length > i) ? p[i] : defaut;
    }

    private double champNombre(String[] p, int i, double defaut) {
        try {
            return (p.length > i) ? Double.parseDouble(p[i]) : defaut;
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    public ArrayList<Incident> chargerIncidents(ArrayList<ZoneSurveillance> zones) {
        ArrayList<Incident> incidents = new ArrayList<>();
        for (String ligne : chargerLignes("incidents.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 7) {
                int id = Integer.parseInt(p[0]);
                String type = p[1];
                ZoneSurveillance z = trouverZoneParNom(zones, p[3]);
                int gravite = Integer.parseInt(p[4]);
                StatutIncident statut = StatutIncident.valueOf(p[5]);
                String desc = p[6];
                Incident inc = null;
                // Les anciens fichiers (sans les champs propres au type) restent lisibles.
                if (type.equals("PollutionChimique")) {
                    inc = new PollutionChimique(id, p[2], z, gravite, statut, desc,
                            champ(p, 7, ""), champ(p, 8, ""));
                } else if (type.equals("PollutionOrganique")) {
                    inc = new PollutionOrganique(id, p[2], z, gravite, statut, desc,
                            champ(p, 7, ""), champNombre(p, 8, 0));
                } else if (type.equals("IncidentPenurie")) {
                    inc = new IncidentPenurie(id, p[2], z, gravite, statut, desc,
                            champNombre(p, 7, 0));
                }
                if (inc != null) {
                    incidents.add(inc);
                }
            }
        }
        return incidents;
    }

    public void sauvegarderInterventions(ArrayList<Intervention> interventions) {
        ArrayList<String> lignes = new ArrayList<>();
        for (Intervention itv : interventions) {
            int idInc = (itv.getIncident() != null) ? itv.getIncident().getId() : 0;
            String nomEquipe = (itv.getEquipe() != null) ? itv.getEquipe().getNom() : "";
            String cr = (itv.getCompteRendu() != null) ? itv.getCompteRendu().replace(";", ",") : "";
            String ligne = itv.getId() + ";"
                    + itv.getDate() + ";"
                    + idInc + ";"
                    + nomEquipe + ";"
                    + itv.getPriorite() + ";"
                    + itv.getStatut().name() + ";"
                    + cr;
            lignes.add(ligne);
        }
        sauvegarderLignes("interventions.txt", lignes);
    }

    public ArrayList<Intervention> chargerInterventions(ArrayList<Incident> incidents,
                                                        ArrayList<EquipeIntervention> equipes) {
        ArrayList<Intervention> interventions = new ArrayList<>();
        for (String ligne : chargerLignes("interventions.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 7) {
                int id = Integer.parseInt(p[0]);
                int idInc = Integer.parseInt(p[2]);
                Incident inc = trouverIncidentParId(incidents, idInc);
                EquipeIntervention eq = trouverEquipeParNom(equipes, p[3]);
                String priorite = p[4];   // « Urgente », « Haute », « Normale » ou « Basse »
                StatutIntervention statut = StatutIntervention.valueOf(p[5]);
                interventions.add(new Intervention(id, p[1], inc, eq, priorite, statut, p[6]));
            }
        }
        return interventions;
    }

    public void sauvegarderRapports(ArrayList<Rapport> rapports) {
        ArrayList<String> lignes = new ArrayList<>();
        for (Rapport r : rapports) {
            String contenuPropre = encoderContenu(r.getContenu());
            String ligne = r.getId() + ";"
                    + r.getTitre().replace(";", ",") + ";"
                    + r.getDateGeneration() + ";"
                    + r.getPeriode().replace(";", ",") + ";"
                    + r.getZone().replace(";", ",") + ";"
                    + r.getAuteur().replace(";", ",") + ";"
                    + r.getNbMesures() + ";"
                    + r.getNbAlertes() + ";"
                    + r.getNbIncidents() + ";"
                    + r.getNbInterventions() + ";"
                    + contenuPropre;
            lignes.add(ligne);
        }
        sauvegarderLignes("rapports.txt", lignes);
    }

    /**
     * Le contenu d'un rapport tient sur plusieurs lignes : les retours à la ligne sont écrits « \n »
     * (les « | » présents dans le texte des mesures et incidents sont ainsi conservés).
     */
    private String encoderContenu(String contenu) {
        if (contenu == null) {
            return "";
        }
        return contenu.replace("\\", "\\\\").replace(";", ",").replace("\r", "").replace("\n", "\\n");
    }

    private String decoderContenu(String texte) {
        if (!texte.contains("\\")) {
            return texte.replace("|", "\n");   // ancien format : retours à la ligne écrits « | »
        }
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            if (c == '\\' && i + 1 < texte.length()) {
                char suivant = texte.charAt(++i);
                resultat.append(suivant == 'n' ? '\n' : suivant);
            } else {
                resultat.append(c);
            }
        }
        return resultat.toString();
    }

    public ArrayList<Rapport> chargerRapports() {
        ArrayList<Rapport> rapports = new ArrayList<>();
        for (String ligne : chargerLignes("rapports.txt")) {
            String[] p = ligne.split(";", -1);
            if (p.length >= 11) {
                int id = Integer.parseInt(p[0]);
                int nbM = Integer.parseInt(p[6]);
                int nbA = Integer.parseInt(p[7]);
                int nbInc = Integer.parseInt(p[8]);
                int nbInt = Integer.parseInt(p[9]);
                String contenu = decoderContenu(p[10]);
                rapports.add(new Rapport(id, p[1], p[2], p[3], p[4], p[5], nbM, nbA, nbInc, nbInt, contenu));
            }
        }
        return rapports;
    }

    public void sauvegarderTout(UtilisateurService utilisateurService,
                                ZoneService zoneService,
                                AlerteService alerteService,
                                IncidentService incidentService,
                                InterventionService interventionService,
                                ArrayList<Rapport> rapports) {
        if (utilisateurService != null) {
            sauvegarderUtilisateurs(utilisateurService.getUtilisateurs());
        }
        if (zoneService != null) {
            sauvegarderZones(zoneService.getZones());
            sauvegarderMesures(zoneService.getMesures());
        }
        if (alerteService != null) {
            sauvegarderSeuils(alerteService.getSeuils());
            sauvegarderAlertes(alerteService.getAlertes());
        }
        if (incidentService != null) {
            sauvegarderIncidents(incidentService.getIncidents());
        }
        if (interventionService != null) {
            sauvegarderInterventions(interventionService.getInterventions());
        }
        if (rapports != null) {
            sauvegarderRapports(rapports);
        }
    }

    private ZoneSurveillance trouverZoneParNom(ArrayList<ZoneSurveillance> zones, String nom) {
        for (ZoneSurveillance z : zones) {
            if (z.getNom().equalsIgnoreCase(nom)) {
                return z;
            }
        }
        return null;
    }

    private Incident trouverIncidentParId(ArrayList<Incident> incidents, int id) {
        for (Incident inc : incidents) {
            if (inc.getId() == id) {
                return inc;
            }
        }
        return null;
    }

    private EquipeIntervention trouverEquipeParNom(ArrayList<EquipeIntervention> equipes, String nom) {
        for (EquipeIntervention eq : equipes) {
            if (eq.getNom().equalsIgnoreCase(nom)) {
                return eq;
            }
        }
        return null;
    }
}