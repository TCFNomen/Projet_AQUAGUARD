package Views;

import java.io.File;
import java.util.ArrayList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import Models.Incident;
import Models.MesureEau;
import Models.Rapport;
import Models.Utilisateur;
import Services.RapportService;

public class HistoriqueRapportsView {
    private RapportService rapportService;
    private Utilisateur utilisateurConnecte;
    private ComboBox<String> cbZone;
    private ComboBox<String> cbCategorie;
    private ComboBox<String> cbStatut;
    private TextField tfPeriode;
    private ListView<MesureEau> listeMesures;
    private ListView<Incident> listeIncidents;
    private ListView<Rapport> listeRapports;
    private TextArea zoneApercu;
    private ArrayList<MesureEau> mesuresFiltrees;
    private ArrayList<Incident> incidentsFiltres;

    public HistoriqueRapportsView(RapportService rapportService, Utilisateur utilisateurConnecte) {
        this.rapportService = rapportService;
        this.utilisateurConnecte = utilisateurConnecte;
        this.mesuresFiltrees = new ArrayList<>();
        this.incidentsFiltres = new ArrayList<>();
    }

    public VBox getVue() {
        VBox conteneur = new VBox(12);
        conteneur.setPadding(new Insets(20));

        Label titre = new Label("Historique & Rapports");
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");

        cbZone = new ComboBox<>();
        cbZone.getItems().add("Toutes");
        cbZone.getItems().addAll(rapportService.getNomsZones());
        cbZone.setValue("Toutes");

        cbCategorie = new ComboBox<>();
        cbCategorie.getItems().addAll("Toutes", "PollutionChimique", "PollutionOrganique", "IncidentPenurie");
        cbCategorie.setValue("Toutes");

        cbStatut = new ComboBox<>();
        cbStatut.getItems().addAll("Tous", "NOUVEAU", "EN_COURS", "RESOLU", "CLOTURE");
        cbStatut.setValue("Tous");

        tfPeriode = new TextField();
        tfPeriode.setPromptText("Période (ex: 2026-12)");

        Button btnFiltrer = new Button("Filtrer");
        btnFiltrer.setOnAction(e -> rafraichirHistorique());

        Button btnReset = new Button("Réinitialiser");
        btnReset.setOnAction(e -> {
            cbZone.setValue("Toutes");
            cbCategorie.setValue("Toutes");
            cbStatut.setValue("Tous");
            tfPeriode.clear();
            rafraichirHistorique();
        });

        tfPeriode.setPrefWidth(150);
        HBox barreFiltres = new HBox(10,
                etiquette("Zone:"), cbZone,
                etiquette("Catégorie:"), cbCategorie,
                etiquette("Statut:"), cbStatut,
                tfPeriode, btnFiltrer, btnReset
        );
        barreFiltres.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        // Les libellés et boutons gardent leur taille ; les listes déroulantes s'adaptent
        btnFiltrer.setMinWidth(Region.USE_PREF_SIZE);
        btnReset.setMinWidth(Region.USE_PREF_SIZE);

        listeMesures = new ListView<>();
        listeMesures.setPrefHeight(130);

        listeIncidents = new ListView<>();
        listeIncidents.setPrefHeight(130);

        VBox blocMesures = new VBox(5, new Label("Historique des mesures :"), listeMesures);
        VBox blocIncidents = new VBox(5, new Label("Historique des incidents :"), listeIncidents);
        HBox zoneHistorique = new HBox(10, blocMesures, blocIncidents);
        // Les deux historiques se partagent toute la largeur
        HBox.setHgrow(blocMesures, Priority.ALWAYS);
        HBox.setHgrow(blocIncidents, Priority.ALWAYS);
        blocMesures.setPrefWidth(0);
        blocIncidents.setPrefWidth(0);
        VBox.setVgrow(listeMesures, Priority.ALWAYS);
        VBox.setVgrow(listeIncidents, Priority.ALWAYS);

        TextField tfTitreRapport = new TextField();
        tfTitreRapport.setPromptText("Titre du rapport");
        tfTitreRapport.setPrefWidth(250);

        Button btnGenerer = new Button("Générer rapport");
        Button btnExporter = new Button("Exporter rapport");

        if (utilisateurConnecte != null
                && !utilisateurConnecte.getRole().equals("Responsable environnemental")
                && !utilisateurConnecte.getRole().equals("Administrateur")) {
            btnGenerer.setDisable(true);
            tfTitreRapport.setDisable(true);
        }

        btnGenerer.setOnAction(e -> {
            String titreRapport = tfTitreRapport.getText().trim();
            if (titreRapport.isEmpty()) {
                afficherMessage(Alert.AlertType.WARNING, "Veuillez saisir un titre pour le rapport.");
                return;
            }
            Rapport nouveau = rapportService.genererRapport(
                    titreRapport,
                    tfPeriode.getText().trim(),
                    cbZone.getValue(),
                    utilisateurConnecte,
                    mesuresFiltrees,
                    incidentsFiltres
            );
            rafraichirRapports();
            listeRapports.getSelectionModel().select(nouveau);
            tfTitreRapport.clear();
        });

        btnExporter.setOnAction(e -> {
            Rapport selection = listeRapports.getSelectionModel().getSelectedItem();
            if (selection == null) {
                afficherMessage(Alert.AlertType.WARNING, "Veuillez sélectionner un rapport à exporter.");
                return;
            }
            FileChooser chooser = new FileChooser();
            chooser.setInitialFileName("rapport_" + selection.getId() + ".txt");
            File fichier = chooser.showSaveDialog(conteneur.getScene().getWindow());
            if (fichier != null) {
                rapportService.exporterDocument(selection, fichier.getAbsolutePath());
                afficherMessage(Alert.AlertType.INFORMATION, "Rapport exporté : " + fichier.getAbsolutePath());
            }
        });

        HBox barreRapport = new HBox(10, tfTitreRapport, btnGenerer, btnExporter);

        listeRapports = new ListView<>();
        listeRapports.setPrefWidth(280);
        listeRapports.setPrefHeight(160);

        zoneApercu = new TextArea();
        zoneApercu.setEditable(false);
        zoneApercu.setPrefHeight(160);

        listeRapports.getSelectionModel().selectedItemProperty().addListener((obs, ancien, courant) -> {
            if (courant != null) {
                zoneApercu.setText(courant.genererContenuTexte());
            }
        });

        HBox zoneBas = new HBox(10, listeRapports, zoneApercu);
        HBox.setHgrow(zoneApercu, Priority.ALWAYS);
        VBox.setVgrow(zoneBas, Priority.ALWAYS);
        listeRapports.setMinWidth(260);

        conteneur.getChildren().addAll(titre, barreFiltres, zoneHistorique, barreRapport, zoneBas);

        rafraichirHistorique();
        rafraichirRapports();
        return conteneur;
    }

    private void rafraichirHistorique() {
        String zone = cbZone.getValue();
        String periode = tfPeriode.getText().trim();
        String categorie = cbCategorie.getValue();
        String statut = cbStatut.getValue();

        mesuresFiltrees = rapportService.filtrerMesures(zone, periode);
        incidentsFiltres = rapportService.filtrerIncidents(zone, periode, categorie, statut);

        listeMesures.getItems().setAll(mesuresFiltrees);
        listeIncidents.getItems().setAll(incidentsFiltres);
    }

    private void rafraichirRapports() {
        listeRapports.getItems().setAll(rapportService.getRapports());
    }

    private Label etiquette(String texte) {
        Label l = new Label(texte);
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    private void afficherMessage(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setTitle("AQUAGUARD");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}