package Services;

import Models.*;

import java.util.ArrayList;
import java.util.Locale;

public class UtilisateurService {
    private ArrayList<Utilisateur> utilisateurs;
    private int compteurId;

    public UtilisateurService(){
        this.utilisateurs = new ArrayList<Utilisateur>();
        this.compteurId = 1;
        initialiserComptesDemo();
    }

    private void initialiserComptesDemo(){
        ajouterUtilisateur(new Administrateur(genererId(), "Admin Principal", "admin@aquaguard.tn", "admin123"));
        ajouterUtilisateur(new AgentSurveillance(genererId(), "Sami Ben Ali", "agent@aquaguard.tn", "agent123", "AG-001"));
        ajouterUtilisateur(new ResponsableEnvironnemental(genererId(), "Leila Mansouri", "resp@aquaguard.tn", "resp123"));
        ajouterUtilisateur(new MembreEquipe(genererId(), "Youssef Trabelsi", "equipe@aquaguard.tn", "equipe123"));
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
        }
    }

    public boolean supprimerUtilisateur(int id) {
        for (int i = 0; i < this.utilisateurs.size(); i++) {
            if (this.utilisateurs.get(i).getId() == id) {
                this.utilisateurs.remove(i);
                return true;
            }
        }
        return false;
    }
}
