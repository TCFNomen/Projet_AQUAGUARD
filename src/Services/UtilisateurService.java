package Services;

import Models.*;

import java.util.ArrayList;
import java.util.Locale;

public class UtilisateurService {
    private ArrayList<Utilisateur> utilisateurs;
    private int compteurId;
    private PersistanceService persistance;

    /** Comptes relus depuis data/utilisateurs.txt (comptes de démonstration au premier lancement). */
    public UtilisateurService(){
        this(new PersistanceService());
    }

    /**
     * Les comptes ajoutés ou supprimés par l'administrateur sont enregistrés tout de suite
     * et retrouvés au lancement suivant. Sans fichier (premier lancement), on crée les comptes de démonstration.
     */
    public UtilisateurService(PersistanceService persistance){
        this.utilisateurs = new ArrayList<Utilisateur>();
        this.compteurId = 1;
        this.persistance = persistance;
        if (persistance != null) {
            for (Utilisateur u : persistance.chargerUtilisateurs()) {
                if (!emailExiste(u.getEmail())) {
                    this.utilisateurs.add(u);
                    if (u.getId() >= this.compteurId) {
                        this.compteurId = u.getId() + 1;   // les nouveaux identifiants restent uniques
                    }
                }
            }
        }
        if (this.utilisateurs.isEmpty() || !contientAdministrateur()) {
            initialiserComptesDemo();
            sauvegarder();
        }
    }

    private boolean contientAdministrateur() {
        for (Utilisateur u : this.utilisateurs) {
            if (u instanceof Administrateur) {
                return true;
            }
        }
        return false;
    }

    /** Enregistre les comptes dans data/utilisateurs.txt. */
    public void sauvegarder() {
        if (persistance != null) {
            persistance.sauvegarderUtilisateurs(this.utilisateurs);
        }
    }

    private void initialiserComptesDemo(){
        // Un compte de démonstration supprimé par l'administrateur n'est pas recréé (sauf s'il ne reste aucun administrateur).
        Utilisateur[] demo = {
                new Administrateur(0, "Admin Principal", "admin@aquaguard.tn", "admin123"),
                new AgentSurveillance(0, "Sami Ben Ali", "agent@aquaguard.tn", "agent123", "AG-001"),
                new ResponsableEnvironnemental(0, "Leila Mansouri", "resp@aquaguard.tn", "resp123"),
                new MembreEquipe(0, "Youssef Trabelsi", "equipe@aquaguard.tn", "equipe123")};
        boolean premierLancement = this.utilisateurs.isEmpty();
        for (Utilisateur u : demo) {
            if ((premierLancement || u instanceof Administrateur) && !emailExiste(u.getEmail())) {
                u.setId(genererId());
                this.utilisateurs.add(u);
            }
        }
    }

    public int genererId() {
        int id = this.compteurId;
        this.compteurId++;
        return id;
    }

    public ArrayList<Utilisateur> getUtilisateurs() {
        return this.utilisateurs;
    }

    public boolean emailExiste(String email){
        for (int i = 0; i<this.utilisateurs.size(); i++) {
            Utilisateur u = this.utilisateurs.get(i);
            if (u.getEmail().equalsIgnoreCase(email)){
                return true;
            }
        }
        return false;
    }

    public Utilisateur authentifier(String email, String mdp) {
        for (int i = 0 ; i<this.utilisateurs.size(); i++){
            Utilisateur u = this.utilisateurs.get(i);
            if (u.seConnecter(email,mdp)){
                return u;
            }
        }
        return null;
    }

    public ArrayList<Utilisateur> rechercher(String motCle) {
        ArrayList<Utilisateur> resultats = new ArrayList<Utilisateur>();
        String recherche = motCle.toLowerCase();

        for (int i = 0 ; i< this.utilisateurs.size() ; i++){
            Utilisateur u = this.utilisateurs.get(i);
            if (u.getNom().toLowerCase().contains(recherche) || u.getEmail().toLowerCase().contains(recherche)) {
                resultats.add(u);
            }
        }
        return resultats;
    }

    public void ajouterUtilisateur(Utilisateur u) {
        if (u != null) {
            this.utilisateurs.add(u);
            if (u.getId() >= this.compteurId) {
                this.compteurId = u.getId() + 1;
            }
            sauvegarder();
        }
    }

    public boolean supprimerUtilisateur(int id) {
        for (int i = 0; i < this.utilisateurs.size(); i++) {
            if (this.utilisateurs.get(i).getId() == id) {
                this.utilisateurs.remove(i);
                sauvegarder();
                return true;
            }
        }
        return false;
    }
}
