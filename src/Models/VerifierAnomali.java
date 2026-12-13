package Models;
import java.util.ArrayList;
import java.util.List;

public class VerifierAnomali {
    @Override
    public List<Alerte> verifierAnomalie(List<Seuil> seuils) {
        ArrayList<Alerte> alertes = new ArrayList<>();
        for (Seuil seuil : seuils) {
            double valeur = getValeur(seuil.getParametre());
            if (seuil.estDepasse(valeur)) {
                NiveauAlerte niveau = seuil.calculerNiveau(valeur);
                alertes.add(new Alerte(getZone(), seuil.getParametre(), valeur, niveau));
            }
        }
        return alertes;
    }

    private double getValeur(Parametre parametre) {
        if (parametre == Parametre.PH) {
            return getPh();
        }
        if (parametre == Parametre.TEMPERATURE) {
            return getTemperature();
        }
        if (parametre == Parametre.TURBIDITE) {
            return getTurbidite();
        }
        return getConductivite();
    }
}
