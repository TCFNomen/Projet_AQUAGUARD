package Services;

import Models.*;
import java.util.ArrayList;

public class AlerteService {
    private ArrayList<Seuil> seuils;
    private ArrayList<Alerte> alertes;
    private int compteurSeuilId;
    private int compteurAlerteId;

    public AlerteService() {
        this.seuils = new ArrayList<>();
        this.alertes = new ArrayList<>();
        this.compteurSeuilId = 1;
        this.compteurAlerteId = 1;
        initialiserSeuilsDemo();
    }

    // Seuils fictifs et pédagogiques, modifiables par l'administrateur
    private void initialiserSeuilsDemo() {
        ajouterSeuil(Parametre.PH, 6.5, 8.5);
        ajouterSeuil(Parametre.TEMPERATURE, 10, 30);
        ajouterSeuil(Parametre.TURBIDITE, 0, 25);
        ajouterSeuil(Parametre.CONDUCTIVITE, 0, 2500);
    }

    public ArrayList<Seuil> getSeuils() {
        return seuils;
    }

    public ArrayList<Alerte> getAlertes() {
        return alertes;
    }

    // ----- Gestion des seuils -----

    public Seuil trouverSeuil(Parametre parametre) {
        for (Seuil s : seuils) {
            if (s.getParametre() == parametre) {
                return s;
            }
        }
        return null;
    }

    public Seuil ajouterSeuil(Parametre parametre, double min, double max) {
        if (trouverSeuil(parametre) != null) {
            throw new IllegalArgumentException("Un seuil existe déjà pour ce paramètre : modifiez-le.");
        }
        Seuil nouveau = new Seuil(genererIdSeuil(), parametre, min, max);
        seuils.add(nouveau);
        return nouveau;
    }

    public void modifierSeuil(Seuil seuil, double min, double max) {
        seuil.setValeurs(min, max);
    }

    public void supprimerSeuil(Seuil seuil) {
        seuils.remove(seuil);
    }

    // ----- Gestion des alertes -----

    public void ajouterAlerte(Alerte alerte) {
        alerte.setId(genererIdAlerte());
        alertes.add(alerte);
    }

    // Vérifie n'importe quel objet Verifiable (ex : une MesureEau) et enregistre les alertes
    public ArrayList<Alerte> verifierEtEnregistrer(Verifiable element) {
        ArrayList<Alerte> nouvelles = new ArrayList<>(element.verifierAnomalie(seuils));
        for (Alerte a : nouvelles) {
            ajouterAlerte(a);
        }
        return nouvelles;
    }

    // etat = null : toutes les alertes
    public ArrayList<Alerte> getAlertesParEtat(EtatAlerte etat) {
        if (etat == null) {
            return new ArrayList<>(alertes);
        }
        ArrayList<Alerte> resultat = new ArrayList<>();
        for (Alerte a : alertes) {
            if (a.getEtat() == etat) {
                resultat.add(a);
            }
        }
        return resultat;
    }

    // ----- Persistance -----

    // Recharge les données sauvegardées (à appeler au démarrage)
    public void charger(PersistanceService persistance, ArrayList<ZoneSurveillance> zones) {
        ArrayList<Seuil> seuilsFichier = persistance.chargerSeuils();
        if (!seuilsFichier.isEmpty()) {
            this.seuils = seuilsFichier;
        }
        this.alertes = persistance.chargerAlertes(zones);
        recalculerCompteurs();
    }

    private void recalculerCompteurs() {
        compteurSeuilId = 1;
        for (Seuil s : seuils) {
            if (s.getId() >= compteurSeuilId) {
                compteurSeuilId = s.getId() + 1;
            }
        }
        compteurAlerteId = 1;
        for (Alerte a : alertes) {
            if (a.getId() >= compteurAlerteId) {
                compteurAlerteId = a.getId() + 1;
            }
        }
    }

    private int genererIdSeuil() {
        return compteurSeuilId++;
    }

    private int genererIdAlerte() {
        return compteurAlerteId++;
    }
}