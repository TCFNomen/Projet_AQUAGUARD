package Models;

/**
 * Types de zones de surveillance gérées par AQUAGUARD.
 * Chaque valeur possède un libellé lisible pour l'affichage JavaFX.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public enum TypeZone {
    PLAGE("Plage"),
    LAGUNE("Lagune"),
    POINT_REJET("Point de rejet"),
    RESERVOIR("Réservoir"),
    COURS_EAU("Cours d'eau"),
    ESTUAIRE("Estuaire");

    private final String libelle;

    TypeZone(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
