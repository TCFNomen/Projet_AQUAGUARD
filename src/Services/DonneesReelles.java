package Services;

import Models.Alerte;
import Models.EtatAlerte;
import Models.Incident;
import Models.Intervention;
import Models.MesureEau;
import Models.Parametre;
import Models.Seuil;
import Models.TypeZone;
import Models.ZoneSurveillance;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Données RÉELLES : analyses physico-chimiques de 6 stations de rivières et d'estuaires françaises,
 * publiées par Hub'Eau (API « Qualité des cours d'eau », base Naïades, eaufrance), Licence Ouverte Etalab.
 *
 * Il n'existe pas de données ouvertes équivalentes pour le golfe de Gabès : ces stations françaises
 * fournissent de vraies mesures des 4 paramètres de l'application (pH, température, turbidité, conductivité),
 * environ une fois par mois depuis 2018.
 *
 * - charger() : utilise la copie fournie avec l'application (fonctionne sans Internet),
 *   ou la dernière copie téléchargée ;
 * - actualiserDepuisInternet() : télécharge les analyses les plus récentes depuis hubeau.eaufrance.fr.
 *
 * La turbidité est publiée en NFU, unité équivalente au NTU pour les valeurs.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public final class DonneesReelles {
    public static final String SOURCE = "Hub'Eau (eaufrance), API Qualité des cours d'eau, Licence Ouverte";
    private static final String API = "https://hubeau.eaufrance.fr/api/v2/qualite_rivieres/analyse_pc";
    private static final String COPIE = "hubeau_copie.csv";      // dernière copie téléchargée, dans data/

    /** Stations : code Sandre, nom affiché, description, type, priorité, latitude, longitude. */
    private static final Object[][] STATIONS = {
            {"04160400", "Sèvre Niortaise à Marans", "Marais poitevin, près de l'océan (Charente-Maritime)", TypeZone.ESTUAIRE, 5, 46.3182, -0.9719},
            {"05200200", "Adour à Urt", "Estuaire de l'Adour (Pyrénées-Atlantiques)", TypeZone.ESTUAIRE, 4, 43.4987, -1.2947},
            {"03085000", "Seine à Conflans", "Seine en aval de l'agglomération parisienne (Yvelines)", TypeZone.POINT_REJET, 5, 48.9886, 2.0829},
            {"04134700", "Loire à Montjean", "Loire moyenne, Mauges-sur-Loire (Maine-et-Loire)", TypeZone.COURS_EAU, 3, 47.3927, -0.8607},
            {"06215000", "Bevinco à Rutali", "Rivière corse au sud de Bastia (Haute-Corse)", TypeZone.COURS_EAU, 2, 42.5925, 9.3636},
            {"06850166", "Thiou à Annecy", "Sortie du lac d'Annecy, Cran-Gevrier (Haute-Savoie)", TypeZone.RESERVOIR, 2, 45.9096, 6.0986}};

    private DonneesReelles() {
    }

    /** Charge les données réelles (copie téléchargée si elle existe, sinon copie fournie avec l'application). */
    public static String charger(PersistanceService ps) throws IOException {
        File copie = new File(ps.getDossier(), COPIE);
        List<String> lignes;
        String origine;
        if (copie.exists()) {
            lignes = Files.readAllLines(copie.toPath(), StandardCharsets.UTF_8);
            origine = "copie téléchargée le " + new java.text.SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date(copie.lastModified()));
        } else {
            InputStream in = DonneesReelles.class.getResourceAsStream("donnees_hubeau.csv");
            if (in == null) {
                throw new IOException("Fichier donnees_hubeau.csv introuvable dans le dossier Services.");
            }
            lignes = new ArrayList<String>();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String l;
                while ((l = br.readLine()) != null) {
                    lignes.add(l);
                }
            }
            origine = "copie fournie avec l'application";
        }
        return ecrire(ps, lignes) + " (" + origine + ")";
    }

    /**
     * Télécharge les analyses depuis Hub'Eau (2018 à aujourd'hui), garde une copie dans data/ et charge les données.
     * À appeler hors du fil de l'interface : le téléchargement prend quelques secondes.
     */
    public static String actualiserDepuisInternet(PersistanceService ps) throws IOException {
        List<String> lignes = new ArrayList<String>();
        lignes.add("# Analyses physico-chimiques réelles - " + SOURCE);
        Pattern objet = Pattern.compile("\\{[^{}]*\\}");
        for (Object[] st : STATIONS) {
            String code = (String) st[0];
            Map<String, Map<String, Double>> parDate = new TreeMap<String, Map<String, Double>>();
            String url = API + "?code_station=" + code + "&code_parametre=1295,1301,1302,1303&date_debut_prelevement=2018-01-01"
                    + "&size=5000&fields=date_prelevement,heure_prelevement,code_parametre,resultat";
            String json = telecharger(url);
            Matcher m = objet.matcher(json);
            while (m.find()) {
                String o = m.group();
                String date = texte(o, "date_prelevement");
                String heure = texte(o, "heure_prelevement");
                String param = texte(o, "code_parametre");
                Double resultat = nombre(o, "resultat");
                if (date == null || param == null || resultat == null) {
                    continue;
                }
                String cle = date + " " + (heure == null || heure.length() < 5 ? "10:00" : heure.substring(0, 5));
                if (!parDate.containsKey(cle)) {
                    parDate.put(cle, new HashMap<String, Double>());
                }
                parDate.get(cle).put(param, resultat);
            }
            for (Map.Entry<String, Map<String, Double>> e : parDate.entrySet()) {
                Map<String, Double> v = e.getValue();
                if (v.size() == 4) {
                    lignes.add(code + ";" + e.getKey() + ";" + v.get("1302") + ";" + v.get("1301") + ";" + v.get("1295") + ";" + v.get("1303"));
                }
            }
        }
        if (lignes.size() < 10) {
            throw new IOException("Hub'Eau n'a renvoyé presque aucune analyse.");
        }
        Files.write(new File(ps.getDossier(), COPIE).toPath(), lignes, StandardCharsets.UTF_8);
        return ecrire(ps, lignes) + " (téléchargé à l'instant depuis Hub'Eau)";
    }

    /** Construit zones, mesures, seuils et alertes à partir des lignes, et les enregistre dans data/. */
    private static String ecrire(PersistanceService ps, List<String> lignes) {
        Map<String, ZoneSurveillance> zones = new HashMap<String, ZoneSurveillance>();
        ArrayList<ZoneSurveillance> listeZones = new ArrayList<ZoneSurveillance>();
        for (int i = 0; i < STATIONS.length; i++) {
            Object[] st = STATIONS[i];
            ZoneSurveillance z = new ZoneSurveillance(i + 1, (String) st[1], (String) st[2], (TypeZone) st[3], (Integer) st[4]);
            z.setCoordonnees((Double) st[5], (Double) st[6]);
            zones.put((String) st[0], z);
            listeZones.add(z);
        }

        // Seuils de référence pour des eaux de rivière (la température basse de l'hiver n'est pas une pollution)
        ArrayList<Seuil> seuils = new ArrayList<Seuil>();
        seuils.add(new Seuil(1, Parametre.PH, 6.5, 8.5));
        seuils.add(new Seuil(2, Parametre.TEMPERATURE, 0, 25));
        seuils.add(new Seuil(3, Parametre.TURBIDITE, 0, 35));
        seuils.add(new Seuil(4, Parametre.CONDUCTIVITE, 0, 1500));

        ArrayList<MesureEau> mesures = new ArrayList<MesureEau>();
        Map<ZoneSurveillance, LocalDateTime> derniere = new HashMap<ZoneSurveillance, LocalDateTime>();
        for (String l : lignes) {
            if (l.startsWith("#") || l.trim().isEmpty()) {
                continue;
            }
            String[] p = l.split(";");
            ZoneSurveillance z = zones.get(p[0]);
            if (z == null || p.length < 6) {
                continue;
            }
            try {
                double ph = Double.parseDouble(p[2]), t = Double.parseDouble(p[3]);
                double turb = Math.min(1000, Double.parseDouble(p[4])), cond = Math.min(10000, Double.parseDouble(p[5]));
                MesureEau m = new MesureEau(mesures.size() + 1, p[1], z, ph, t, turb, cond, false);
                mesures.add(m);
                LocalDateTime d = LocalDateTime.parse(p[1], MesureEau.FORMAT_DATE);
                if (!derniere.containsKey(z) || d.isAfter(derniere.get(z))) {
                    derniere.put(z, d);
                }
            } catch (RuntimeException e) {
                // ligne illisible ou valeur impossible : ignorée
            }
        }

        // Alertes : chaque valeur hors seuil ; celles des 45 derniers jours de chaque station restent à vérifier
        ArrayList<Alerte> alertes = new ArrayList<Alerte>();
        for (MesureEau m : mesures) {
            LocalDateTime d = LocalDateTime.parse(m.getDate(), MesureEau.FORMAT_DATE);
            boolean recente = ChronoUnit.DAYS.between(d, derniere.get(m.getZone())) <= 45;
            for (Seuil s : seuils) {
                double v = m.getValeur(s.getParametre());
                if (s.estDepasse(v)) {
                    alertes.add(new Alerte(alertes.size() + 1, m.getDate(), m.getZone(), s.getParametre(), v,
                            s.calculerNiveau(v), recente ? EtatAlerte.OUVERTE : EtatAlerte.VERIFIEE));
                }
            }
        }

        ps.sauvegarderZones(listeZones);
        ps.sauvegarderMesures(mesures);
        ps.sauvegarderSeuils(seuils);
        ps.sauvegarderAlertes(alertes);
        // Les incidents et interventions concernaient d'autres zones : on repart d'une liste vide
        ps.sauvegarderIncidents(new ArrayList<Incident>());
        ps.sauvegarderInterventions(new ArrayList<Intervention>());
        return listeZones.size() + " stations, " + mesures.size() + " analyses réelles, " + alertes.size() + " alertes";
    }

    private static String telecharger(String adresse) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(adresse).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setRequestProperty("Accept", "application/json");
        c.setRequestProperty("User-Agent", "Aquaguard/1.0 (projet etudiant)");
        int code = c.getResponseCode();
        if (code != 200 && code != 206) {
            throw new IOException("Hub'Eau a répondu " + code + ".");
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            char[] tampon = new char[8192];
            int n;
            while ((n = br.read(tampon)) > 0) {
                sb.append(tampon, 0, n);
            }
        }
        return sb.toString();
    }

    private static String texte(String objet, String cle) {
        Matcher m = Pattern.compile("\"" + cle + "\"\\s*:\\s*\"([^\"]*)\"").matcher(objet);
        return m.find() ? m.group(1) : null;
    }

    private static Double nombre(String objet, String cle) {
        Matcher m = Pattern.compile("\"" + cle + "\"\\s*:\\s*(-?[0-9.]+(?:[eE][-+]?[0-9]+)?)").matcher(objet);
        return m.find() ? Double.valueOf(m.group(1)) : null;
    }
}
