package Models;

public abstract class Utilisateur {
    private int id;
    private String nom;
    private String email;
    private String motDePasse;

    public Utilisateur(){
    }

    public Utilisateur(int id, String nom, String email, String motDePasse) {
        this.id = id;
        this.nom = nom;
        this.email = email;
        this.motDePasse = motDePasse;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public boolean seConnecter(String email, String mdp){
        if (this.email == null || this.motDePasse == null){
            return false;
        }
        return this.email.equals(email) && this.motDePasse.equals(mdp);
    }

    public abstract String getRole();

    @Override
    public String toString() {
        return "[" + this.getRole() + "] " + this.nom + " (" + this.email + ")";
    }


}
