package Views;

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
import Models.ZoneSurveillance;
import Services.IncidentService;
import Services.ZoneService;

public class IncidentsView {
    private final IncidentService incidentService;
    private final ZoneService zoneService;
    private final ObservableList<Incident> items = FXCollections.observableArrayList();

    private final ComboBox<String> cbType = new ComboBox<>();
    private final ComboBox<ZoneSurveillance> cbZone = new ComboBox<>();
    private final ComboBox<Integer> cbGravite = new ComboBox<>();
    private final TextField tfDetailSpecifique = new TextField();
    private final TextField tfDescription = new TextField();
    private final ComboBox<StatutIncident> cbStatut = new ComboBox<>();
    private final ListView<Incident> listView = new ListView<>(items);
    private final TextArea taConseil = new TextArea();

    public IncidentsView(IncidentService incidentService) {
        this(incidentService, null);
    }

    // L'agent déclare ; seul le responsable change le statut et la gravité d'un incident
    private boolean peutQualifier = true;

    public IncidentsView(IncidentService incidentService, ZoneService zoneService, Models.Utilisateur utilisateur) {
        this(incidentService, zoneService);
        this.peutQualifier = utilisateur == null || !"Agent de surveillance".equals(utilisateur.getRole());
    }

    /** L'incident est rattaché à une des zones surveillées (liste fournie par ZoneService). */
    public IncidentsView(IncidentService incidentService, ZoneService zoneService) {
        this.incidentService = incidentService;
        this.zoneService = zoneService;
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

        if (zoneService != null) {
            cbZone.getItems().addAll(zoneService.getZones());
        }
        cbZone.setPromptText("Choisir une zone");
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

        HBox ligne1 = new HBox(8, new Label("Type:"), cbType, new Label("Zone:"), cbZone, new Label("Gravite:"), cbGravite);
        HBox ligne2 = new HBox(8, new Label("Detail:"), tfDetailSpecifique, new Label("Description:"), tfDescription, btnAjouter);
        HBox ligne3 = new HBox(8, new Label("Statut:"), cbStatut, btnMettreAJour);
        ligne3.setVisible(peutQualifier);
        ligne3.setManaged(peutQualifier);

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
        ZoneSurveillance zone = cbZone.getValue();
        if (zone == null) {
            afficherAlerte("Veuillez choisir la zone concernée.");
            return;
        }

        String date = LocalDate.now().toString();
        int gravite = cbGravite.getValue();
        String description = tfDescription.getText().trim();
        String detail = tfDetailSpecifique.getText().trim();
        String type = cbType.getValue();

        // Contrôles de saisie : description et détail obligatoires, nombres vérifiés selon le type
        String erreur = Saisie.verifierTexte(description, "Description", 200, true);
        if (erreur == null) {
            erreur = verifierDetail(type, detail);
        }
        if (erreur != null) {
            afficherAlerte(erreur);
            return;
        }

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
        cbZone.setValue(null);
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

    /** Le détail dépend du type : substance (texte), turbidité (0 à 1000 NTU) ou baisse de débit (0 à 100 %). */
    private String verifierDetail(String type, String detail) {
        if ("PollutionChimique".equals(type)) {
            return Saisie.verifierTexte(detail, "Substance identifiée", 80, true);
        }
        String nom = "PollutionOrganique".equals(type) ? "Turbidité (NTU)" : "Baisse de débit (%)";
        double max = "PollutionOrganique".equals(type) ? 1000 : 100;
        if (detail.isEmpty()) {
            return "Le champ « " + nom + " » est obligatoire pour ce type d'incident.";
        }
        try {
            double v = Double.parseDouble(detail.replace(',', '.'));
            if (v < 0 || v > max) {
                return nom + " : la valeur doit être comprise entre 0 et " + Saisie.format(max) + ".";
            }
        } catch (NumberFormatException ex) {
            return "Le champ « " + nom + " » doit être un nombre, par exemple 6,5.";
        }
        return null;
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