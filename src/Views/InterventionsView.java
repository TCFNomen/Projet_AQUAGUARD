package Views;

import Models.EquipeIntervention;
import Models.Incident;
import Models.Intervention;
import Models.StatutIntervention;
import Services.IncidentService;
import Services.InterventionService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class InterventionsView {
    private InterventionService interventionService;
    private IncidentService incidentService;
    private ListView<Intervention> listeInterventions;
    private ListView<Intervention> listeMesMissions;

    // Un membre d'équipe ne voit que ses missions : la planification est réservée au responsable
    private boolean peutPlanifier = true;

    public InterventionsView(InterventionService interventionService, IncidentService incidentService,
                             Models.Utilisateur utilisateur) {
        this(interventionService, incidentService);
        this.peutPlanifier = utilisateur == null || !"Membre d'équipe".equals(utilisateur.getRole());
    }

    public InterventionsView(InterventionService interventionService, IncidentService incidentService) {
        this.interventionService = interventionService;
        this.incidentService = incidentService;
        this.listeInterventions = new ListView<Intervention>();
        this.listeMesMissions = new ListView<Intervention>();
    }

    public VBox getVue() {
        TabPane tabPane = new TabPane();

        VBox boxCreation = new VBox(12);
        boxCreation.setPadding(new Insets(15));

        ComboBox<Incident> cbIncident = new ComboBox<Incident>();
        cbIncident.setPromptText("Choisir un incident");
        if (this.incidentService != null) {
            cbIncident.setItems(FXCollections.observableArrayList(this.incidentService.getIncidents()));
        }

        ComboBox<EquipeIntervention> cbEquipe = new ComboBox<EquipeIntervention>(
                FXCollections.observableArrayList(this.interventionService.getEquipes())
        );
        cbEquipe.setPromptText("Choisir une équipe");

        ComboBox<String> cbPriorite = new ComboBox<String>(
                FXCollections.observableArrayList("Urgente", "Haute", "Normale", "Basse")
        );
        cbPriorite.getSelectionModel().select("Normale");

        Button btnCreer = new Button("Créer et affecter");
        btnCreer.setOnAction(e -> {
            if (cbIncident.getValue() != null && this.interventionService.aUneInterventionActive(cbIncident.getValue())) {
                afficherMessage(Alert.AlertType.WARNING,
                        "Cet incident a déjà une intervention planifiée ou en cours : mettez-la à jour plutôt que d'en créer une autre.");
                return;
            }
            boolean ok = this.interventionService.creerIntervention(
                    cbIncident.getValue(),
                    cbEquipe.getValue(),
                    cbPriorite.getValue()
            );
            if (ok) {
                rafraichirListes(null);
                afficherMessage(Alert.AlertType.INFORMATION, "Intervention créée et affectée.");
            } else {
                afficherMessage(Alert.AlertType.WARNING, "Veuillez sélectionner un incident et une équipe.");
            }
        });

        // Largeurs fixées pour que la priorité et le bouton restent lisibles
        cbIncident.setPrefWidth(420);
        cbIncident.setMinWidth(220);
        cbEquipe.setMinWidth(170);
        cbPriorite.setMinWidth(110);
        btnCreer.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        HBox ligneFormulaire = new HBox(10, cbIncident, cbEquipe, cbPriorite, btnCreer);
        boxCreation.getChildren().addAll(
                new Label("Planification et affectation d'une intervention :"),
                ligneFormulaire,
                this.listeInterventions
        );

        Tab tabAffectation = new Tab("Affectation", boxCreation);
        tabAffectation.setClosable(false);

        VBox boxMissions = new VBox(12);
        boxMissions.setPadding(new Insets(15));

        ComboBox<EquipeIntervention> cbFiltreEquipe = new ComboBox<EquipeIntervention>(
                FXCollections.observableArrayList(this.interventionService.getEquipes())
        );
        cbFiltreEquipe.setPromptText("Filtrer par équipe");
        cbFiltreEquipe.setOnAction(e -> rafraichirListes(cbFiltreEquipe.getValue()));

        ComboBox<StatutIntervention> cbStatut = new ComboBox<StatutIntervention>(
                FXCollections.observableArrayList(StatutIntervention.values())
        );
        cbStatut.setPromptText("Nouveau statut");

        TextArea taCompteRendu = new TextArea();
        taCompteRendu.setPromptText("Compte rendu de l'intervention...");
        taCompteRendu.setPrefRowCount(3);

        Button btnValiderMission = new Button("Mettre à jour la mission");
        btnValiderMission.setOnAction(e -> {
            Intervention selection = this.listeMesMissions.getSelectionModel().getSelectedItem();
            boolean ok = this.interventionService.mettreAJourMission(
                    selection,
                    cbStatut.getValue(),
                    taCompteRendu.getText()
            );
            if (ok) {
                taCompteRendu.clear();
                rafraichirListes(cbFiltreEquipe.getValue());
                afficherMessage(Alert.AlertType.INFORMATION, "Statut et compte rendu enregistrés.");
            } else {
                afficherMessage(Alert.AlertType.WARNING, "Sélectionnez une intervention dans la liste et un statut.");
            }
        });

        boxMissions.getChildren().addAll(
                new Label("Mes missions (espace équipe) :"),
                cbFiltreEquipe,
                this.listeMesMissions,
                cbStatut,
                taCompteRendu,
                btnValiderMission
        );

        Tab tabMissions = new Tab("Mes missions", boxMissions);
        tabMissions.setClosable(false);

        if (peutPlanifier) {
            tabPane.getTabs().addAll(tabAffectation, tabMissions);
        } else {
            tabPane.getTabs().add(tabMissions);
        }
        rafraichirListes(null);

        return new VBox(tabPane);
    }

    private void rafraichirListes(EquipeIntervention equipeFiltre) {
        this.listeInterventions.setItems(
                FXCollections.observableArrayList(this.interventionService.getInterventions())
        );
        if (equipeFiltre != null) {
            this.listeMesMissions.setItems(
                    FXCollections.observableArrayList(this.interventionService.rechercherMissionsParEquipe(equipeFiltre))
            );
        } else {
            this.listeMesMissions.setItems(
                    FXCollections.observableArrayList(this.interventionService.getInterventions())
            );
        }
    }

    private void afficherMessage(Alert.AlertType type, String texte) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(texte);
        alert.showAndWait();
    }
}