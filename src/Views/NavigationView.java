package Views;

import Models.Incident;
import Models.Intervention;
import Models.Utilisateur;
import Services.AlerteService;
import Services.IncidentService;
import Services.InterventionService;
import Services.ParametresService;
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

    // Barre latérale : entrée active, entrée de l'écran par défaut, titre de l'écran courant
    private Button boutonActif;
    private Button boutonParDefaut;
    private Label lblTitreEcran;
    private Button btnDashboard;

    public NavigationView(Stage stage, UtilisateurService utilisateurService, Utilisateur utilisateurConnecte) {
        this.stage = stage;
        this.utilisateurService = utilisateurService;
        this.utilisateurConnecte = utilisateurConnecte;
        this.persistanceService = new PersistanceService();
        this.zoneService = new ZoneService(persistanceService);
        // Probabilité d'anomalie choisie dans les Paramètres
        this.zoneService.getGenerateur().setProbabiliteAnomalie(
                ParametresService.get().getParametres().getProbabiliteAnomalie() / 100.0);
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
        // Fenêtre de style macOS : barre latérale à gauche, barre d'outils et écran courant à droite
        root = new BorderPane();
        root.setTop(creerBarreSuperieure());
        root.getStyleClass().add("zone-contenu");
        BorderPane fenetre = new BorderPane(root);
        fenetre.setLeft(creerMenuLateral());
        ouvrirEcranParDefaut();

        Scene scene = new Scene(fenetre, 1200, 740);
        Theme.appliquer(scene);
        stage.setTitle("Aquaguard - " + utilisateurConnecte.getRole());
        Theme.iconeFenetre(stage);
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        // Plein écran : fenêtre agrandie à l'ouverture, F11 pour le vrai plein écran (Échap pour en sortir)
        stage.setMaximized(true);
        stage.setFullScreenExitHint("Appuyez sur F11 ou Échap pour quitter le plein écran.");
        scene.getAccelerators().put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F11),
                () -> stage.setFullScreen(!stage.isFullScreen()));
        // Sauvegarde de toutes les données à la fermeture de la fenêtre
        stage.setOnCloseRequest(e -> sauvegarder());
        stage.show();
    }

    private HBox creerBarreSuperieure() {
        lblTitreEcran = new Label("");
        lblTitreEcran.getStyleClass().add("titre-fenetre");
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm");
        Label lblConnexion = new Label("Connecté le " + LocalDateTime.now().format(format));
        lblConnexion.getStyleClass().add("sous-titre");
        VBox titres = new VBox(1, lblTitreEcran, lblConnexion);

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Button btnDeconnexion = new Button("Se déconnecter");
        btnDeconnexion.setOnAction(e -> {
            sauvegarder();
            ConnexionView connexionView = new ConnexionView(stage, utilisateurService);
            connexionView.afficher();
        });

        HBox barre = new HBox(12, titres, espace, btnDeconnexion);
        barre.setAlignment(Pos.CENTER_LEFT);
        barre.getStyleClass().add("barre-outils");
        return barre;
    }

    private VBox creerMenuLateral() {
        Label nom = new Label("Aquaguard");
        nom.getStyleClass().add("marque-nom");
        HBox marque = new HBox(8, Theme.logo(26, false), nom);
        marque.setAlignment(Pos.CENTER_LEFT);
        marque.getStyleClass().add("marque");

        VBox menu = new VBox(2);
        menu.getStyleClass().add("barre-laterale");
        menu.setPrefWidth(252);
        menu.setMinWidth(252);
        menu.getChildren().add(marque);

        menu.getChildren().add(section("Général"));
        btnDashboard = creerBoutonMenu("Tableau de bord", Theme.TABLEAU);
        btnDashboard.setOnAction(e -> { activer(btnDashboard); ouvrirTableauDeBord(); });
        menu.getChildren().add(btnDashboard);

        String role = utilisateurConnecte.getRole();
        menu.getChildren().add(section("Mon espace"));

        switch (role) {
            case "Administrateur":
                Button btnUsers = creerBoutonMenu("Gestion des utilisateurs", Theme.UTILISATEURS);
                btnUsers.setOnAction(e -> { activer(btnUsers); ouvrirGestionUtilisateurs(); });

                Button btnZonesAdmin = creerBoutonMenu("Zones de surveillance", Theme.ZONE);
                btnZonesAdmin.setOnAction(e -> { activer(btnZonesAdmin); ouvrirZonesMesures(); });

                Button btnSeuils = creerBoutonMenu("Configuration des seuils", Theme.REGLAGES);
                btnSeuils.setOnAction(e -> { activer(btnSeuils); ouvrirConfigSeuils(); });

                menu.getChildren().addAll(btnUsers, btnZonesAdmin, btnSeuils, boutonTendance());
                boutonParDefaut = btnUsers;
                break;

            case "Agent de surveillance":
                Button btnZonesAgent = creerBoutonMenu("Zones & mesures", Theme.ZONE);
                btnZonesAgent.setOnAction(e -> { activer(btnZonesAgent); ouvrirZonesMesures(); });

                Button btnDeclarerIncident = creerBoutonMenu("Déclarer un incident", Theme.TRIANGLE);
                btnDeclarerIncident.setOnAction(e -> { activer(btnDeclarerIncident); ouvrirIncidents(); });

                menu.getChildren().addAll(btnZonesAgent, boutonTendance(), btnDeclarerIncident);
                boutonParDefaut = btnZonesAgent;
                break;

            case "Responsable environnemental":
                Button btnAlertes = creerBoutonMenu("Liste des alertes", Theme.CLOCHE);
                btnAlertes.setOnAction(e -> { activer(btnAlertes); ouvrirListeAlertes(); });

                Button btnIncidents = creerBoutonMenu("Gestion des incidents", Theme.TRIANGLE);
                btnIncidents.setOnAction(e -> { activer(btnIncidents); ouvrirIncidents(); });

                Button btnInterventions = creerBoutonMenu("Interventions", Theme.CAMION);
                btnInterventions.setOnAction(e -> { activer(btnInterventions); ouvrirInterventions(); });

                Button btnRapports = creerBoutonMenu("Historique & rapports", Theme.RAPPORT);
                btnRapports.setOnAction(e -> { activer(btnRapports); ouvrirHistoriqueRapports(); });

                menu.getChildren().addAll(btnAlertes, boutonTendance(), btnIncidents, btnInterventions, btnRapports);
                boutonParDefaut = btnAlertes;
                break;

            case "Membre d'équipe":
                Button btnMissions = creerBoutonMenu("Mes missions", Theme.MISSION);
                btnMissions.setOnAction(e -> { activer(btnMissions); ouvrirInterventions(); });

                menu.getChildren().add(btnMissions);
                boutonParDefaut = btnMissions;
                break;

            default:
                break;
        }

        // Utilisateur connecté, en bas de la barre latérale
        Region espace = new Region();
        VBox.setVgrow(espace, Priority.ALWAYS);
        Label nomUtilisateur = new Label(utilisateurConnecte.getNom());
        nomUtilisateur.getStyleClass().add("utilisateur-nom");
        Label roleUtilisateur = new Label(utilisateurConnecte.getRole());
        roleUtilisateur.getStyleClass().add("utilisateur-role");
        VBox utilisateur = new VBox(1, nomUtilisateur, roleUtilisateur);
        utilisateur.setPadding(new Insets(8, 10, 0, 10));
        Button btnParametres = creerBoutonMenu("Paramètres", Theme.ENGRENAGE);
        btnParametres.setOnAction(e -> { activer(btnParametres); ouvrirParametres(); });
        menu.getChildren().addAll(espace, btnParametres, utilisateur);

        activer(boutonParDefaut);
        return menu;
    }

    private Label section(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("section-laterale");
        return l;
    }

    /** Met en évidence l'entrée du menu de l'écran affiché. */
    private void activer(Button bouton) {
        if (boutonActif != null) {
            boutonActif.getStyleClass().remove("element-lateral-actif");
        }
        boutonActif = bouton;
        if (bouton != null) {
            bouton.getStyleClass().add("element-lateral-actif");
            lblTitreEcran.setText(bouton.getText());
        }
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
        IncidentsView vueIncidents = new IncidentsView(incidentService, zoneService, utilisateurConnecte);
        setContenuCentral(vueIncidents.getVue());
    }

    private void ouvrirInterventions() {
        InterventionsView vueInterventions = new InterventionsView(interventionService, incidentService, utilisateurConnecte);
        setContenuCentral(vueInterventions.getVue());
    }

    /** Sauvegarde toutes les données (utilisateurs, zones, mesures, seuils, alertes, incidents, interventions, rapports). */
    private void sauvegarder() {
        rapportService.sauvegarderToutesLesDonnees();
    }

    private Button boutonTendance() {
        Button btn = creerBoutonMenu("Tendance et prévision", Theme.TENDANCE);
        btn.setOnAction(e -> { activer(btn); ouvrirTendance(); });
        return btn;
    }

    private void ouvrirTendance() {
        TendanceView vue = new TendanceView(zoneService, alerteService);
        setContenuCentral(vue.getVue());
    }

    private void ouvrirParametres() {
        ParametresView vue = new ParametresView(utilisateurConnecte, this::sauvegarder, zoneService.getGenerateur(),
                this::rechargerSurTableauDeBord);
        setContenuCentral(vue.getVue());
    }

    /** Relit toutes les données (après un chargement d'exemples) et ouvre le tableau de bord, rempli. */
    private void rechargerSurTableauDeBord() {
        NavigationView nv = new NavigationView(stage, utilisateurService, utilisateurConnecte);
        nv.afficher();
        nv.btnDashboard.fire();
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
        TableauDeBordView dashboardView = new TableauDeBordView(rapportService, utilisateurConnecte,
                this::rechargerSurTableauDeBord);
        setContenuCentral(dashboardView.getVue());
    }

    private void ouvrirHistoriqueRapports() {
        HistoriqueRapportsView historiqueView = new HistoriqueRapportsView(rapportService, utilisateurConnecte);
        setContenuCentral(historiqueView.getVue());
    }

    public void setContenuCentral(Node contenu) {
        if (root.getCenter() != null) {
            sauvegarder();   // on enregistre ce qui a été fait sur l'écran précédent
        }
        root.setCenter(contenu);
    }

    private Button creerBoutonMenu(String texte, String icone) {
        Button btn = new Button(texte, Theme.icone(icone, 15));
        btn.getStyleClass().setAll("button", "element-lateral");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        return btn;
    }
}