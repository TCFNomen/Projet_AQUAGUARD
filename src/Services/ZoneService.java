package Services;

import Models.GenerateurMesures;
import Models.MesureEau;
import Models.Parametre;
import Models.TypeZone;
import Models.ZoneSurveillance;
import java.util.ArrayList;

/**
 * Gère les zones de surveillance et les mesures d'eau en mémoire,
 * avec sauvegarde automatique dans les fichiers (via PersistanceService).
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class ZoneService {
    private ArrayList<ZoneSurveillance> zones;
    private ArrayList<MesureEau> mesures;
    private PersistanceService persistanceService;
    private GenerateurMesures generateur;
    private int compteurZone;
    private int compteurMesure;

    public ZoneService() {
        this(new PersistanceService());
    }

    public ZoneService(PersistanceService persistanceService) {
        this.persistanceService = persistanceService;
        this.generateur = new GenerateurMesures();
        this.zones = new ArrayList<ZoneSurveillance>();
        this.mesures = new ArrayList<MesureEau>();
        this.compteurZone = 1;
        this.compteurMesure = 1;
        charger();
    }

    // ===================== Chargement / sauvegarde =====================

    private void charger() {
        if (persistanceService != null) {
            zones = persistanceService.chargerZones();
            mesures = persistanceService.chargerMesures(zones);
        }
        if (zones.isEmpty()) {
            initialiserZonesDemo();
            sauvegarder();
        } else {
            placerZonesDemo();   // anciens fichiers : les zones de démonstration reçoivent leur position
        }
        for (ZoneSurveillance z : zones) {
            if (z.getId() >= compteurZone) {
                compteurZone = z.getId() + 1;
            }
        }
        for (MesureEau m : mesures) {
            if (m.getId() >= compteurMesure) {
                compteurMesure = m.getId() + 1;
            }
        }
    }

    private void initialiserZonesDemo() {
        zones.add(new ZoneSurveillance(genererIdZone(), "Zone côtière A",
                "Plage de Gabès, côté nord", TypeZone.PLAGE, 4));
        zones.add(new ZoneSurveillance(genererIdZone(), "Lagune Sud",
                "Lagune fictive au sud du golfe", TypeZone.LAGUNE, 3));
        zones.add(new ZoneSurveillance(genererIdZone(), "Point de rejet P1",
                "Point de rejet fictif (démonstration)", TypeZone.POINT_REJET, 5));
        zones.add(new ZoneSurveillance(genererIdZone(), "Réservoir Nord",
                "Réservoir d'eau fictif", TypeZone.RESERVOIR, 2));
        placerZonesDemo();
    }

    /**
     * Positions approximatives des zones de démonstration autour de Gabès (pour la carte).
     * Complète aussi les zones de démonstration chargées depuis un ancien fichier, sans position.
     */
    private void placerZonesDemo() {
        String[] noms = {"Zone côtière A", "Lagune Sud", "Point de rejet P1", "Réservoir Nord"};
        double[][] positions = {{33.905, 10.115}, {33.845, 10.135}, {33.938, 10.095}, {33.925, 10.030}};
        for (int i = 0; i < noms.length; i++) {
            for (ZoneSurveillance z : zones) {
                if (z.getNom().equals(noms[i]) && !z.aDesCoordonnees()) {
                    z.setCoordonnees(positions[i][0], positions[i][1]);
                }
            }
        }
    }

    /** Sauvegarde les zones et les mesures dans le dossier data/. */
    public void sauvegarder() {
        if (persistanceService != null) {
            persistanceService.sauvegarderZones(zones);
            persistanceService.sauvegarderMesures(mesures);
        }
    }

    private int genererIdZone() {
        return compteurZone++;
    }

    private int genererIdMesure() {
        return compteurMesure++;
    }

    // ===================== Zones =====================

    public ArrayList<ZoneSurveillance> getZones() {
        return zones;
    }

    public ZoneSurveillance trouverZoneParId(int id) {
        for (ZoneSurveillance z : zones) {
            if (z.getId() == id) {
                return z;
            }
        }
        return null;
    }

    /** Vérifie si un nom de zone est déjà utilisé (en ignorant la zone d'identifiant idIgnore). */
    public boolean nomZoneExiste(String nom, int idIgnore) {
        if (nom == null) {
            return false;
        }
        for (ZoneSurveillance z : zones) {
            if (z.getId() != idIgnore && z.getNom().equalsIgnoreCase(nom.trim())) {
                return true;
            }
        }
        return false;
    }

    /** Ajoute une zone placée sur la carte (latitude et longitude peuvent être null). */
    public ZoneSurveillance ajouterZone(String nom, String localisation, TypeZone type, int priorite,
                                        Double latitude, Double longitude) {
        ZoneSurveillance.verifierCoordonnees(latitude, longitude);   // avant toute modification
        ZoneSurveillance z = ajouterZone(nom, localisation, type, priorite);
        z.setCoordonnees(latitude, longitude);
        sauvegarder();
        return z;
    }

    /** Modifie une zone et sa position sur la carte. */
    public void modifierZone(ZoneSurveillance zone, String nom, String localisation, TypeZone type, int priorite,
                             Double latitude, Double longitude) {
        ZoneSurveillance.verifierCoordonnees(latitude, longitude);
        modifierZone(zone, nom, localisation, type, priorite);
        zone.setCoordonnees(latitude, longitude);
        sauvegarder();
    }

    public ZoneSurveillance ajouterZone(String nom, String localisation, TypeZone type, int priorite) {
        if (nomZoneExiste(nom, -1)) {
            throw new IllegalArgumentException("Une zone porte déjà le nom « " + nom.trim() + " ».");
        }
        // L'identifiant n'est attribué qu'après validation, pour ne pas « consommer » d'id en cas d'erreur.
        ZoneSurveillance z = new ZoneSurveillance(0, nom, localisation, type, priorite);
        z.setId(genererIdZone());
        zones.add(z);
        sauvegarder();
        return z;
    }

    public void modifierZone(ZoneSurveillance zone, String nom, String localisation, TypeZone type, int priorite) {
        if (zone == null) {
            throw new IllegalArgumentException("Aucune zone sélectionnée.");
        }
        if (nomZoneExiste(nom, zone.getId())) {
            throw new IllegalArgumentException("Une zone porte déjà le nom « " + nom.trim() + " ».");
        }
        // Validation avant toute modification, pour ne pas laisser la zone à moitié modifiée.
        new ZoneSurveillance(zone.getId(), nom, localisation, type, priorite);
        zone.setNom(nom);
        zone.setLocalisation(localisation);
        zone.setType(type);
        zone.setPriorite(priorite);
        sauvegarder();
    }

    /** Supprime une zone ainsi que toutes ses mesures. */
    public boolean supprimerZone(int id) {
        ZoneSurveillance z = trouverZoneParId(id);
        if (z == null) {
            return false;
        }
        mesures.removeAll(z.getMesures());
        zones.remove(z);
        sauvegarder();
        return true;
    }

    public ArrayList<ZoneSurveillance> rechercherZones(String motCle) {
        ArrayList<ZoneSurveillance> resultats = new ArrayList<ZoneSurveillance>();
        String recherche = (motCle == null) ? "" : motCle.trim().toLowerCase();
        for (ZoneSurveillance z : zones) {
            if (z.getNom().toLowerCase().contains(recherche)
                    || z.getLocalisation().toLowerCase().contains(recherche)
                    || z.getType().getLibelle().toLowerCase().contains(recherche)) {
                resultats.add(z);
            }
        }
        return resultats;
    }

    // ===================== Mesures =====================

    public ArrayList<MesureEau> getMesures() {
        return mesures;
    }

    public ArrayList<MesureEau> getMesuresParZone(ZoneSurveillance zone) {
        if (zone == null) {
            return new ArrayList<MesureEau>();
        }
        return zone.getMesures();
    }

    /** Enregistre une mesure saisie manuellement par un agent. */
    public MesureEau enregistrerMesure(ZoneSurveillance zone, double ph, double temperature,
                                       double turbidite, double conductivite) {
        if (zone == null) {
            throw new IllegalArgumentException("Veuillez sélectionner une zone.");
        }
        MesureEau m = new MesureEau(0, MesureEau.maintenant(), zone, ph, temperature, turbidite, conductivite, false);
        m.setId(genererIdMesure());
        mesures.add(m);
        sauvegarder();
        return m;
    }

    /** Génère et enregistre une mesure fictive (cas d'utilisation « Simuler des mesures fictives »). */
    public MesureEau simulerMesure(ZoneSurveillance zone) {
        if (zone == null) {
            throw new IllegalArgumentException("Veuillez sélectionner une zone.");
        }
        MesureEau m = generateur.genererMesure(zone);
        m.setId(genererIdMesure());
        mesures.add(m);
        sauvegarder();
        return m;
    }

    /** Mesure d'un capteur simulé qui dérive sur un paramètre (écran Tendance et prévision). */
    public MesureEau simulerMesureEnDerive(ZoneSurveillance zone, Parametre enDerive, double derive) {
        if (zone == null) {
            throw new IllegalArgumentException("Choisissez une zone.");
        }
        MesureEau m = generateur.genererMesureEnDerive(zone, zone.getDerniereMesure(), enDerive, derive);
        m.setId(genererIdMesure());
        mesures.add(m);
        sauvegarder();
        return m;
    }

    public PersistanceService getPersistanceService() {
        return persistanceService;
    }

    public GenerateurMesures getGenerateur() {
        return generateur;
    }
}
