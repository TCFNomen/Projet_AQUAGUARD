package Views;

import Models.Incident;
import Models.Intervention;
import Models.Utilisateur;
import Services.AlerteService;
import Services.IncidentService;
import Services.InterventionService;
import Services.PersistanceService;
import Services.RapportService;
import Services.UtilisateurService;
import Services.ZoneService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class NavigationView {
    private Stage stage;
    private UtilisateurService utilisateurService;
    private Utilisateur utilisateurConnecte;
    private BorderPane root;
    private PersistanceService persistanceService;
    private ZoneService zoneService;
    private AlerteService alerteService;
    private IncidentService incidentService;
    private InterventionService interventionService;
    private RapportService rapportService;

    public NavigationView(Stage stage, UtilisateurService utilisateurService, Utilisateur utilisateurConnecte) {
        this.stage = stage;
        this.utilisateurService = utilisateurService;
        this.utilisateurConnecte = utilisateurConnecte;
        this.persistanceService = new PersistanceService();
        this.zoneService = new ZoneService(persistanceService);
        this.alerteService = new AlerteService();
        // Recharge les seuils et alertes sauvegardés (les alertes sont liées aux zones).
        this.alerteService.charger(persistanceService, zoneService.getZones());
        this.incidentService = new IncidentService();
        this.interventionService = new InterventionService();
        // Recharge les incidents et interventions sauvegardés : un incident déclaré par l'agent
        // reste visible pour le responsable après reconnexion.
        for (Incident inc : persistanceService.chargerIncidents(zoneService.getZones())) {
            this.incidentService.ajouterIncident(inc);
        }
        for (Intervention itv : persistanceService.chargerInterventions(
                incidentService.getIncidents(), interventionService.getEquipes())) {
            this.interventionService.ajouterInterventionChargee(itv);
        }
        this.rapportService = new RapportService(
                persistanceService,
                utilisateurService,
                zoneService,
                alerteService,
                incidentService,
                interventionService
        );
    }

    public void afficher() {
        root = new BorderPane();
        root.setTop(creerBarreSuperieure());
        root.setLeft(creerMenuLateral());
        ouvrirEcranParDefaut();

        Scene scene = new Scene(root, 1150, 700);
        stage.setTitle("AQUAGUARD - Espace " + utilisateurConnecte.getRole());
        stage.setScene(scene);
        // Sauvegarde de toutes les données à la fermeture de la fenêtre
        stage.setOnCloseRequest(e -> sauvegarder());
        stage.show();
    }

    private HBox creerBarreSuperieure() {
        Label titreApp = new Label("AQUAGUARD");
        titreApp.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");

        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        String dateConnexion = LocalDateTime.now().format(format);

        Label infosUser = new Label(
                utilisateurConnecte.getNom() + " (" + utilisateurConnecte.getRole() + ") | Connecté le " + dateConnexion
        );
        infosUser.setStyle("-fx-text-fill: #E6EDF5; -fx-font-size: 12px;");

        Button btnDeconnexion = new Button("Déconnexion");
        btnDeconnexion.setStyle("-fx-background-color: #C0392B; -fx-text-fill: white;");
        btnDeconnexion.setOnAction(e -> {
            sauvegarder();
            ConnexionView connexionView = new ConnexionView(stage, utilisateurService);
            connexionView.afficher();
        });

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        HBox barre = new HBox(15, titreApp, espace, infosUser, btnDeconnexion);
        barre.setAlignment(Pos.CENTER_LEFT);
        barre.setPadding(new Insets(12, 20, 12, 20));
        barre.setStyle("-fx-background-color: #1E3A5F;");
        return barre;
    }

    private VBox creerMenuLateral() {
        VBox menu = new VBox(10);
        menu.setPadding(new Insets(15));
        menu.setPrefWidth(220);
        menu.setStyle("-fx-background-color: #E6EDF5;");

        Button btnDashboard = creerBoutonMenu("Tableau de bord");
        btnDashboard.setOnAction(e -> ouvrirTableauDeBord());
        menu.getChildren().add(btnDashboard);

        String role = utilisateurConnecte.getRole();

        switch (role) {
            case "Administrateur":
                Button btnUsers = creerBoutonMenu("Gestion des utilisateurs");
                btnUsers.setOnAction(e -> ouvrirGestionUtilisateurs());

                Button btnZonesAdmin = creerBoutonMenu("Zones de surveillance");
                btnZonesAdmin.setOnAction(e -> ouvrirZonesMesures());

                Button btnSeuils = creerBoutonMenu("Configuration des seuils");
                btnSeuils.setOnAction(e -> ouvrirConfigSeuils());

                menu.getChildren().addAll(btnUsers, btnZonesAdmin, btnSeuils);
                break;

            case "Agent de surveillance":
                Button btnZonesAgent = creerBoutonMenu("Zones & mesures");
                btnZonesAgent.setOnAction(e -> ouvrirZonesMesures());

                Button btnDeclarerIncident = creerBoutonMenu("Déclarer un incident");
                btnDeclarerIncident.setOnAction(e -> ouvrirIncidents());

                menu.getChildren().addAll(btnZonesAgent, btnDeclarerIncident);
                break;

            case "Responsable environnemental":
                Button btnAlertes = creerBoutonMenu("Liste des alertes");
                btnAlertes.setOnAction(e -> ouvrirListeAlertes());

                Button btnIncidents = creerBoutonMenu("Gestion des incidents");
                btnIncidents.setOnAction(e -> ouvrirIncidents());

                Button btnInterventions = creerBoutonMenu("Interventions");
                btnInterventions.setOnAction(e -> ouvrirInterventions());

                Button btnRapports = creerBoutonMenu("Historique & rapports");
                btnRapports.setOnAction(e -> ouvrirHistoriqueRapports());

                menu.getChildren().addAll(btnAlertes, btnIncidents, btnInterventions, btnRapports);
                break;

            case "Membre d'équipe":
                Button btnMissions = creerBoutonMenu("Mes missions");
                btnMissions.setOnAction(e -> ouvrirInterventions());

                menu.getChildren().add(btnMissions);
                break;

            default:
                break;
        }

        return menu;
    }

    private void ouvrirEcranParDefaut() {
        String role = utilisateurConnecte.getRole();

        if (role.equals("Administrateur")) {
            ouvrirGestionUtilisateurs();
        } else if (role.equals("Agent de surveillance")) {
            ouvrirZonesMesures();
        } else if (role.equals("Responsable environnemental")) {
            ouvrirListeAlertes();
        } else if (role.equals("Membre d'équipe")) {
            ouvrirInterventions();
        }
    }

    private void ouvrirGestionUtilisateurs() {
        GestionUtilisateursView vueUsers = new GestionUtilisateursView(utilisateurService, utilisateurConnecte);
        setContenuCentral(vueUsers.getVue());
    }

    private void ouvrirZonesMesures() {
        ZonesMesuresView zonesView = new ZonesMesuresView(zoneService, alerteService, utilisateurConnecte);
        setContenuCentral(zonesView.getVue());
    }

    private void ouvrirIncidents() {
        IncidentsView vueIncidents = new IncidentsView(incidentService, zoneService);
        setContenuCentral(vueIncidents.getVue());
    }

    private void ouvrirInterventions() {
        InterventionsView vueInterventions = new InterventionsView(interventionService, incidentService);
        setContenuCentral(vueInterventions.getVue());
    }

    /** Sauvegarde toutes les données (utilisateurs, zones, mesures, seuils, alertes, incidents, interventions, rapports). */
    private void sauvegarder() {
        rapportService.sauvegarderToutesLesDonnees();
    }

    private void ouvrirConfigSeuils() {
        ConfigSeuilsView vueSeuils = new ConfigSeuilsView(alerteService);
        setContenuCentral(vueSeuils.getVue());
    }

    private void ouvrirListeAlertes() {
        ListeAlertesView vueAlertes = new ListeAlertesView(alerteService);
        setContenuCentral(vueAlertes.getVue());
    }

    private void ouvrirTableauDeBord() {
        TableauDeBordView dashboardView = new TableauDeBordView(rapportService, utilisateurConnecte);
        setContenuCentral(dashboardView.getVue());
    }

    private void ouvrirHistoriqueRapports() {
        HistoriqueRapportsView historiqueView = new HistoriqueRapportsView(rapportService, utilisateurConnecte);
        setContenuCentral(historiqueView.getVue());
    }

    private void afficherVuePlaceholder(String titreTexte, String detailTexte) {
        Label titre = new Label(titreTexte);
        titre.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1E3A5F;");
        Label detail = new Label(detailTexte);
        detail.setStyle("-fx-font-size: 13px; -fx-text-fill: #555555;");

        VBox box = new VBox(12, titre, detail);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(30));
        setContenuCentral(box);
    }

    public void setContenuCentral(Node contenu) {
        if (root.getCenter() != null) {
            sauvegarder();   // on enregistre ce qui a été fait sur l'écran précédent
        }
        root.setCenter(contenu);
    }

    private Button creerBoutonMenu(String texte) {
        Button btn = new Button(texte);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setStyle("-fx-background-color: white; -fx-text-fill: #1E3A5F; -fx-font-weight: bold; -fx-padding: 10;");
        return btn;
    }
}