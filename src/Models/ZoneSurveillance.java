package Models;

import java.util.ArrayList;

/**
 * Zone de surveillance (plage, lagune, point de rejet, réservoir).
 * Une zone possède plusieurs mesures d'eau (composition 1 - 0..*).
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class ZoneSurveillance {
    public static final int PRIORITE_MIN = 1;
    public static final int PRIORITE_MAX = 5;

    private int id;
    private String nom;
    private String localisation;
    private TypeZone type;
    private int priorite;
    private ArrayList<MesureEau> mesures;
    // Position sur la carte (null = zone pas encore placée)
    private Double latitude;
    private Double longitude;

    public ZoneSurveillance() {
        this.mesures = new ArrayList<MesureEau>();
        this.type = TypeZone.PLAGE;
        this.priorite = PRIORITE_MIN;
    }

    public ZoneSurveillance(int id, String nom, String localisation, TypeZone type, int priorite) {
        this();
        this.id = id;
        setNom(nom);
        setLocalisation(localisation);
        setType(type);
        setPriorite(priorite);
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
        if (nom == null || nom.trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom de la zone est obligatoire.");
        }
        if (nom.contains(";")) {
            throw new IllegalArgumentException("Le nom de la zone ne doit pas contenir le caractère « ; ».");
        }
        this.nom = nom.trim();
    }

    public String getLocalisation() {
        return localisation;
    }

    public void setLocalisation(String localisation) {
        if (localisation == null) {
            this.localisation = "";
        } else {
            // Le « ; » sert de séparateur dans les fichiers de sauvegarde.
            this.localisation = localisation.trim().replace(";", ",");
        }
    }

    public TypeZone getType() {
        return type;
    }

    public void setType(TypeZone type) {
        if (type == null) {
            throw new IllegalArgumentException("Le type de zone est obligatoire.");
        }
        this.type = type;
    }

    public int getPriorite() {
        return priorite;
    }

    public void setPriorite(int priorite) {
        if (priorite < PRIORITE_MIN || priorite > PRIORITE_MAX) {
            throw new IllegalArgumentException(
                    "La priorité doit être comprise entre " + PRIORITE_MIN + " et " + PRIORITE_MAX + ".");
        }
        this.priorite = priorite;
    }

    /** Ajoute une mesure à la zone et rattache la mesure à cette zone. */
    public void ajouterMesure(MesureEau m) {
        if (m == null) {
            return;
        }
        if (!mesures.contains(m)) {
            mesures.add(m);
        }
        if (m.getZone() != this) {
            m.setZone(this);
        }
    }

    public void retirerMesure(MesureEau m) {
        mesures.remove(m);
    }

    /** Retourne une copie de la liste pour protéger la collection interne. */
    public ArrayList<MesureEau> getMesures() {
        return new ArrayList<MesureEau>(mesures);
    }

    public int getNombreMesures() {
        return mesures.size();
    }

    /** Dernière mesure enregistrée, ou null si la zone n'a encore aucune mesure. */
    public MesureEau getDerniereMesure() {
        if (mesures.isEmpty()) {
            return null;
        }
        return mesures.get(mesures.size() - 1);
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    /** Indique si la zone peut être affichée sur la carte. */
    public boolean aDesCoordonnees() {
        return latitude != null && longitude != null;
    }

    /**
     * Place la zone sur la carte. Les deux valeurs vont ensemble : toutes deux null pour retirer la position.
     * @throws IllegalArgumentException si une seule valeur est donnée ou si elle est hors limites
     */
    public void setCoordonnees(Double latitude, Double longitude) {
        verifierCoordonnees(latitude, longitude);
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** Vérifie une position sans modifier de zone (utilisé avant d'ajouter ou de modifier). */
    public static void verifierCoordonnees(Double latitude, Double longitude) {
        if (latitude == null && longitude == null) {
            return;
        }
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Indiquez la latitude et la longitude, ou laissez les deux vides.");
        }
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("La latitude doit être comprise entre -90 et 90.");
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("La longitude doit être comprise entre -180 et 180.");
        }
    }

    @Override
    public String toString() {
        return nom + " (" + type.getLibelle() + ") - priorité " + priorite;
    }
}
