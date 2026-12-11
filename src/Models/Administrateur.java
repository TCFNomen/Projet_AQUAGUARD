package Models;

public class Administrateur extends Utilisateur{

    public Administrateur(){
        super();
    }

    public Administrateur(int id, String nom, String email, String motDePasse) {
        super(id, nom, email, motDePasse);
    }

    @Override
    public String getRole(){
        return "Administrateur";
    }
}
