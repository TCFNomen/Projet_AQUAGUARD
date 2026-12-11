package Models;

public class ResponsableEnvironnemental extends Utilisateur {

    public ResponsableEnvironnemental() {
        super();
    }

    public ResponsableEnvironnemental(int id, String nom, String email, String motDePasse) {
        super(id, nom, email, motDePasse);
    }

    @Override
    public String getRole() {
        return "Responsable environnemental";
    }
}