package Views;

import java.util.regex.Pattern;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;

/**
 * Contrôles de saisie communs aux formulaires.
 * - champ numérique : seuls les chiffres, un signe et une virgule (ou un point) peuvent être tapés ;
 * - vérification pendant la frappe : le champ passe en rouge avec le message de l'erreur.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public final class Saisie {
    private static final Pattern NOMBRE_EN_COURS = Pattern.compile("-?\\d{0,7}([.,]\\d{0,6})?");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");
    public static final String INVALIDE = "champ-invalide";

    private Saisie() {
    }

    /** N'accepte que la frappe d'un nombre décimal (signe autorisé si negatif = true). */
    public static void nombre(TextField champ, boolean negatif) {
        champ.setTextFormatter(new TextFormatter<String>(changement -> {
            String texte = changement.getControlNewText();
            if (!negatif && texte.startsWith("-")) {
                return null;
            }
            return NOMBRE_EN_COURS.matcher(texte).matches() ? changement : null;
        }));
    }

    /** Lit un nombre (virgule ou point) ; null si le champ est vide ou incomplet. */
    public static Double lire(TextInputControl champ) {
        String t = champ.getText() == null ? "" : champ.getText().trim().replace(',', '.');
        if (t.isEmpty() || t.equals("-") || t.equals(".") || t.endsWith(".")) {
            return null;
        }
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Met le champ en erreur (bordure rouge + message au survol), ou l'en sort si message est null. */
    public static void erreur(TextInputControl champ, String message) {
        champ.getStyleClass().remove(INVALIDE);
        if (message == null) {
            champ.setTooltip(null);
            return;
        }
        champ.getStyleClass().add(INVALIDE);
        champ.setTooltip(new Tooltip(message));
    }

    /** Vérifie un champ numérique entre min et max et met à jour l'affichage ; renvoie le message d'erreur. */
    public static String verifierNombre(TextField champ, String nom, double min, double max, boolean obligatoire) {
        String texte = champ.getText() == null ? "" : champ.getText().trim();
        String message = null;
        if (texte.isEmpty()) {
            message = obligatoire ? "Le champ « " + nom + " » est obligatoire." : null;
        } else {
            Double v = lire(champ);
            if (v == null) {
                message = "Le champ « " + nom + " » doit être un nombre, par exemple " + format(min + (max - min) / 4) + ".";
            } else if (v < min || v > max) {
                message = nom + " : la valeur doit être comprise entre " + format(min) + " et " + format(max) + ".";
            }
        }
        erreur(champ, message);
        return message;
    }

    /** Message d'erreur d'un email, ou null s'il est correct. */
    public static String verifierEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "L'email est obligatoire.";
        }
        if (!EMAIL.matcher(email.trim()).matches()) {
            return "Email invalide : il doit ressembler à nom@domaine.tn.";
        }
        return null;
    }

    /** Les données sont enregistrées dans des fichiers séparés par « ; » : ce caractère est refusé. */
    public static String verifierTexte(String texte, String nom, int longueurMax, boolean obligatoire) {
        String t = texte == null ? "" : texte.trim();
        if (t.isEmpty()) {
            return obligatoire ? "Le champ « " + nom + " » est obligatoire." : null;
        }
        if (t.contains(";")) {
            return "Le champ « " + nom + " » ne doit pas contenir le caractère « ; ».";
        }
        if (t.length() > longueurMax) {
            return "Le champ « " + nom + " » est trop long (" + longueurMax + " caractères au plus).";
        }
        return null;
    }

    /** Affiche un message d'état coloré (erreur en corail, succès en lagune). */
    public static void message(Label l, String texte, boolean ok) {
        l.getStyleClass().removeAll("message-ok", "message-erreur");
        l.getStyleClass().add(ok ? "message-ok" : "message-erreur");
        l.setText(texte == null ? "" : texte);
    }

    /** Nombre au format français, sans zéros inutiles (6,5 ; 2 500). */
    public static String format(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) {
            return String.format(java.util.Locale.FRANCE, "%,d", (long) Math.rint(v)).replace(' ', ' ').replace(' ', ' ');
        }
        String s = String.format(java.util.Locale.FRANCE, "%.2f", v);
        while (s.endsWith("0")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
