package Models;

public class MembreEquipe extends Utilisateur {

    public MembreEquipe() {
        super();
    }

    public MembreEquipe(int id, String nom, String email, String motDePasse) {
        super(id, nom, email, motDePasse);
    }

    @Override
    public String getRole() {
        return "Membre d'équipe";
    }
}