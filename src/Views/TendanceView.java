package Views;

import Models.Alerte;
import Models.MesureEau;
import Models.Parametre;
import Models.Parametres;
import Models.Prevision;
import Models.Seuil;
import Models.ZoneSurveillance;
import Services.AlerteService;
import Services.ParametresService;
import Services.PrevisionService;
import Services.ZoneService;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Écran « Tendance et prévision » : courbe des 30 dernières mesures d'une zone, plage normale,
 * prévision par régression (PrevisionService) et phrase qui prévient avant le dépassement.
 * Le mode direct simule un capteur qui dérive, pour voir la prévision se recalculer.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class TendanceView {
    private static final int PASSE = 30;

    private final ZoneService zoneService;
    private final AlerteService alerteService;
    private final PrevisionService previsionService = new PrevisionService();

    private ComboBox<ZoneSurveillance> choixZone;
    private Parametre parametre = Parametre.PH;
    private GraphiquePrevision graphique;
    private Label lblPrevision, lblPrecision, lblDerniere, lblTendance, lblFiabilite, lblVide;
    private HBox bandeau;
    private Button btnDirect;
    private Timeline direct;

    public TendanceView(ZoneService zoneService, AlerteService alerteService) {
        this.zoneService = zoneService;
        this.alerteService = alerteService;
    }

    public Node getVue() {
        choixZone = new ComboBox<ZoneSurveillance>();
        choixZone.getItems().addAll(zoneService.getZones());
        if (!choixZone.getItems().isEmpty()) {
            choixZone.getSelectionModel().selectFirst();
        }
        choixZone.setOnAction(e -> rafraichir());
        choixZone.setAccessibleText("Zone");
        choixZone.setPrefWidth(240);
        choixZone.setMinWidth(140);

        // Choix du paramètre : contrôle segmenté
        ToggleGroup groupe = new ToggleGroup();
        HBox segments = new HBox(2);
        segments.setStyle("-fx-background-color: -ag-bouton; -fx-background-radius: 999; -fx-padding: 2;");
        String[] noms = {"pH", "Température", "Turbidité", "Conductivité"};
        Parametre[] params = {Parametre.PH, Parametre.TEMPERATURE, Parametre.TURBIDITE, Parametre.CONDUCTIVITE};
        for (int i = 0; i < noms.length; i++) {
            final Parametre p = params[i];
            ToggleButton b = new ToggleButton(noms[i]);
            b.setToggleGroup(groupe);
            b.setSelected(p == parametre);
            styleSegment(b);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.selectedProperty().addListener((o, a, n) -> styleSegment(b));
            b.setOnAction(e -> {
                if (!b.isSelected()) {
                    b.setSelected(true);
                }
                parametre = p;
                rafraichir();
            });
            segments.getChildren().add(b);
        }

        btnDirect = new Button("Lancer le direct");
        btnDirect.setOnAction(e -> basculerDirect());
        btnDirect.setMinWidth(Region.USE_PREF_SIZE);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label lblZone = new Label("Zone");
        lblZone.setStyle("-fx-text-fill: -ag-encre;");
        lblZone.setMinWidth(Region.USE_PREF_SIZE);
        segments.setMinWidth(Region.USE_PREF_SIZE);
        HBox barre = new HBox(10, lblZone, choixZone, segments, espace, btnDirect);
        barre.setAlignment(Pos.CENTER_LEFT);

        // Bandeau de prévision
        lblPrevision = new Label();
        lblPrevision.getStyleClass().add("prevision-texte");
        lblPrevision.setWrapText(true);
        lblPrecision = new Label();
        lblPrecision.getStyleClass().add("aide-reglage");
        lblPrecision.setWrapText(true);
        bandeau = new HBox(10, new VBox(3, lblPrevision, lblPrecision));
        bandeau.getStyleClass().add("bandeau-prevision");

        graphique = new GraphiquePrevision();
        lblVide = new Label("Pas encore assez de mesures pour cette zone : lancez le direct ou simulez des mesures.");
        lblVide.getStyleClass().add("aide-reglage");
        Label legende = new Label("Trait plein : mesures (point corail = hors seuil)    Tirets : prévision    Bande verte : plage normale");
        legende.getStyleClass().add("aide-reglage");
        VBox boiteGraphique = new VBox(6, graphique, lblVide, legende);
        boiteGraphique.getStyleClass().add("boite");
        boiteGraphique.setPadding(new Insets(12, 14, 10, 14));
        VBox.setVgrow(graphique, Priority.ALWAYS);
        VBox.setVgrow(boiteGraphique, Priority.ALWAYS);

        // Trois chiffres
        lblDerniere = new Label("—");
        lblTendance = new Label("—");
        lblFiabilite = new Label("—");
        GridPane chiffres = new GridPane();
        chiffres.getStyleClass().add("boite");
        chiffres.add(chiffre("Dernière mesure", lblDerniere), 0, 0);
        chiffres.add(chiffre("Tendance", lblTendance), 1, 0);
        chiffres.add(chiffre("Fiabilité de la prévision", lblFiabilite), 2, 0);
        for (int i = 0; i < 3; i++) {
            javafx.scene.layout.ColumnConstraints c = new javafx.scene.layout.ColumnConstraints();
            c.setPercentWidth(100 / 3.0);
            chiffres.getColumnConstraints().add(c);
        }

        Label explication = new Label("Comment c'est calculé : une droite de régression (moindres carrés) passe au plus près des "
                + "dernières mesures ; on la prolonge pour voir quand elle croise un seuil. Simulation : une mesure toutes les 5 minutes.");
        explication.getStyleClass().add("aide-reglage");
        explication.setWrapText(true);

        Label titre = new Label("Tendance et prévision");
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");

        VBox page = new VBox(12, titre, barre, bandeau, boiteGraphique, chiffres, explication);
        page.setPadding(new Insets(20, 24, 20, 24));

        // Arrêter le direct quand on quitte l'écran
        page.sceneProperty().addListener((o, a, scene) -> {
            if (scene == null) {
                arreterDirect();
            }
        });
        rafraichir();
        return page;
    }

    private void styleSegment(ToggleButton b) {
        b.setStyle(b.isSelected()
                ? "-fx-background-color: -ag-segment-actif; -fx-background-radius: 999; -fx-text-fill: -ag-encre; -fx-font-weight: bold; -fx-padding: 4 14 4 14;"
                : "-fx-background-color: transparent; -fx-background-radius: 999; -fx-text-fill: -ag-encre; -fx-padding: 4 14 4 14;");
    }

    private VBox chiffre(String libelle, Label valeur) {
        Label l = new Label(libelle);
        l.getStyleClass().add("chiffre-libelle");
        valeur.getStyleClass().add("chiffre-valeur");
        VBox v = new VBox(2, l, valeur);
        v.setPadding(new Insets(10, 16, 10, 16));
        return v;
    }

    // ---------- Mode direct : un capteur simulé qui dérive ----------

    private void basculerDirect() {
        if (direct != null && direct.getStatus() == Animation.Status.RUNNING) {
            arreterDirect();
            return;
        }
        int secondes = ParametresService.get().getParametres().getIntervalleDirectSecondes();
        direct = new Timeline(new KeyFrame(Duration.seconds(secondes), e -> mesureDirect()));
        direct.setCycleCount(Animation.INDEFINITE);
        direct.play();
        mesureDirect();
        btnDirect.setText("Arrêter le direct");
        btnDirect.getStyleClass().add("bouton-principal");
    }

    private void arreterDirect() {
        if (direct != null) {
            direct.stop();
        }
        if (btnDirect != null) {
            btnDirect.setText("Lancer le direct");
            btnDirect.getStyleClass().remove("bouton-principal");
        }
    }

    /** Une mesure du capteur : le paramètre affiché dérive lentement vers son seuil haut. */
    void mesureDirect() {
        ZoneSurveillance zone = choixZone.getValue();
        if (zone == null) {
            arreterDirect();
            return;
        }
        MesureEau m = zoneService.simulerMesureEnDerive(zone, parametre, derive(parametre));
        if (alerteService != null) {
            List<Alerte> nouvelles = alerteService.verifierEtEnregistrer(m);
            if (!nouvelles.isEmpty() && zoneService.getPersistanceService() != null) {
                zoneService.getPersistanceService().sauvegarderAlertes(alerteService.getAlertes());
            }
        }
        rafraichir();
    }

    static double derive(Parametre p) {
        switch (p) {
            case PH: return 0.03;
            case TEMPERATURE: return 0.08;
            case TURBIDITE: return 0.6;
            default: return 25;
        }
    }

    // ---------- Affichage ----------

    void rafraichir() {
        ZoneSurveillance zone = choixZone.getValue();
        List<MesureEau> toutes = zone == null ? new ArrayList<MesureEau>() : zoneService.getMesuresParZone(zone);
        List<MesureEau> recentes = toutes.subList(Math.max(0, toutes.size() - PASSE), toutes.size());
        List<Double> valeurs = new ArrayList<Double>();
        for (MesureEau m : recentes) {
            valeurs.add(m.getValeur(parametre));
        }
        Seuil seuil = alerteService != null ? alerteService.trouverSeuil(parametre) : null;
        Parametres reglages = ParametresService.get().getParametres();
        Prevision p = previsionService.prevoir(recentes, parametre, seuil, reglages.getMesuresPrevision());
        String unite = unite(parametre);
        int dec = (parametre == Parametre.CONDUCTIVITE) ? 0 : 1;
        graphique.setDonnees(valeurs, seuil, p, unite, dec);
        lblVide.setVisible(valeurs.size() < 3);
        lblVide.setManaged(valeurs.size() < 3);

        bandeau.getStyleClass().removeAll("bandeau-prevision-normal", "bandeau-prevision-avert", "bandeau-prevision-alerte");
        lblPrevision.getStyleClass().removeAll("prevision-normal", "prevision-avert", "prevision-alerte");
        String u = unite.isEmpty() ? "" : " " + unite;
        if (p == null) {
            lblPrevision.setText("Il faut au moins 3 mesures pour calculer une tendance.");
            lblPrecision.setText("");
            appliquerNiveau("normal");
            lblDerniere.setText(valeurs.isEmpty() ? "—" : nombre(valeurs.get(valeurs.size() - 1), dec) + u);
            lblTendance.setText("—");
            lblFiabilite.setText("—");
            return;
        }
        String le = article(parametre);
        if (p.isDejaHorsSeuil()) {
            lblPrevision.setText(Character.toUpperCase(le.charAt(0)) + le.substring(1) + " est déjà hors de la plage normale ("
                    + nombre(p.getDerniereValeur(), dec) + u + ").");
        } else if (p.getSeuilFranchi() != null) {
            int min = p.getMinutesAvantFranchissement();
            String quand = min < 60 ? "environ " + Math.max(5, Math.round(min / 5.0f) * 5) + " minutes" : "environ " + GraphiquePrevision.duree(min);
            if (p.isAncienne()) {
                // analyses espacées : la prévision part de la dernière analyse, pas de maintenant
                lblPrevision.setText("À ce rythme, " + le + " dépasserait " + nombre(p.getSeuilFranchi(), dec) + u + " " + quand
                        + " après la dernière analyse (" + p.getDateDerniere().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ").");
            } else {
                lblPrevision.setText(min <= 60
                        ? "À ce rythme, " + le + " dépassera " + nombre(p.getSeuilFranchi(), dec) + u + " dans " + quand + "."
                        : "Dépassement possible de " + nombre(p.getSeuilFranchi(), dec) + u + " dans " + quand + ", à surveiller.");
            }
        } else {
            lblPrevision.setText("Aucun dépassement prévu dans les " + (p.getMinutesParMesure() > 60 ? "prochaines analyses" : "prochaines heures")
                    + " : " + le + " reste dans la plage normale.");
        }
        lblPrecision.setText("Prévision calculée sur les " + p.getNombreMesures() + " dernières mesures. Elle suppose que la tendance "
                + "continue : à vérifier sur le terrain.");
        appliquerNiveau(p.getNiveau() == Prevision.Niveau.ALERTE ? "alerte" : (p.getNiveau() == Prevision.Niveau.AVERTISSEMENT ? "avert" : "normal"));
        lblDerniere.setText(nombre(p.getDerniereValeur(), dec) + u);
        // pente par mesure convertie en pente par heure (capteur) ou par mois (analyses mensuelles)
        boolean espace = p.getMinutesParMesure() >= 24 * 60;
        double parPeriode = p.getPente() * ((espace ? 30.44 * 1440 : 60.0) / p.getMinutesParMesure());
        lblTendance.setText((parPeriode >= 0 ? "+" : "−") + nombre(Math.abs(parPeriode), dec + 1) + u + (espace ? " par mois" : " par heure"));
        lblFiabilite.setText(p.fiabiliteTexte() + " (r² = " + nombre(p.getR2(), 2) + ")");
    }

    private void appliquerNiveau(String niveau) {
        bandeau.getStyleClass().add("bandeau-prevision-" + niveau);
        lblPrevision.getStyleClass().add("prevision-" + niveau);
    }

    private static String nombre(double v, int dec) {
        return String.format(Locale.FRENCH, "%." + dec + "f", v);
    }

    static String unite(Parametre p) {
        switch (p) {
            case TEMPERATURE: return "°C";
            case TURBIDITE: return "NTU";
            case CONDUCTIVITE: return "µS/cm";
            default: return "";
        }
    }

    static String article(Parametre p) {
        switch (p) {
            case PH: return "le pH";
            case TEMPERATURE: return "la température";
            case TURBIDITE: return "la turbidité";
            default: return "la conductivité";
        }
    }
}
