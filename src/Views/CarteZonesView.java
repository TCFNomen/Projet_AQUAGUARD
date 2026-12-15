package Views;

import Models.MesureEau;
import Models.NiveauAlerte;
import Models.Parametre;
import Models.Seuil;
import Models.ZoneSurveillance;
import Services.AlerteService;
import java.net.URL;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.concurrent.Worker;
import javafx.scene.layout.StackPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

/**
 * Carte interactive des zones de surveillance (OpenStreetMap, bibliothèque Leaflet).
 * Zoom à la molette ou avec les boutons + et -, déplacement en faisant glisser la carte.
 * Chaque zone placée (latitude et longitude) apparaît avec un symbole selon l'état de sa dernière mesure :
 * ▲ alerte, ◆ avertissement, ● normal.
 *
 * Les fichiers de la carte (carte.html, leaflet.js, leaflet.css) sont dans le dossier Views/carte ;
 * seules les tuiles du fond de carte viennent d'Internet.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class CarteZonesView {
    private final WebView vueWeb;
    private final WebEngine moteur;
    private final AlerteService alerteService;
    private boolean pageChargee = false;
    private List<ZoneSurveillance> zonesEnAttente;
    private ZoneSurveillance zoneEnAttente;
    private boolean premierAffichage = true;
    private String dernierEnvoi;
    private final javafx.animation.PauseTransition redimension = new javafx.animation.PauseTransition(javafx.util.Duration.millis(120));
    private Consumer<Integer> surZoneChoisie;
    private BiConsumer<Double, Double> surPosition;
    private boolean placement = false;
    private Double repereLat;
    private Double repereLon;

    public CarteZonesView(AlerteService alerteService) {
        this.alerteService = alerteService;
        this.vueWeb = new WebView();
        this.vueWeb.setContextMenuEnabled(false);
        this.moteur = vueWeb.getEngine();
        // Identifie l'application auprès du serveur de tuiles OpenStreetMap (règle d'utilisation d'OSM)
        moteur.setUserAgent("Aquaguard/1.0 (projet etudiant ECOCITY, JavaFX)");

        // La page appelle alert("zone:<id>") quand on clique sur un marqueur
        moteur.setOnAlert(evenement -> {
            String message = evenement.getData();
            if (message != null && message.startsWith("position:") && surPosition != null) {
                String[] p = message.substring(9).split("/");
                try {
                    surPosition.accept(Double.parseDouble(p[0]), Double.parseDouble(p[1]));
                } catch (RuntimeException e) {
                    // message inattendu : ignoré
                }
                return;
            }
            if (message != null && message.startsWith("zone:") && surZoneChoisie != null) {
                try {
                    surZoneChoisie.accept(Integer.parseInt(message.substring(5)));
                } catch (NumberFormatException e) {
                    // message inattendu : ignoré
                }
            }
        });

        moteur.getLoadWorker().stateProperty().addListener((obs, ancien, etat) -> {
            if (etat == Worker.State.SUCCEEDED) {
                pageChargee = true;
                moteur.executeScript("choisirFond(" + Theme.estSombre() + ")");
                moteur.executeScript("activerPlacement(" + placement + ")");
                envoyerRepere();
                if (zonesEnAttente != null) {
                    afficherZones(zonesEnAttente);
                }
                if (zoneEnAttente != null) {
                    selectionner(zoneEnAttente);
                }
            }
        });

        // Leaflet doit recalculer sa taille quand la carte change de dimensions (onglet affiché, fenêtre agrandie)
        vueWeb.widthProperty().addListener((o, a, n) -> recalculerTaille());
        vueWeb.heightProperty().addListener((o, a, n) -> recalculerTaille());

        URL page = CarteZonesView.class.getResource("carte/carte.html");
        if (page != null) {
            moteur.load(page.toExternalForm());
        } else {
            moteur.loadContent("<p style='font-family:sans-serif;padding:20px'>Fichiers de la carte introuvables (dossier Views/carte).</p>");
        }
    }

    /** Le composant à placer dans l'écran. */
    public StackPane getVue() {
        StackPane conteneur = new StackPane(vueWeb);
        conteneur.setMinHeight(260);
        return conteneur;
    }

    /** Action appelée avec l'identifiant de la zone cliquée sur la carte. */
    public void setSurZoneChoisie(Consumer<Integer> action) {
        this.surZoneChoisie = action;
    }

    /** Position choisie par un clic sur la carte (ou en déplaçant le repère), en mode placement. */
    public void setSurPosition(BiConsumer<Double, Double> action) {
        this.surPosition = action;
    }

    /** Mode placement (administrateur) : un clic sur la carte choisit la position d'une zone. */
    public void activerPlacement(boolean oui) {
        placement = oui;
        if (pageChargee) {
            moteur.executeScript("activerPlacement(" + oui + ")");
        }
    }

    /** Affiche le repère de la position en cours de saisie (null : le retire). */
    public void placerRepere(Double lat, Double lon) {
        repereLat = lat;
        repereLon = lon;
        envoyerRepere();
    }

    private void envoyerRepere() {
        if (pageChargee) {
            moteur.executeScript(repereLat == null || repereLon == null ? "placerRepere(null, null)"
                    : "placerRepere(" + repereLat + ", " + repereLon + ")");
        }
    }

    /** Affiche (ou met à jour) les zones placées sur la carte. */
    public void afficherZones(List<ZoneSurveillance> zones) {
        zonesEnAttente = zones;
        if (!pageChargee) {
            return;
        }
        StringBuilder json = new StringBuilder("[");
        for (ZoneSurveillance z : zones) {
            if (!z.aDesCoordonnees()) {
                continue;
            }
            if (json.length() > 1) {
                json.append(',');
            }
            String etat = etat(z);
            json.append("{\"id\":").append(z.getId())
                .append(",\"nom\":").append(texteJson(z.getNom()))
                .append(",\"lieu\":").append(texteJson(z.getLocalisation()))
                .append(",\"lat\":").append(z.getLatitude())
                .append(",\"lon\":").append(z.getLongitude())
                .append(",\"etat\":\"").append(etat).append('"')
                .append(",\"resume\":").append(texteJson(resume(z, etat)))
                .append(",\"type\":").append(texteJson(z.getType().getLibelle()))
                .append(",\"priorite\":").append(z.getPriorite())
                .append(",\"valeurs\":").append(texteJson(valeurs(z)))
                .append('}');
        }
        json.append(']');
        if (json.toString().equals(dernierEnvoi)) {
            return;   // rien n'a changé : on ne reconstruit pas les symboles (évite les saccades)
        }
        dernierEnvoi = json.toString();
        moteur.executeScript("afficherZones(" + json + ", " + premierAffichage + ")");
        premierAffichage = false;
    }

    /** Centre la carte sur une zone et ouvre sa fiche (null : ferme la fiche). */
    public void selectionner(ZoneSurveillance zone) {
        zoneEnAttente = zone;
        if (!pageChargee) {
            return;
        }
        moteur.executeScript("selectionner(" + (zone == null ? "null" : String.valueOf(zone.getId())) + ")");
    }

    /** Regroupe les changements de taille (fenêtre agrandie, onglet affiché) en un seul recalcul. */
    private void recalculerTaille() {
        redimension.setOnFinished(e -> {
            if (pageChargee) {
                moteur.executeScript("carte.invalidateSize()");
            }
        });
        redimension.playFromStart();
    }

    /** État de la dernière mesure : "alerte", "avert" ou "ok" (même règle que les seuils). */
    private String etat(ZoneSurveillance zone) {
        MesureEau m = zone.getDerniereMesure();
        if (m == null || alerteService == null) {
            return "ok";
        }
        String pire = "ok";
        for (Parametre p : Parametre.values()) {
            Seuil s = alerteService.trouverSeuil(p);
            if (s != null && s.estDepasse(m.getValeur(p))) {
                if (s.calculerNiveau(m.getValeur(p)) == NiveauAlerte.ALERTE) {
                    return "alerte";
                }
                pire = "avert";
            }
        }
        return pire;
    }

    private String resume(ZoneSurveillance zone, String etat) {
        MesureEau m = zone.getDerniereMesure();
        if (m == null) {
            return "Aucune mesure pour l'instant";
        }
        String debut = "alerte".equals(etat) ? "Alerte" : ("avert".equals(etat) ? "Avertissement" : "Dans la norme");
        return debut + " · " + ZonesMesuresView.dateLisible(m.getDate());
    }

    /** Valeurs de la dernière mesure, pour la fiche de la carte. */
    private String valeurs(ZoneSurveillance zone) {
        MesureEau m = zone.getDerniereMesure();
        if (m == null) {
            return "";
        }
        return "pH " + Saisie.format(m.getPh()) + " · " + Saisie.format(m.getTemperature()) + " °C · "
                + Saisie.format(m.getTurbidite()) + " NTU · " + Saisie.format(m.getConductivite()) + " µS/cm";
    }

    /** Texte JSON sûr : guillemets, barres obliques inverses et caractères de contrôle échappés. */
    static String texteJson(String texte) {
        if (texte == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '<': sb.append("\\u003c"); break;
                case ' ': sb.append("\\u2028"); break;
                case ' ': sb.append("\\u2029"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }
}
