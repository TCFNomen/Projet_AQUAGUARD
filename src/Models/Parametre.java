package Models;

public enum Parametre {
    PH("pH", 0, 14),
    TEMPERATURE("Température (°C)", -5, 50),
    TURBIDITE("Turbidité (NTU)", 0, 1000),
    CONDUCTIVITE("Conductivité (µS/cm)", 0, 10000);

    private final String libelle;
    private final double bornePlausibleMin;
    private final double bornePlausibleMax;

    Parametre(String libelle, double bornePlausibleMin, double bornePlausibleMax) {
        this.libelle = libelle;
        this.bornePlausibleMin = bornePlausibleMin;
        this.bornePlausibleMax = bornePlausibleMax;
    }

    public String getLibelle() {
        return libelle;
    }

    public double getBornePlausibleMin() {
        return bornePlausibleMin;
    }

    public double getBornePlausibleMax() {
        return bornePlausibleMax;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
