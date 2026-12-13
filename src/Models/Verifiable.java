package Models;

import java.util.List;

public interface Verifiable {
    List<Alerte> verifierAnomalie(List<Seuil> seuils);
}