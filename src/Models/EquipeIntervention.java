package Models;

public class EquipeIntervention {
    private int id;
    private String nom;
    private String specialite;
    private boolean disponible;

    public EquipeIntervention() {
    }

    public EquipeIntervention(int id, String nom, String specialite, boolean disponible) {
        this.id = id;
        this.nom = nom;
        this.specialite = specialite;
        this.disponible = disponible;
    }

    public int getId() {
        return this.id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNom() {
        return this.nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getSpecialite() {
        return this.specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public boolean isDisponible() {
        return this.disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    @Override
    public String toString() {
        return this.nom + " (" + this.specialite + ")";
    }
}