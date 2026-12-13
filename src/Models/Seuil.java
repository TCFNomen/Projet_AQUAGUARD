package Models;

public class Seuil {
    private int id;
    private Parametre parametre;
    private double valeurMin;
    private double valeurMax;

    public Seuil(int id, Parametre parametre, double valeurMin, double valeurMax) {
        verifier(parametre, valeurMin, valeurMax);
        this.id = id;
        this.parametre = parametre;
        this.valeurMin = valeurMin;
        this.valeurMax = valeurMax;
    }

    // Contrôle de validité, utilisé par le constructeur ET par setValeurs
    private static void verifier(Parametre parametre, double min, double max) {
        if (parametre == null) {
            throw new IllegalArgumentException("Le paramètre est obligatoire.");
        }
        if (Double.isNaN(min) || Double.isNaN(max)) {
            throw new IllegalArgumentException("Les valeurs doivent être des nombres valides.");
        }
        if (min >= max) {
            throw new IllegalArgumentException("La valeur minimale doit être inférieure à la valeur maximale.");
        }
        if (min < parametre.getBornePlausibleMin() || max > parametre.getBornePlausibleMax()) {
            throw new IllegalArgumentException("Pour " + parametre.getLibelle()
                    + ", les valeurs doivent rester entre " + parametre.getBornePlausibleMin()
                    + " et " + parametre.getBornePlausibleMax() + ".");
        }
    }

    // true si la valeur sort de la plage autorisée [min ; max]
    public boolean estDepasse(double valeur) {
        return valeur < valeurMin || valeur > valeurMax;
    }

    // À appeler seulement si estDepasse(valeur) est vrai
    public NiveauAlerte calculerNiveau(double valeur) {
        double amplitude = valeurMax - valeurMin;
        double ecart;
        if (valeur < valeurMin) {
            ecart = valeurMin - valeur;
        } else {
            ecart = valeur - valeurMax;
        }
        if (ecart <= 0.10 * amplitude) {
            return NiveauAlerte.AVERTISSEMENT;
        }
        return NiveauAlerte.ALERTE;
    }

    public void setValeurs(double min, double max) {
        verifier(this.parametre, min, max);
        this.valeurMin = min;
        this.valeurMax = max;
    }

    public int getId() {
        return id;
    }

    public Parametre getParametre() {
        return parametre;
    }

    public double getValeurMin() {
        return valeurMin;
    }

    public double getValeurMax() {
        return valeurMax;
    }

    @Override
    public String toString() {
        return parametre.getLibelle() + " : [" + valeurMin + " ; " + valeurMax + "]";
    }
}