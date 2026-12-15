package Services;

import Models.Alerte;
import Models.EquipeIntervention;
import Models.EtatAlerte;
import Models.Incident;
import Models.IncidentPenurie;
import Models.Intervention;
import Models.MesureEau;
import Models.NiveauAlerte;
import Models.Parametre;
import Models.PollutionChimique;
import Models.PollutionOrganique;
import Models.Seuil;
import Models.StatutIncident;
import Models.StatutIntervention;
import Models.TypeZone;
import Models.ZoneSurveillance;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Jeu de données de démonstration : 10 jours de mesures simulées pour 6 zones autour de Gabès.
 * Les valeurs suivent des cycles réalistes (température du jour et de la nuit, petites variations des capteurs)
 * mais restent des données SIMULÉES, à l'échelle des seuils pédagogiques de l'application.
 *
 * Chaque zone raconte une histoire utile pour la soutenance :
 * - Zone côtière A : tempête il y a 5 jours (turbidité), revenue à la normale ;
 * - Lagune Sud : pollution organique il y a 3 jours, incident résolu, intervention terminée ;
 * - Point de rejet P1 : rejets nocturnes (conductivité) et pH qui monte depuis une heure : la prévision
 *   annonce un dépassement, incident en cours, équipe Alpha sur place ;
 * - Réservoir Nord : chaleur depuis 2 jours, pénurie déclarée, aucune équipe encore affectée ;
 * - Embouchure de l'oued : turbidité proche du seuil (avertissement) ;
 * - Port de pêche : tout est normal, sauf un faux pic de pH il y a 7 jours (alerte ignorée).
 * Les dernières mesures de chaque zone sont espacées de 5 minutes (écran Tendance et prévision).
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public final class DonneesDemo {
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private DonneesDemo() {
    }

    /** Écrit le jeu de démonstration dans data/ (les comptes utilisateurs et les rapports sont conservés). */
    public static String generer(PersistanceService ps) {
        return generer(ps, LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES), 2026);
    }

    static String generer(PersistanceService ps, LocalDateTime maintenant, long graine) {
        Random r = new Random(graine);

        // ----- Zones -----
        ArrayList<ZoneSurveillance> zones = new ArrayList<ZoneSurveillance>();
        Object[][] z = {
                {"Zone côtière A", "Plage de Gabès, côté nord", TypeZone.PLAGE, 4, 33.905, 10.115},
                {"Lagune Sud", "Lagune fictive au sud du golfe", TypeZone.LAGUNE, 3, 33.845, 10.135},
                {"Point de rejet P1", "Point de rejet fictif (démonstration)", TypeZone.POINT_REJET, 5, 33.938, 10.095},
                {"Réservoir Nord", "Réservoir d'eau fictif", TypeZone.RESERVOIR, 2, 33.925, 10.030},
                {"Embouchure de l'oued", "Embouchure fictive de l'oued Gabès", TypeZone.LAGUNE, 3, 33.892, 10.108},
                {"Port de pêche", "Bassin du port de pêche (fictif)", TypeZone.PLAGE, 2, 33.880, 10.122}};
        for (int i = 0; i < z.length; i++) {
            ZoneSurveillance zone = new ZoneSurveillance(i + 1, (String) z[i][0], (String) z[i][1], (TypeZone) z[i][2], (Integer) z[i][3]);
            zone.setCoordonnees((Double) z[i][4], (Double) z[i][5]);
            zones.add(zone);
        }

        // ----- Seuils pédagogiques -----
        ArrayList<Seuil> seuils = new ArrayList<Seuil>();
        seuils.add(new Seuil(1, Parametre.PH, 6.5, 8.5));
        seuils.add(new Seuil(2, Parametre.TEMPERATURE, 10, 30));
        seuils.add(new Seuil(3, Parametre.TURBIDITE, 0, 25));
        seuils.add(new Seuil(4, Parametre.CONDUCTIVITE, 0, 2500));

        // ----- Instants de mesure : toutes les 3 h pendant 10 jours, puis toutes les 5 min pendant la dernière heure -----
        List<LocalDateTime> instants = new ArrayList<LocalDateTime>();
        LocalDateTime debut = maintenant.minusDays(10).truncatedTo(ChronoUnit.HOURS);
        for (LocalDateTime t = debut; t.isBefore(maintenant.minusMinutes(65)); t = t.plusHours(3)) {
            instants.add(t);
        }
        for (int k = 11; k >= 0; k--) {
            instants.add(maintenant.minusMinutes(1 + 5L * k));
        }

        // ----- Mesures -----
        double[][] bases = {   // pH, température, turbidité, conductivité
                {8.05, 20.5, 3.0, 820}, {7.6, 22.0, 8.0, 1100}, {7.8, 23.0, 6.0, 1600},
                {7.4, 18.0, 2.0, 450}, {7.7, 21.0, 12.0, 1900}, {8.1, 20.0, 4.0, 900}};
        ArrayList<MesureEau> mesures = new ArrayList<MesureEau>();
        int idMesure = 1;
        for (int i = 0; i < zones.size(); i++) {
            for (int k = 0; k < instants.size(); k++) {
                LocalDateTime t = instants.get(k);
                double heuresAvant = ChronoUnit.MINUTES.between(t, maintenant) / 60.0;
                double[] v = valeurs(i, bases[i], t, heuresAvant, k, instants.size(), r);
                mesures.add(new MesureEau(idMesure++, t.format(MesureEau.FORMAT_DATE), zones.get(i),
                        arrondi(v[0], 2), arrondi(v[1], 1), arrondi(v[2], 1), arrondi(v[3], 0), true));
            }
        }

        // ----- Alertes : chaque valeur hors seuil, comme le ferait l'application -----
        ArrayList<Alerte> alertes = new ArrayList<Alerte>();
        for (MesureEau m : mesures) {
            LocalDateTime t = LocalDateTime.parse(m.getDate(), MesureEau.FORMAT_DATE);
            double heuresAvant = ChronoUnit.MINUTES.between(t, maintenant) / 60.0;
            for (Seuil s : seuils) {
                double v = m.getValeur(s.getParametre());
                if (s.estDepasse(v)) {
                    NiveauAlerte n = s.calculerNiveau(v);
                    EtatAlerte etat;
                    if (heuresAvant < 30) {
                        etat = EtatAlerte.OUVERTE;                 // à traiter par le responsable
                    } else if (m.getZone().getNom().equals("Port de pêche")) {
                        etat = EtatAlerte.IGNOREE;                 // faux pic du capteur
                    } else {
                        etat = EtatAlerte.VERIFIEE;
                    }
                    alertes.add(new Alerte(alertes.size() + 1, m.getDate(), m.getZone(), s.getParametre(), v, n, etat));
                }
            }
        }

        // ----- Incidents -----
        ArrayList<Incident> incidents = new ArrayList<Incident>();
        PollutionChimique rejet = new PollutionChimique(1, jour(maintenant, 1), zones.get(2), 5, StatutIncident.EN_COURS,
                "Conductivité très élevée la nuit, pH en hausse", "Rejet industriel nocturne", "Phosphates (suspectés)");
        PollutionOrganique lagune = new PollutionOrganique(2, jour(maintenant, 3), zones.get(1), 3, StatutIncident.RESOLU,
                "Eau trouble et odeur, mousse en surface", "Débordement des eaux usées", 45);
        IncidentPenurie reservoir = new IncidentPenurie(3, jour(maintenant, 0), zones.get(3), 4, StatutIncident.NOUVEAU,
                "Niveau bas et eau chaude après deux jours de chaleur", 35);
        PollutionOrganique plage = new PollutionOrganique(4, jour(maintenant, 5), zones.get(0), 2, StatutIncident.CLOTURE,
                "Eau trouble après la tempête", "Ruissellement après la pluie", 34);
        incidents.add(rejet);
        incidents.add(lagune);
        incidents.add(reservoir);
        incidents.add(plage);

        // ----- Interventions (le réservoir attend encore une équipe : à affecter pendant la démonstration) -----
        List<EquipeIntervention> equipes = new InterventionService().getEquipes();
        ArrayList<Intervention> interventions = new ArrayList<Intervention>();
        interventions.add(new Intervention(1, jour(maintenant, 3), lagune, equipes.get(1), "Haute", StatutIntervention.TERMINEE,
                "Barrage flottant posé à l'entrée de la lagune.\nPrélèvements envoyés au laboratoire.\nTurbidité revenue sous 10 NTU."));
        interventions.add(new Intervention(2, jour(maintenant, 1), rejet, equipes.get(0), "Urgente", StatutIntervention.EN_COURS,
                "Équipe sur place depuis ce matin.\nVanne de rejet fermée, contrôle du pH toutes les 5 minutes."));
        interventions.add(new Intervention(3, jour(maintenant, 5), plage, equipes.get(1), "Normale", StatutIntervention.TERMINEE,
                "Contrôle visuel de la plage : eau redevenue claire."));

        ps.sauvegarderZones(zones);
        ps.sauvegarderMesures(mesures);
        ps.sauvegarderSeuils(seuils);
        ps.sauvegarderAlertes(alertes);
        ps.sauvegarderIncidents(incidents);
        ps.sauvegarderInterventions(interventions);
        return zones.size() + " zones, " + mesures.size() + " mesures, " + alertes.size() + " alertes, "
                + incidents.size() + " incidents et " + interventions.size() + " interventions";
    }

    /** Valeurs d'une mesure : base + cycle de la journée + bruit + épisode propre à la zone. */
    private static double[] valeurs(int zone, double[] b, LocalDateTime t, double h, int k, int n, Random r) {
        double heure = t.getHour() + t.getMinute() / 60.0;
        double cycle = Math.sin(2 * Math.PI * (heure - 9) / 24);          // maximum vers 15 h
        double ph = b[0] + 0.05 * cycle + r.nextGaussian() * 0.04;
        double temp = b[1] + 3.2 * cycle + r.nextGaussian() * 0.3;
        double turb = Math.max(0.3, b[2] + r.nextGaussian() * 0.6);
        double cond = b[3] + r.nextGaussian() * 25;
        boolean derniereHeure = h < 1.05;

        switch (zone) {
            case 0:   // Zone côtière A : tempête il y a 5 jours
                turb += pic(h, 120, 9) * 32;
                temp -= pic(h, 120, 12) * 3;
                break;
            case 1:   // Lagune Sud : pollution organique il y a 3 jours
                turb += pic(h, 72, 12) * 38;
                ph -= pic(h, 72, 10) * 1.3;
                break;
            case 2:   // Point de rejet P1 : rejets nocturnes et pH qui monte depuis une heure
                if (t.getHour() >= 1 && t.getHour() <= 4 && h > 6) {
                    cond += 1050 + r.nextDouble() * 250;
                }
                if (derniereHeure) {
                    ph = 7.95 + 0.04 * (k - (n - 12)) + r.nextGaussian() * 0.012;
                }
                break;
            case 3:   // Réservoir Nord : chaleur depuis deux jours (au-dessus de 30 °C à la fin, à toute heure)
                if (h < 48) {
                    temp = b[1] + 1.2 * cycle + (48 - h) / 48 * 15 + r.nextGaussian() * 0.2;
                }
                break;
            case 4:   // Embouchure : turbidité qui monte doucement
                if (h < 24) {
                    turb += (24 - h) / 24 * 13;
                }
                if (derniereHeure) {   // dernière heure vers 26 NTU : avertissement (entre 25 et 27,5)
                    turb = 25.7 + 0.06 * (k - (n - 12)) + r.nextGaussian() * 0.12;
                }
                break;
            default:  // Port de pêche : un faux pic de pH (capteur) il y a 7 jours
                if (Math.abs(h - 168) < 1.6) {
                    ph = 9.4;
                }
                break;
        }
        return new double[] {
                borne(ph, 0, 14), borne(temp, -5, 50), borne(turb, 0, 1000), borne(cond, 0, 10000)};
    }

    /** Épisode en cloche centré « centre » heures avant maintenant, de largeur « largeur » heures. */
    private static double pic(double h, double centre, double largeur) {
        double x = (h - centre) / largeur;
        return Math.exp(-x * x);
    }

    private static double borne(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static double arrondi(double v, int decimales) {
        double f = Math.pow(10, decimales);
        return Math.round(v * f) / f;
    }

    private static String jour(LocalDateTime maintenant, int joursAvant) {
        return maintenant.minusDays(joursAvant).format(JOUR);
    }
}
