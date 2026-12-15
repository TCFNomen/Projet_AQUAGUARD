package Services;

import Models.Parametres;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Lit et enregistre les réglages de l'application dans data/parametres.properties.
 * Une seule instance partagée par toute l'application (ParametresService.get()).
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class ParametresService {
    private static ParametresService instance;

    private final File fichier;
    private Parametres parametres;

    public static synchronized ParametresService get() {
        if (instance == null) {
            instance = new ParametresService(new File("data", "parametres.properties"));
        }
        return instance;
    }

    public ParametresService(File fichier) {
        this.fichier = fichier;
        charger();
    }

    public Parametres getParametres() {
        return parametres;
    }

    public File getDossierDonnees() {
        return fichier.getAbsoluteFile().getParentFile();
    }

    /** Lit le fichier ; une valeur absente ou invalide garde sa valeur par défaut. */
    private void charger() {
        parametres = new Parametres();   // une valeur illisible garde sa valeur par défaut
        if (!fichier.exists()) {
            return;
        }
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(fichier)) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return;
        }
        try { parametres.setTheme(Parametres.Theme.valueOf(p.getProperty("theme", "SOMBRE"))); } catch (IllegalArgumentException e) { /* défaut */ }
        try { parametres.setTailleTexte(Parametres.TailleTexte.valueOf(p.getProperty("tailleTexte", "NORMALE"))); } catch (IllegalArgumentException e) { /* défaut */ }
        parametres.setIntroAuDemarrage(Boolean.parseBoolean(p.getProperty("introAuDemarrage", "true")));
        parametres.setAnimationsReduites(Boolean.parseBoolean(p.getProperty("animationsReduites", "false")));
        try { parametres.setProbabiliteAnomalie(Integer.parseInt(p.getProperty("probabiliteAnomalie", "30"))); } catch (IllegalArgumentException e) { /* défaut */ }
        try { parametres.setMesuresPrevision(Integer.parseInt(p.getProperty("mesuresPrevision", "12"))); } catch (IllegalArgumentException e) { /* défaut */ }
        try { parametres.setIntervalleDirectSecondes(Integer.parseInt(p.getProperty("intervalleDirectSecondes", "3"))); } catch (IllegalArgumentException e) { /* défaut */ }
    }

    public void sauvegarder() {
        Properties p = new Properties();
        p.setProperty("theme", parametres.getTheme().name());
        p.setProperty("tailleTexte", parametres.getTailleTexte().name());
        p.setProperty("introAuDemarrage", String.valueOf(parametres.isIntroAuDemarrage()));
        p.setProperty("animationsReduites", String.valueOf(parametres.isAnimationsReduites()));
        p.setProperty("probabiliteAnomalie", String.valueOf(parametres.getProbabiliteAnomalie()));
        p.setProperty("mesuresPrevision", String.valueOf(parametres.getMesuresPrevision()));
        p.setProperty("intervalleDirectSecondes", String.valueOf(parametres.getIntervalleDirectSecondes()));
        File dossier = fichier.getAbsoluteFile().getParentFile();
        if (dossier != null && !dossier.exists()) {
            dossier.mkdirs();
        }
        try (OutputStream out = new FileOutputStream(fichier)) {
            p.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), "Paramètres Aquaguard");
        } catch (IOException e) {
            System.out.println("Impossible d'enregistrer les paramètres : " + e.getMessage());
        }
    }

    /**
     * Le système est-il en mode sombre ? (Windows : registre ; macOS : réglage d'apparence).
     * Renvoie false si on ne peut pas le savoir.
     */
    public static boolean systemeEnModeSombre() {
        String os = System.getProperty("os.name", "").toLowerCase();
        try {
            Process proc;
            if (os.contains("win")) {
                proc = new ProcessBuilder("reg", "query",
                        "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                        "/v", "AppsUseLightTheme").redirectErrorStream(true).start();
            } else if (os.contains("mac")) {
                proc = new ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle").redirectErrorStream(true).start();
            } else {
                return false;
            }
            byte[] tampon = new byte[2048];
            int lus = proc.getInputStream().read(tampon);
            proc.waitFor();
            String sortie = lus > 0 ? new String(tampon, 0, lus, StandardCharsets.UTF_8) : "";
            return os.contains("win") ? sortie.contains("0x0") : sortie.trim().equalsIgnoreCase("Dark");
        } catch (Exception e) {
            return false;
        }
    }

    /** Thème effectivement utilisé (Automatique suit le système). */
    public boolean themeSombre() {
        switch (parametres.getTheme()) {
            case SOMBRE:
                return true;
            case CLAIR:
                return false;
            default:
                return systemeEnModeSombre();
        }
    }
}
