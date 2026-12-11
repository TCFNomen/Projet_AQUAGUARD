package Models;

public class AgentSurveillance extends Utilisateur{
    private String matricule;

    public AgentSurveillance(){
        super();
    }

    public AgentSurveillance(int id, String nom, String email, String motDePasse, String matricule) {
        super(id, nom, email, motDePasse);
        this.matricule = matricule;
    }

    public String getMatricule() {
        return this.matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    @Override
    public String getRole() {
        return "Agent de surveillance";
    }

    @Override
    public String toString() {
        return super.toString() + " - Matricule : " + this.matricule;
    }

}
