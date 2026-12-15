package Views;

import java.util.ArrayList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import Models.Incident;
import Models.MesureEau;
import Models.Utilisateur;
import Services.RapportService;

public class TableauDeBordView {
    private RapportService rapportService;
    private Utilisateur utilisateurConnecte;
    private Label lblZones;
    private Label lblAlertes;
    private Label lblIncidents;
    private ListView<Incident> listeIncidents;
    private ListView<MesureEau> listeMesures;

    public TableauDeBordView(RapportService rapportService, Utilisateur utilisateurConnecte) {
        this.rapportService = rapportService;
        this.utilisateurConnecte = utilisateurConnecte;
    }

    public VBox getVue() {
        VBox conteneur = new VBox(15);
        conteneur.setPadding(new Insets(20));

        Label titre = new Label("Tableau de bord AQUAGUARD");
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");

        String texteUser = (utilisateurConnecte != null)
                ? "Connecté : " + utilisateurConnecte.toString()
                : "";
        Label lblUser = new Label(texteUser);

        lblZones = new Label();
        lblAlertes = new Label();
        lblIncidents = new Label();

        HBox barreKpi = new HBox(25, lblZones, lblAlertes, lblIncidents);
        barreKpi.setStyle("-fx-background-color: -ag-surface; -fx-background-radius: 10; -fx-border-color: -ag-separateur; -fx-border-radius: 10; -fx-padding: 15;");

        Button btnActualiser = new Button("Actualiser");
        btnActualiser.setOnAction(e -> rafraichir());

        Button btnSauvegarder = new Button("Sauvegarder toutes les données");
        btnSauvegarder.setOnAction(e -> {
            rapportService.sauvegarderToutesLesDonnees();
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Persistance");
            a.setHeaderText(null);
            a.setContentText("Toutes les données du projet ont été sauvegardées.");
            a.showAndWait();
        });

        HBox boutons = new HBox(10, btnActualiser, btnSauvegarder);

        Label titreIncidents = new Label("Incidents en cours :");
        listeIncidents = new ListView<>();
        listeIncidents.setPrefHeight(160);

        Label titreMesures = new Label("Dernières mesures enregistrées :");
        listeMesures = new ListView<>();
        listeMesures.setPrefHeight(160);

        conteneur.getChildren().addAll(
                titre, lblUser, barreKpi, boutons,
                titreIncidents, listeIncidents,
                titreMesures, listeMesures
        );

        rafraichir();
        return conteneur;
    }

    private void rafraichir() {
        ArrayList<Incident> incidents = rapportService.getIncidentsEnCours();
        ArrayList<MesureEau> mesures = rapportService.getDernieresMesures();

        lblZones.setText("Zones suivies : " + rapportService.getNombreZonesSuivies());
        lblAlertes.setText("Alertes ouvertes : " + rapportService.compterAlertesOuvertes());
        lblIncidents.setText("Incidents en cours : " + incidents.size());

        listeIncidents.getItems().setAll(incidents);
        listeMesures.getItems().setAll(mesures);
    }
}