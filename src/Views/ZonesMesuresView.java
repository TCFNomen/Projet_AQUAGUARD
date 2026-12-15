package Views;

import Models.Alerte;
import Models.MesureEau;
import Models.NiveauAlerte;
import Models.TypeZone;
import Models.Utilisateur;
import Models.ZoneSurveillance;
import Services.AlerteService;
import Services.ZoneService;
import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Écran « Zones & mesures » :
 * - liste et recherche des zones de surveillance ;
 * - gestion des zones (ajout, modification, suppression) pour l'administrateur ;
 * - formulaire de saisie d'une mesure et bouton « Simuler » ;
 * - historique des mesures de la zone sélectionnée ;
 * - après chaque mesure, vérification des seuils (interface Verifiable) et création des alertes.
 *
 * Intégration : dans NavigationView,
 * setContenuCentral(new ZonesMesuresView(zoneService, alerteService, utilisateur).getVue()).
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class ZonesMesuresView {
    private ZoneService zoneService;
    private AlerteService alerteService;
    private Utilisateur utilisateurConnecte;

    private ListView<ZoneSurveillance> listeZones;
    private TableView<MesureEau> tableMesures;
    private Label lblZoneSelectionnee;
    private Label lblMessage;

    // Formulaire de zone (administrateur)
    private TextField champNomZone;
    private TextField champLocalisation;
    private ComboBox<TypeZone> comboType;
    private Spinner<Integer> spinnerPriorite;
    private TextField champLatitude;
    private TextField champLongitude;

    // Carte interactive des zones (onglet « Carte »)
    private CarteZonesView carte;

    // Formulaire de mesure
    private TextField champPh;
    private TextField champTemperature;
    private TextField champTurbidite;
    private TextField champConductivite;

    public ZonesMesuresView(ZoneService zoneService, AlerteService alerteService, Utilisateur utilisateurConnecte) {
        this.zoneService = zoneService;
        this.alerteService = alerteService;
        this.utilisateurConnecte = utilisateurConnecte;
    }

    public ZonesMesuresView(ZoneService zoneService, Utilisateur utilisateurConnecte) {
        this(zoneService, null, utilisateurConnecte);
    }

    private boolean estAdministrateur() {
        return utilisateurConnecte != null && "Administrateur".equals(utilisateurConnecte.getRole());
    }

    private boolean peutSaisirMesures() {
        return utilisateurConnecte != null
                && ("Agent de surveillance".equals(utilisateurConnecte.getRole()) || estAdministrateur());
    }

    public VBox getVue() {
        Label titre = new Label("Zones de surveillance & mesures");
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");

        lblMessage = new Label();
        lblMessage.setWrapText(true);
        lblMessage.setMinHeight(Region.USE_PREF_SIZE);

        // À droite : les mesures de la zone, et la carte de toutes les zones dans un second onglet
        carte = new CarteZonesView(alerteService);
        carte.setSurZoneChoisie(id -> {
            ZoneSurveillance z = zoneService.trouverZoneParId(id);
            if (z != null) {
                listeZones.getSelectionModel().select(z);
                listeZones.scrollTo(z);
            }
        });
        TabPane onglets = new TabPane();
        onglets.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        onglets.getTabs().add(new Tab("Mesures", creerPanneauMesures()));
        Label aideCarte = new Label("Zoom : molette ou + / −. Déplacement : faire glisser. Clic sur un symbole : choisir la zone.");
        aideCarte.setStyle("-fx-text-fill: -ag-texte-2;");
        aideCarte.setWrapText(true);
        aideCarte.setMinHeight(Region.USE_PREF_SIZE);
        VBox panneauCarte = new VBox(8, aideCarte, carte.getVue());
        VBox.setVgrow(panneauCarte.getChildren().get(1), Priority.ALWAYS);
        panneauCarte.setPadding(new Insets(8, 0, 0, 0));
        onglets.getTabs().add(new Tab("Carte", panneauCarte));
        HBox.setHgrow(onglets, Priority.ALWAYS);

        HBox contenu = new HBox(15, creerPanneauZones(), onglets);
        VBox.setVgrow(contenu, Priority.ALWAYS);

        VBox conteneur = new VBox(12, titre, lblMessage, contenu);
        conteneur.setPadding(new Insets(20));

        rafraichirZones(zoneService.getZones());
        if (!listeZones.getItems().isEmpty()) {
            listeZones.getSelectionModel().selectFirst();
        }
        return conteneur;
    }

    // ===================== Panneau de gauche : zones =====================

    private VBox creerPanneauZones() {
        Label sousTitre = new Label("Zones suivies");
        sousTitre.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        TextField champRecherche = new TextField();
        champRecherche.setPromptText("Rechercher une zone...");
        Button btnRechercher = new Button("Chercher");
        Button btnToutes = new Button("Tout");
        btnRechercher.setMinWidth(Region.USE_PREF_SIZE);
        btnToutes.setMinWidth(Region.USE_PREF_SIZE);
        HBox barreRecherche = new HBox(8, champRecherche, btnRechercher, btnToutes);
        HBox.setHgrow(champRecherche, Priority.ALWAYS);

        btnRechercher.setOnAction(e -> rafraichirZones(zoneService.rechercherZones(champRecherche.getText())));
        btnToutes.setOnAction(e -> {
            champRecherche.clear();
            rafraichirZones(zoneService.getZones());
        });

        listeZones = new ListView<ZoneSurveillance>();
        listeZones.setPrefHeight(220);
        VBox.setVgrow(listeZones, Priority.ALWAYS);
        listeZones.getSelectionModel().selectedItemProperty().addListener(
                (obs, ancienne, nouvelle) -> afficherZone(nouvelle));

        VBox panneau = new VBox(10, sousTitre, barreRecherche, listeZones);
        if (estAdministrateur()) {
            panneau.getChildren().add(creerFormulaireZone());
        }
        panneau.setPrefWidth(330);
        panneau.setMinWidth(300);
        return panneau;
    }

    private TitledPane creerFormulaireZone() {
        champNomZone = new TextField();
        champNomZone.setPromptText("Nom de la zone");
        champLocalisation = new TextField();
        champLocalisation.setPromptText("Localisation descriptive");
        comboType = new ComboBox<TypeZone>();
        comboType.getItems().addAll(TypeZone.values());
        comboType.setValue(TypeZone.PLAGE);
        spinnerPriorite = new Spinner<Integer>(ZoneSurveillance.PRIORITE_MIN, ZoneSurveillance.PRIORITE_MAX, 3);

        GridPane grille = new GridPane();
        grille.setHgap(8);
        grille.setVgap(8);
        grille.addRow(0, new Label("Nom :"), champNomZone);
        grille.addRow(1, new Label("Localisation :"), champLocalisation);
        grille.addRow(2, new Label("Type :"), comboType);
        grille.addRow(3, new Label("Priorité (1-5) :"), spinnerPriorite);
        champLatitude = new TextField();
        champLatitude.setPromptText("ex. 33,905 (facultatif)");
        champLongitude = new TextField();
        champLongitude.setPromptText("ex. 10,115 (facultatif)");
        grille.addRow(4, new Label("Latitude :"), champLatitude);
        grille.addRow(5, new Label("Longitude :"), champLongitude);

        Button btnAjouter = new Button("Ajouter");
        Button btnModifier = new Button("Modifier");
        Button btnSupprimer = new Button("Supprimer");
        btnSupprimer.setStyle("-fx-background-color: #C8413A; -fx-text-fill: white;");
        HBox boutons = new HBox(8, btnAjouter, btnModifier, btnSupprimer);

        btnAjouter.setOnAction(e -> ajouterZone());
        btnModifier.setOnAction(e -> modifierZone());
        btnSupprimer.setOnAction(e -> supprimerZone());

        TitledPane panneau = new TitledPane("Gérer les zones (administrateur)", new VBox(10, grille, boutons));
        panneau.setExpanded(true);
        return panneau;
    }

    private void ajouterZone() {
        try {
            ZoneSurveillance z = zoneService.ajouterZone(champNomZone.getText(), champLocalisation.getText(),
                    comboType.getValue(), spinnerPriorite.getValue(),
                    lireCoordonnee(champLatitude, "latitude"), lireCoordonnee(champLongitude, "longitude"));
            rafraichirZones(zoneService.getZones());
            listeZones.getSelectionModel().select(z);
            viderFormulaireZone();
            afficherSucces("Zone « " + z.getNom() + " » ajoutée.");
        } catch (IllegalArgumentException ex) {
            afficherErreur(ex.getMessage());
        }
    }

    private void modifierZone() {
        ZoneSurveillance z = listeZones.getSelectionModel().getSelectedItem();
        if (z == null) {
            afficherErreur("Sélectionnez une zone à modifier.");
            return;
        }
        try {
            zoneService.modifierZone(z, champNomZone.getText(), champLocalisation.getText(),
                    comboType.getValue(), spinnerPriorite.getValue(),
                    lireCoordonnee(champLatitude, "latitude"), lireCoordonnee(champLongitude, "longitude"));
            rafraichirZones(zoneService.getZones());
            listeZones.getSelectionModel().select(z);
            afficherSucces("Zone « " + z.getNom() + " » modifiée.");
        } catch (IllegalArgumentException ex) {
            afficherErreur(ex.getMessage());
        }
    }

    private void supprimerZone() {
        ZoneSurveillance z = listeZones.getSelectionModel().getSelectedItem();
        if (z == null) {
            afficherErreur("Sélectionnez une zone à supprimer.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Supprimer la zone « " + z.getNom() + " » et ses " + z.getNombreMesures() + " mesure(s) ?",
                ButtonType.YES, ButtonType.NO);
        confirmation.setTitle("Confirmation");
        confirmation.setHeaderText(null);
        confirmation.showAndWait().ifPresent(reponse -> {
            if (reponse == ButtonType.YES) {
                zoneService.supprimerZone(z.getId());
                rafraichirZones(zoneService.getZones());
                viderFormulaireZone();
                afficherSucces("Zone supprimée.");
            }
        });
    }

    private void viderFormulaireZone() {
        champNomZone.clear();
        champLocalisation.clear();
        comboType.setValue(TypeZone.PLAGE);
        spinnerPriorite.getValueFactory().setValue(3);
        champLatitude.clear();
        champLongitude.clear();
    }

    /** Lit une coordonnée facultative (vide = pas de position ; virgule ou point acceptés). */
    private Double lireCoordonnee(TextField champ, String nom) {
        String texte = champ.getText() == null ? "" : champ.getText().trim().replace(",", ".");
        if (texte.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(texte);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("La " + nom + " doit être un nombre, par exemple 33,905.");
        }
    }

    // ===================== Panneau de droite : mesures =====================

    private VBox creerPanneauMesures() {
        lblZoneSelectionnee = new Label("Aucune zone sélectionnée");
        lblZoneSelectionnee.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        tableMesures = new TableView<MesureEau>();
        tableMesures.setPlaceholder(new Label("Aucune mesure pour cette zone."));
        tableMesures.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tableMesures.getColumns().add(creerColonne("Date", "date", 120));
        tableMesures.getColumns().add(creerColonne("pH", "ph", 45));
        tableMesures.getColumns().add(creerColonne("T (°C)", "temperature", 55));
        tableMesures.getColumns().add(creerColonne("Turb. (NTU)", "turbidite", 75));
        tableMesures.getColumns().add(creerColonne("Cond. (µS/cm)", "conductivite", 90));
        tableMesures.getColumns().add(creerColonne("Source", "source", 65));
        VBox.setVgrow(tableMesures, Priority.ALWAYS);

        VBox panneau = new VBox(10, lblZoneSelectionnee, tableMesures);
        if (peutSaisirMesures()) {
            panneau.getChildren().add(creerFormulaireMesure());
        }
        HBox.setHgrow(panneau, Priority.ALWAYS);
        return panneau;
    }

    private <T> TableColumn<MesureEau, T> creerColonne(String titre, String propriete, double largeur) {
        TableColumn<MesureEau, T> colonne = new TableColumn<MesureEau, T>(titre);
        colonne.setCellValueFactory(new PropertyValueFactory<MesureEau, T>(propriete));
        colonne.setPrefWidth(largeur);
        return colonne;
    }

    private TitledPane creerFormulaireMesure() {
        champPh = creerChamp("ex. 7.2");
        champTemperature = creerChamp("ex. 18.5");
        champTurbidite = creerChamp("ex. 3.1");
        champConductivite = creerChamp("ex. 850");

        GridPane grille = new GridPane();
        grille.setHgap(8);
        grille.setVgap(8);
        grille.addRow(0, etiquette("pH :"), champPh, etiquette("Temp. (°C) :"), champTemperature);
        grille.addRow(1, etiquette("Turb. (NTU) :"), champTurbidite, etiquette("Cond. (µS/cm) :"), champConductivite);

        Button btnEnregistrer = new Button("Enregistrer la mesure");
        btnEnregistrer.setStyle("-fx-background-color: -ag-bouton-principal; -fx-text-fill: white; -fx-font-weight: bold;");
        Button btnSimuler = new Button("Simuler une mesure");
        btnSimuler.setStyle("-fx-background-color: -ag-bouton; -fx-text-fill: -ag-encre;");
        HBox boutons = new HBox(10, btnEnregistrer, btnSimuler);
        boutons.setAlignment(Pos.CENTER_LEFT);

        btnEnregistrer.setOnAction(e -> enregistrerMesure());
        btnSimuler.setOnAction(e -> simulerMesure());

        TitledPane panneau = new TitledPane("Nouvelle mesure", new VBox(10, grille, boutons));
        panneau.setExpanded(true);
        return panneau;
    }

    private Label etiquette(String texte) {
        Label l = new Label(texte);
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    private TextField creerChamp(String exemple) {
        TextField champ = new TextField();
        champ.setPromptText(exemple);
        champ.setPrefColumnCount(7);
        return champ;
    }

    private void enregistrerMesure() {
        ZoneSurveillance zone = listeZones.getSelectionModel().getSelectedItem();
        if (zone == null) {
            afficherErreur("Sélectionnez d'abord une zone dans la liste.");
            return;
        }
        try {
            double ph = lireNombre(champPh, "pH");
            double temperature = lireNombre(champTemperature, "Température");
            double turbidite = lireNombre(champTurbidite, "Turbidité");
            double conductivite = lireNombre(champConductivite, "Conductivité");
            MesureEau m = zoneService.enregistrerMesure(zone, ph, temperature, turbidite, conductivite);
            champPh.clear();
            champTemperature.clear();
            champTurbidite.clear();
            champConductivite.clear();
            afficherZone(zone);
            rafraichirCarte();
            afficherResultat("Mesure n°" + m.getId() + " enregistrée pour « " + zone.getNom() + " ».", verifierSeuils(m));
        } catch (IllegalArgumentException ex) {
            afficherErreur(ex.getMessage());
        }
    }

    private void simulerMesure() {
        ZoneSurveillance zone = listeZones.getSelectionModel().getSelectedItem();
        if (zone == null) {
            afficherErreur("Sélectionnez d'abord une zone dans la liste.");
            return;
        }
        MesureEau m = zoneService.simulerMesure(zone);
        afficherZone(zone);
        rafraichirCarte();
        afficherResultat("Mesure simulée n°" + m.getId() + " enregistrée pour « " + zone.getNom() + " » (pH "
                + m.getPh() + ", turbidité " + m.getTurbidite() + " NTU, conductivité " + m.getConductivite() + " µS/cm).",
                verifierSeuils(m));
    }

    /** Vérifie la mesure avec les seuils (interface Verifiable) et enregistre les alertes. */
    private List<Alerte> verifierSeuils(MesureEau m) {
        if (alerteService == null) {
            return new ArrayList<Alerte>();
        }
        List<Alerte> nouvelles = alerteService.verifierEtEnregistrer(m);
        // Sauvegarde immédiate : l'alerte doit être visible par le responsable après reconnexion.
        if (!nouvelles.isEmpty() && zoneService.getPersistanceService() != null) {
            zoneService.getPersistanceService().sauvegarderAlertes(alerteService.getAlertes());
        }
        return nouvelles;
    }

    private void afficherResultat(String texte, List<Alerte> alertes) {
        if (alertes.isEmpty()) {
            afficherSucces(texte + (alerteService != null ? " Aucune anomalie détectée." : ""));
            return;
        }
        boolean grave = false;
        String details = "";
        for (Alerte a : alertes) {
            if (a.getNiveau() == NiveauAlerte.ALERTE) {
                grave = true;
            }
            details = details + "\n   • " + a.getParametre().getLibelle() + " = " + a.getValeurObservee()
                    + " (" + a.getNiveau() + ")";
        }
        lblMessage.setStyle(grave
                ? "-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;"
                : "-fx-text-fill: -ag-ambre-texte; -fx-font-weight: bold;");
        lblMessage.setText(texte + "\n⚠ " + alertes.size() + " anomalie(s) détectée(s), alerte(s) créée(s) à vérifier :"
                + details);
    }

    /** Lit un nombre décimal (accepte la virgule ou le point). */
    private double lireNombre(TextField champ, String nom) {
        String texte = champ.getText().trim().replace(",", ".");
        if (texte.isEmpty()) {
            throw new IllegalArgumentException("Le champ « " + nom + " » est obligatoire.");
        }
        try {
            return Double.parseDouble(texte);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Le champ « " + nom + " » doit être un nombre.");
        }
    }

    // ===================== Affichage =====================

    private void rafraichirZones(ArrayList<ZoneSurveillance> zones) {
        ZoneSurveillance selection = listeZones.getSelectionModel().getSelectedItem();
        listeZones.getItems().setAll(zones);
        if (selection != null && zones.contains(selection)) {
            listeZones.getSelectionModel().select(selection);
        }
        listeZones.refresh();
        rafraichirCarte();
    }

    /** Met à jour les symboles de la carte (état de la dernière mesure de chaque zone). */
    private void rafraichirCarte() {
        if (carte != null) {
            carte.afficherZones(zoneService.getZones());
            carte.selectionner(listeZones.getSelectionModel().getSelectedItem());
        }
    }

    private void afficherZone(ZoneSurveillance zone) {
        if (carte != null) {
            carte.selectionner(zone);   // la carte se centre sur la zone choisie
        }
        if (zone == null) {
            lblZoneSelectionnee.setText("Aucune zone sélectionnée");
            tableMesures.getItems().clear();
            return;
        }
        lblZoneSelectionnee.setText("Mesures : " + zone.getNom() + " — " + zone.getType().getLibelle()
                + " — priorité " + zone.getPriorite() + " — " + zone.getNombreMesures() + " mesure(s)");
        ArrayList<MesureEau> mesures = zoneService.getMesuresParZone(zone);
        ArrayList<MesureEau> plusRecentes = new ArrayList<MesureEau>();
        for (int i = mesures.size() - 1; i >= 0; i--) {
            plusRecentes.add(mesures.get(i));
        }
        tableMesures.getItems().setAll(plusRecentes);

        if (champNomZone != null) {
            champNomZone.setText(zone.getNom());
            champLocalisation.setText(zone.getLocalisation());
            comboType.setValue(zone.getType());
            spinnerPriorite.getValueFactory().setValue(zone.getPriorite());
            champLatitude.setText(zone.aDesCoordonnees() ? String.valueOf(zone.getLatitude()).replace('.', ',') : "");
            champLongitude.setText(zone.aDesCoordonnees() ? String.valueOf(zone.getLongitude()).replace('.', ',') : "");
        }
    }

    private void afficherSucces(String texte) {
        lblMessage.setStyle("-fx-text-fill: -ag-ok-texte; -fx-font-weight: bold;");
        lblMessage.setText(texte);
    }

    private void afficherErreur(String texte) {
        lblMessage.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
        lblMessage.setText(texte);
    }
}
