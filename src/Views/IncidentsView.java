package views;

import java.time.LocalDate;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import Models.Incident;
import Models.IncidentPenurie;
import Models.PollutionChimique;
import Models.PollutionOrganique;
import Models.StatutIncident;
import Services.IncidentService;

public class IncidentsView {
    private final IncidentService incidentService;
    private final ObservableList<Incident> items = FXCollections.observableArrayList();

    private final ComboBox<String> cbType = new ComboBox<>();
    private final TextField tfZone = new TextField();
    private final ComboBox<Integer> cbGravite = new ComboBox<>();
    private final TextField tfDetailSpecifique = new TextField();
    private final TextField tfDescription = new TextField();
    private final ComboBox<StatutIncident> cbStatut = new ComboBox<>();
    private final ListView<Incident> listView = new ListView<>(items);
    private final TextArea taConseil = new TextArea();

    public IncidentsView(IncidentService incidentService) {
        this.incidentService = incidentService;
        initialiserComposants();
        rafraichirListe();
    }

    private void initialiserComposants() {
        cbType.getItems().addAll("PollutionChimique", "PollutionOrganique", "IncidentPenurie");
        cbType.setValue("PollutionChimique");

        cbGravite.getItems().addAll(1, 2, 3, 4, 5);
        cbGravite.setValue(3);

        cbStatut.getItems().addAll(StatutIncident.values());
        cbStatut.setValue(StatutIncident.NOUVEAU);

        tfZone.setPromptText("Zone (ex. Barrage Nord)");
        tfDetailSpecifique.setPromptText("Substance / Turbidite (ex. 6.5) / % baisse debit");
        tfDescription.setPromptText("Description de l'incident");

        taConseil.setEditable(false);
        taConseil.setPrefRowCount(3);

        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                cbStatut.setValue(selected.getStatut());
                cbGravite.setValue(selected.getGravite());
                taConseil.setText("Conseil (" + selected.getTypeIncident() + ") : " + selected.genererConseil());
            }
        });
    }

    public VBox getVue() {
        Button btnAjouter = new Button("Declarer incident");
        btnAjouter.setOnAction(e -> ajouterIncidentDepuisFormulaire());

        Button btnMettreAJour = new Button("Mettre a jour statut / gravite");
        btnMettreAJour.setOnAction(e -> mettreAJourSelection());

        HBox ligne1 = new HBox(8, new Label("Type:"), cbType, new Label("Zone:"), tfZone, new Label("Gravite:"), cbGravite);
        HBox ligne2 = new HBox(8, new Label("Detail:"), tfDetailSpecifique, new Label("Description:"), tfDescription, btnAjouter);
        HBox ligne3 = new HBox(8, new Label("Statut:"), cbStatut, btnMettreAJour);

        VBox root = new VBox(10,
                new Label("Gestion des incidents"),
                ligne1,
                ligne2,
                listView,
                ligne3,
                new Label("Recommandation polymorphique"),
                taConseil
        );
        root.setPadding(new Insets(12));
        return root;
    }

    private void ajouterIncidentDepuisFormulaire() {
        String zone = tfZone.getText().trim();
        if (zone.isEmpty()) {
            afficherAlerte("Veuillez renseigner la zone.");
            return;
        }

        String date = LocalDate.now().toString();
        int gravite = cbGravite.getValue();
        String description = tfDescription.getText().trim();
        String detail = tfDetailSpecifique.getText().trim();
        String type = cbType.getValue();

        Incident nouvelIncident;
        if ("PollutionChimique".equals(type)) {
            nouvelIncident = new PollutionChimique(0, date, zone, gravite, StatutIncident.NOUVEAU,
                    description, "Source a verifier", detail);
        } else if ("PollutionOrganique".equals(type)) {
            double turbidite = parseDoubleSecurise(detail, 2.0);
            nouvelIncident = new PollutionOrganique(0, date, zone, gravite, StatutIncident.NOUVEAU,
                    description, "Source a verifier", turbidite);
        } else {
            double baisseDebit = parseDoubleSecurise(detail, 20.0);
            nouvelIncident = new IncidentPenurie(0, date, zone, gravite, StatutIncident.NOUVEAU,
                    description, baisseDebit);
        }

        incidentService.ajouterIncident(nouvelIncident);
        rafraichirListe();
        tfZone.clear();
        tfDetailSpecifique.clear();
        tfDescription.clear();
    }

    private void mettreAJourSelection() {
        Incident selection = listView.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Selectionnez un incident dans la liste.");
            return;
        }
        incidentService.modifierStatut(selection.getId(), cbStatut.getValue());
        incidentService.qualifierIncident(selection.getId(), cbGravite.getValue(), selection.getDescription());
        rafraichirListe();
        taConseil.setText("Conseil (" + selection.getTypeIncident() + ") : " + selection.genererConseil());
    }

    private void rafraichirListe() {
        items.setAll(incidentService.getIncidents());
    }

    private double parseDoubleSecurise(String valeur, double defaut) {
        try {
            return Double.parseDouble(valeur.replace(',', '.'));
        } catch (NumberFormatException ex) {
            return defaut;
        }
    }

    private void afficherAlerte(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.showAndWait();
    }
}