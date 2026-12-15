package Views;

import Models.Alerte;
import Models.MesureEau;
import Models.NiveauAlerte;
import Models.Parametre;
import Models.Seuil;
import Models.TypeZone;
import Models.Utilisateur;
import Models.ZoneSurveillance;
import Services.AlerteService;
import Services.ZoneService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Écran « Zones & mesures » :
 * - à gauche, les zones suivies avec leur état (badge Alerte / Avertissement) et une recherche instantanée ;
 * - onglet « Mesures » : bandeau d'état, nouveau relevé avec une jauge par paramètre, dernières mesures ;
 * - onglet « Carte » : carte interactive, fiche du lieu et, pour l'administrateur, la fiche de la zone
 *   (un clic sur la carte place la zone, le repère peut être déplacé à la souris) ;
 * - après chaque mesure, vérification des seuils (interface Verifiable) et création des alertes.
 *
 * @author Jassim Abrougi (Étudiant 2)
 */
public class ZonesMesuresView {
    private static final Parametre[] PARAMETRES = {Parametre.PH, Parametre.TEMPERATURE, Parametre.TURBIDITE, Parametre.CONDUCTIVITE};
    private static final String[] NOMS = {"pH", "Température", "Turbidité", "Conductivité"};
    private static final String[] UNITES = {"sans unité", "en °C", "en NTU", "en µS/cm"};
    private static final String[] SUFFIXES = {"", " °C", " NTU", " µS/cm"};
    private static final String[] EXEMPLES = {"ex. 7.2", "ex. 18.5", "ex. 3.1", "ex. 850"};

    private ZoneService zoneService;
    private AlerteService alerteService;
    private Utilisateur utilisateurConnecte;

    private ListView<ZoneSurveillance> listeZones;
    private TableView<MesureEau> tableMesures;
    private Label lblZoneSelectionnee;
    private Label lblLieu;
    private Label badgeEtat;
    private Label lblMessage;
    private HBox bandeau;
    private Label lblBandeau;
    private TabPane onglets;
    private ZoneSurveillance zoneAffichee;
    private Tab ongletCarte;

    // Nouveau relevé : un champ, une jauge et un état par paramètre
    private final TextField[] champs = new TextField[4];
    private final JaugePlage[] jauges = new JaugePlage[4];
    private final Label[] etats = new Label[4];
    private TextField champPh;
    private TextField champTemperature;
    private TextField champTurbidite;
    private TextField champConductivite;

    // Carte interactive et fiche du lieu
    private CarteZonesView carte;
    private VBox ficheLieu;
    private Label lblResumeCarte;

    // Fiche de la zone (administrateur)
    private TextField champNomZone;
    private TextField champLocalisation;
    private ComboBox<TypeZone> comboType;
    private Spinner<Integer> spinnerPriorite;
    private TextField champLatitude;
    private TextField champLongitude;
    private Label lblTitreFiche;
    private Label lblMessageFiche;
    private Button btnModifier;
    private Button btnSupprimer;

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
        lblMessage = new Label();
        lblMessage.setWrapText(true);
        lblMessage.setMinHeight(Region.USE_PREF_SIZE);
        lblMessage.managedProperty().bind(lblMessage.textProperty().isNotEmpty());
        lblMessage.visibleProperty().bind(lblMessage.textProperty().isNotEmpty());

        carte = new CarteZonesView(alerteService);
        carte.setSurZoneChoisie(id -> {
            ZoneSurveillance z = zoneService.trouverZoneParId(id);
            if (z != null) {
                listeZones.getSelectionModel().select(z);
                listeZones.scrollTo(z);
            }
        });

        VBox panneauZones = creerPanneauZones();
        onglets = new TabPane();
        onglets.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        onglets.getTabs().add(new Tab("Mesures", creerPanneauMesures()));
        ongletCarte = new Tab("Carte", creerPanneauCarte());
        onglets.getTabs().add(ongletCarte);
        onglets.getSelectionModel().selectedItemProperty().addListener((o, a, n) -> lblMessage.setText(""));
        VBox.setVgrow(onglets, Priority.ALWAYS);

        VBox droite = new VBox(10, creerEntete(), lblMessage, onglets);
        HBox.setHgrow(droite, Priority.ALWAYS);

        HBox contenu = new HBox(18, panneauZones, droite);
        VBox.setVgrow(contenu, Priority.ALWAYS);

        VBox conteneur = new VBox(contenu);
        conteneur.setPadding(new Insets(18, 20, 18, 20));

        rafraichirZones(zoneService.getZones());
        if (!listeZones.getItems().isEmpty()) {
            listeZones.getSelectionModel().selectFirst();
        } else {
            afficherZone(null);
        }
        if (estAdministrateur()) {
            onglets.getSelectionModel().select(ongletCarte);   // l'administrateur gère les lieux
        }
        return conteneur;
    }

    // ===================== En-tête : la zone choisie =====================

    private HBox creerEntete() {
        lblZoneSelectionnee = new Label("Aucune zone sélectionnée");
        lblZoneSelectionnee.getStyleClass().add("titre-ecran");
        lblLieu = new Label();
        lblLieu.getStyleClass().add("sous-titre-ecran");
        VBox titres = new VBox(2, lblZoneSelectionnee, lblLieu);
        badgeEtat = new Label();
        badgeEtat.getStyleClass().add("badge");
        badgeEtat.setMinWidth(Region.USE_PREF_SIZE);
        lblLieu.setWrapText(true);
        titres.setMinWidth(0);
        HBox.setHgrow(titres, Priority.ALWAYS);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox entete = new HBox(12, titres, espace, badgeEtat);
        entete.setAlignment(Pos.CENTER_LEFT);
        return entete;
    }

    // ===================== Panneau de gauche : zones =====================

    private VBox creerPanneauZones() {
        Label sousTitre = new Label("Zones suivies");
        sousTitre.getStyleClass().add("titre-carte");

        TextField champRecherche = new TextField();
        champRecherche.setPromptText("Rechercher une zone…");
        champRecherche.textProperty().addListener((o, a, texte) -> rafraichirZones(
                texte == null || texte.trim().isEmpty() ? zoneService.getZones() : zoneService.rechercherZones(texte)));

        listeZones = new ListView<ZoneSurveillance>();
        listeZones.setPlaceholder(new Label("Aucune zone ne correspond."));
        listeZones.setCellFactory(l -> new CelluleZone());
        listeZones.setFixedCellSize(54);
        VBox.setVgrow(listeZones, Priority.ALWAYS);
        listeZones.getSelectionModel().selectedItemProperty().addListener(
                (obs, ancienne, nouvelle) -> afficherZone(nouvelle));

        VBox panneau = new VBox(10, sousTitre, champRecherche, listeZones);
        if (estAdministrateur()) {
            Button btnNouvelle = new Button("Nouvelle zone");
            btnNouvelle.getStyleClass().add("bouton-principal");
            btnNouvelle.setMaxWidth(Double.MAX_VALUE);
            btnNouvelle.setOnAction(e -> nouvelleZone());
            panneau.getChildren().add(1, btnNouvelle);
        }
        panneau.setPrefWidth(330);
        panneau.setMinWidth(270);
        return panneau;
    }

    /** Une zone dans la liste : épingle colorée, nom, type et priorité, badge d'état. */
    private class CelluleZone extends ListCell<ZoneSurveillance> {
        CelluleZone() {
            setPrefWidth(0);   // la cellule suit la largeur de la liste (le badge n'est jamais coupé)
        }

        @Override
        protected void updateItem(ZoneSurveillance z, boolean vide) {
            super.updateItem(z, vide);
            if (vide || z == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            NiveauAlerte n = niveauZone(z);
            Region epingle = Theme.icone(Theme.ZONE, 16);
            epingle.getStyleClass().setAll("zone-epingle");
            if (n == NiveauAlerte.ALERTE) {
                epingle.getStyleClass().add("zone-epingle-alerte");
            } else if (n == NiveauAlerte.AVERTISSEMENT) {
                epingle.getStyleClass().add("zone-epingle-avert");
            }
            Label nom = new Label(z.getNom());
            nom.getStyleClass().add("zone-nom");
            Label detail = new Label(z.getType().getLibelle() + " · priorité " + z.getPriorite()
                    + (z.aDesCoordonnees() ? "" : " · non placée"));
            detail.getStyleClass().add("zone-detail");
            VBox textes = new VBox(1, nom, detail);
            textes.setMinWidth(0);
            HBox.setHgrow(textes, Priority.ALWAYS);
            HBox ligne = new HBox(10, epingle, textes);
            ligne.setAlignment(Pos.CENTER_LEFT);
            if (n != null) {
                ligne.getChildren().add(badge(n));
            }
            setText(null);
            setGraphic(ligne);
        }
    }

    private static Label badge(NiveauAlerte n) {
        Label b = new Label(n == NiveauAlerte.ALERTE ? "Alerte" : "Avertissement");
        b.getStyleClass().addAll("badge", n == NiveauAlerte.ALERTE ? "badge-alerte" : "badge-avert");
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    // ===================== Onglet Mesures =====================

    private Node creerPanneauMesures() {
        lblBandeau = new Label();
        lblBandeau.setWrapText(true);
        lblBandeau.setMinHeight(Region.USE_PREF_SIZE);
        bandeau = new HBox(10, Theme.icone(Theme.TRIANGLE, 15), lblBandeau);
        bandeau.setAlignment(Pos.CENTER_LEFT);
        bandeau.getStyleClass().add("bandeau");

        tableMesures = new TableView<MesureEau>();
        tableMesures.setPlaceholder(new Label("Aucune mesure pour cette zone : saisissez un relevé ou simulez une mesure."));
        tableMesures.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tableMesures.setFixedCellSize(34);
        TableColumn<MesureEau, String> colDate = new TableColumn<MesureEau, String>("Heure");
        colDate.setCellValueFactory(new PropertyValueFactory<MesureEau, String>("date"));
        colDate.setCellFactory(c -> new TableCell<MesureEau, String>() {
            @Override
            protected void updateItem(String d, boolean vide) {
                super.updateItem(d, vide);
                setText(vide || d == null ? null : dateLisible(d));
            }
        });
        colDate.setPrefWidth(150);
        tableMesures.getColumns().add(colDate);
        tableMesures.getColumns().add(colonneValeur("pH", "ph", 0));
        tableMesures.getColumns().add(colonneValeur("Température", "temperature", 1));
        tableMesures.getColumns().add(colonneValeur("Turbidité", "turbidite", 2));
        tableMesures.getColumns().add(colonneValeur("Conductivité", "conductivite", 3));
        TableColumn<MesureEau, String> colSource = new TableColumn<MesureEau, String>("Origine");
        colSource.setCellValueFactory(new PropertyValueFactory<MesureEau, String>("source"));
        tableMesures.getColumns().add(colSource);
        VBox.setVgrow(tableMesures, Priority.ALWAYS);
        tableMesures.setMinHeight(150);

        Label titreTable = new Label("Dernières mesures");
        titreTable.getStyleClass().add("titre-carte");
        Label legende = new Label("▲ valeur hors seuil");
        legende.getStyleClass().add("aide");
        Region e = new Region();
        HBox.setHgrow(e, Priority.ALWAYS);
        HBox enteteTable = new HBox(8, titreTable, e, legende);
        enteteTable.setAlignment(Pos.CENTER_LEFT);
        VBox carteTable = new VBox(8, enteteTable, tableMesures);
        carteTable.getStyleClass().add(Effets.CARTE);
        VBox.setVgrow(carteTable, Priority.ALWAYS);

        VBox panneau = new VBox(12, bandeau);
        if (peutSaisirMesures()) {
            panneau.getChildren().add(creerReleve());
        }
        panneau.getChildren().add(carteTable);
        return panneau;
    }

    /** Colonne d'un paramètre : valeur avec unité, en corail (▲) si elle sort du seuil. */
    private TableColumn<MesureEau, Double> colonneValeur(String titre, String propriete, int i) {
        TableColumn<MesureEau, Double> c = new TableColumn<MesureEau, Double>(titre);
        c.setCellValueFactory(new PropertyValueFactory<MesureEau, Double>(propriete));
        c.setCellFactory(col -> new TableCell<MesureEau, Double>() {
            @Override
            protected void updateItem(Double v, boolean vide) {
                super.updateItem(v, vide);
                getStyleClass().removeAll("valeur-hors", "valeur-avert");
                if (vide || v == null) {
                    setText(null);
                    return;
                }
                NiveauAlerte n = niveau(PARAMETRES[i], v);
                setText(Saisie.format(v) + SUFFIXES[i] + (n != null ? "  ▲" : ""));
                if (n != null) {
                    getStyleClass().add(n == NiveauAlerte.ALERTE ? "valeur-hors" : "valeur-avert");
                }
            }
        });
        return c;
    }

    /** « Nouveau relevé » : une ligne par paramètre (jauge, champ, état), mise à jour pendant la frappe. */
    private VBox creerReleve() {
        Label titre = new Label("Nouveau relevé");
        titre.getStyleClass().add("titre-carte");
        titre.setMinWidth(Region.USE_PREF_SIZE);
        Label aide = new Label("La bande verte marque la plage normale, l'ambre la marge d'avertissement. Le trait indique la dernière mesure.");
        aide.getStyleClass().add("aide");
        aide.setWrapText(true);
        aide.setMinHeight(Region.USE_PREF_SIZE);
        HBox.setHgrow(aide, Priority.ALWAYS);
        aide.setMaxWidth(Double.MAX_VALUE);
        aide.setAlignment(Pos.CENTER_RIGHT);
        HBox entete = new HBox(16, titre, aide);
        entete.setAlignment(Pos.CENTER_LEFT);

        GridPane grille = new GridPane();
        grille.setHgap(16);
        ColumnConstraints cNom = new ColumnConstraints(110);
        ColumnConstraints cJauge = new ColumnConstraints(140, 300, Double.MAX_VALUE);
        cJauge.setHgrow(Priority.ALWAYS);
        ColumnConstraints cChamp = new ColumnConstraints(100);
        ColumnConstraints cEtat = new ColumnConstraints(150, 210, 230);
        grille.getColumnConstraints().addAll(cNom, cJauge, cChamp, cEtat);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            Label nom = new Label(NOMS[i]);
            nom.getStyleClass().add("zone-nom");
            Label unite = new Label(UNITES[i]);
            unite.getStyleClass().add("zone-detail");
            VBox nomUnite = new VBox(0, nom, unite);
            jauges[i] = new JaugePlage();
            champs[i] = new TextField();
            champs[i].setPromptText(EXEMPLES[i]);
            champs[i].setAlignment(Pos.CENTER_RIGHT);
            Saisie.nombre(champs[i], PARAMETRES[i] == Parametre.TEMPERATURE);
            champs[i].textProperty().addListener((o, a, n) -> majLigne(k));
            champs[i].setOnAction(ev -> enregistrerMesure());
            etats[i] = new Label();
            etats[i].setWrapText(true);
            etats[i].setMinHeight(Region.USE_PREF_SIZE);
            etats[i].setMaxWidth(Double.MAX_VALUE);
            grille.addRow(i, nomUnite, jauges[i], champs[i], etats[i]);
            for (Node n : new Node[] {nomUnite, jauges[i], champs[i], etats[i]}) {
                GridPane.setMargin(n, new Insets(8, 0, 8, 0));
            }
        }
        champPh = champs[0];
        champTemperature = champs[1];
        champTurbidite = champs[2];
        champConductivite = champs[3];

        Button btnEnregistrer = new Button("Enregistrer la mesure");
        btnEnregistrer.getStyleClass().add("bouton-principal");
        Button btnSimuler = new Button("Simuler une mesure");
        btnEnregistrer.setOnAction(ev -> enregistrerMesure());
        btnSimuler.setOnAction(ev -> simulerMesure());
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label astuce = new Label("Entrée : enregistrer");
        astuce.getStyleClass().add("aide");
        HBox boutons = new HBox(10, astuce, espace, btnSimuler, btnEnregistrer);
        boutons.setAlignment(Pos.CENTER_RIGHT);

        VBox carteReleve = new VBox(6, entete, grille, boutons);
        carteReleve.getStyleClass().add(Effets.CARTE);
        return carteReleve;
    }

    /** Met à jour la jauge et l'état d'un paramètre (valeur saisie, sinon dernière mesure). */
    private void majLigne(int i) {
        if (jauges[i] == null) {
            return;
        }
        Parametre p = PARAMETRES[i];
        ZoneSurveillance z = listeZones == null ? null : listeZones.getSelectionModel().getSelectedItem();
        MesureEau derniere = z == null ? null : z.getDerniereMesure();
        Seuil s = alerteService == null ? null : alerteService.trouverSeuil(p);
        jauges[i].setPlage(p, s);
        jauges[i].setValeur(derniere == null ? null : derniere.getValeur(p));

        String texte = champs[i].getText() == null ? "" : champs[i].getText().trim();
        Double saisie = Saisie.lire(champs[i]);
        String erreur = texte.isEmpty() ? null
                : Saisie.verifierNombre(champs[i], NOMS[i], p.getBornePlausibleMin(), p.getBornePlausibleMax(), false);
        if (texte.isEmpty()) {
            Saisie.erreur(champs[i], null);
        }
        jauges[i].setSaisie(erreur == null ? saisie : null);

        Double v;
        String prefixe;
        if (erreur != null) {
            etat(etats[i], "Entre " + Saisie.format(p.getBornePlausibleMin()) + " et " + Saisie.format(p.getBornePlausibleMax()), "valeur-hors");
            return;
        } else if (saisie != null) {
            v = saisie;
            prefixe = "Valeur saisie";
        } else if (derniere != null) {
            v = derniere.getValeur(p);
            prefixe = "Dernière valeur";
        } else {
            etat(etats[i], "Pas encore de mesure", "aide");
            return;
        }
        NiveauAlerte n = niveau(p, v);
        if (s == null) {
            etat(etats[i], prefixe + " (pas de seuil)", "aide");
        } else if (n == NiveauAlerte.ALERTE) {
            etat(etats[i], prefixe + " hors seuil", "valeur-hors");
        } else if (n == NiveauAlerte.AVERTISSEMENT) {
            etat(etats[i], prefixe + " proche du seuil", "valeur-avert");
        } else {
            etat(etats[i], prefixe + " normale", "message-ok");
        }
    }

    private static void etat(Label l, String texte, String classe) {
        l.getStyleClass().removeAll("valeur-hors", "valeur-avert", "message-ok", "aide");
        l.getStyleClass().add(classe);
        l.setText(texte);
    }

    private void enregistrerMesure() {
        ZoneSurveillance zone = listeZones.getSelectionModel().getSelectedItem();
        if (zone == null) {
            afficherErreur("Sélectionnez d'abord une zone dans la liste.");
            return;
        }
        String premiere = null;
        for (int i = 0; i < 4; i++) {
            Parametre p = PARAMETRES[i];
            String m = Saisie.verifierNombre(champs[i], NOMS[i], p.getBornePlausibleMin(), p.getBornePlausibleMax(), true);
            if (m != null && premiere == null) {
                premiere = m;
                champs[i].requestFocus();
            }
        }
        if (premiere != null) {
            afficherErreur(premiere);
            return;
        }
        try {
            MesureEau m = zoneService.enregistrerMesure(zone, Saisie.lire(champPh), Saisie.lire(champTemperature),
                    Saisie.lire(champTurbidite), Saisie.lire(champConductivite));
            for (TextField c : champs) {
                c.clear();
            }
            List<Alerte> alertes = verifierSeuils(m);
            apresMesure(zone);
            afficherResultat("Mesure enregistrée pour « " + zone.getNom() + " ».", alertes);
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
        List<Alerte> alertes = verifierSeuils(m);
        apresMesure(zone);
        afficherResultat("Mesure simulée enregistrée pour « " + zone.getNom() + " » (pH " + Saisie.format(m.getPh())
                + ", turbidité " + Saisie.format(m.getTurbidite()) + " NTU).", alertes);
    }

    private void apresMesure(ZoneSurveillance zone) {
        listeZones.refresh();
        afficherZone(zone);
        rafraichirCarte();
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
        StringBuilder details = new StringBuilder();
        for (Alerte a : alertes) {
            if (a.getNiveau() == NiveauAlerte.ALERTE) {
                grave = true;
            }
            details.append(details.length() == 0 ? "" : ", ").append(a.getParametre().getLibelle())
                    .append(" = ").append(Saisie.format(a.getValeurObservee()));
        }
        Saisie.message(lblMessage, texte + " ⚠ " + alertes.size() + " alerte(s) créée(s) pour le responsable : " + details + ".", false);
        if (!grave) {
            lblMessage.getStyleClass().remove("message-erreur");
            lblMessage.getStyleClass().add("valeur-avert");
        }
    }

    // ===================== Onglet Carte : carte, fiche du lieu, fiche de la zone =====================

    private Node creerPanneauCarte() {
        lblResumeCarte = new Label();
        lblResumeCarte.getStyleClass().add("aide");
        Label aideCarte = new Label(estAdministrateur()
                ? "Molette : zoom · glisser : déplacer · clic sur un symbole : choisir la zone · clic ailleurs : placer la zone"
                : "Molette : zoom · glisser : déplacer · clic sur un symbole : choisir la zone");
        aideCarte.getStyleClass().add("aide");
        aideCarte.setWrapText(true);
        aideCarte.setMinHeight(Region.USE_PREF_SIZE);
        Node vueCarte = carte.getVue();
        VBox gauche = new VBox(6, lblResumeCarte, vueCarte, aideCarte);
        VBox.setVgrow(vueCarte, Priority.ALWAYS);
        HBox.setHgrow(gauche, Priority.ALWAYS);

        ficheLieu = new VBox(8);
        ficheLieu.getStyleClass().add(Effets.CARTE);
        VBox cote = new VBox(12, ficheLieu);
        if (estAdministrateur()) {
            cote.getChildren().add(creerFicheZone());
            carte.activerPlacement(true);
            carte.setSurPosition((lat, lon) -> {
                champLatitude.setText(String.format(java.util.Locale.FRANCE, "%.5f", lat));
                champLongitude.setText(String.format(java.util.Locale.FRANCE, "%.5f", lon));
                Saisie.message(lblMessageFiche, "Position choisie sur la carte. Enregistrez pour la garder.", true);
            });
        }
        ScrollPane defilement = new ScrollPane(cote);
        defilement.setFitToWidth(true);
        defilement.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        defilement.setPrefWidth(330);
        defilement.setMinWidth(300);

        HBox panneau = new HBox(14, gauche, defilement);
        panneau.setPadding(new Insets(4, 0, 0, 0));
        return panneau;
    }

    /** Fiche du lieu de la zone choisie : type, priorité, coordonnées, dernière mesure. */
    private void majFicheLieu(ZoneSurveillance z) {
        ficheLieu.getChildren().clear();
        Label titre = new Label("Fiche du lieu");
        titre.getStyleClass().add("libelle-champ");
        ficheLieu.getChildren().add(titre);
        if (z == null) {
            Label vide = new Label("Choisissez une zone dans la liste ou sur la carte.");
            vide.getStyleClass().add("aide");
            vide.setWrapText(true);
            ficheLieu.getChildren().add(vide);
            return;
        }
        Label nom = new Label(z.getNom());
        nom.getStyleClass().add("grand-chiffre");
        nom.setWrapText(true);
        Label lieu = new Label(z.getLocalisation().isEmpty() ? "Pas de description du lieu" : z.getLocalisation());
        lieu.getStyleClass().add("sous-titre-ecran");
        lieu.setWrapText(true);

        Label type = new Label(z.getType().getLibelle());
        type.getStyleClass().addAll("badge", "badge-neutre");
        HBox puces = new HBox(6, type);
        NiveauAlerte n = niveauZone(z);
        if (n != null) {
            puces.getChildren().add(badge(n));
        } else if (z.getDerniereMesure() != null) {
            Label ok = new Label("Dans la norme");
            ok.getStyleClass().addAll("badge", "badge-ok");
            puces.getChildren().add(ok);
        }

        StringBuilder points = new StringBuilder();
        for (int i = 1; i <= ZoneSurveillance.PRIORITE_MAX; i++) {
            points.append(i <= z.getPriorite() ? "●" : "○");
        }
        GridPane infos = new GridPane();
        infos.setHgap(14);
        infos.setVgap(8);
        infos.addRow(0, petit("Priorité"), valeur(points + "  " + z.getPriorite() + " sur " + ZoneSurveillance.PRIORITE_MAX));
        if (z.aDesCoordonnees()) {
            infos.addRow(1, petit("Latitude"), valeur(coordonnee(z.getLatitude(), "N", "S")));
            infos.addRow(2, petit("Longitude"), valeur(coordonnee(z.getLongitude(), "E", "O")));
        } else {
            Label np = valeur(estAdministrateur() ? "Non placée : cliquez sur la carte" : "Non placée sur la carte");
            np.getStyleClass().add("valeur-avert");
            infos.addRow(1, petit("Position"), np);
        }
        MesureEau m = z.getDerniereMesure();
        infos.addRow(3, petit("Mesures"), valeur(z.getNombreMesures() == 0 ? "aucune" : String.valueOf(z.getNombreMesures())));
        if (m != null) {
            infos.addRow(4, petit("Dernière"), valeur(dateLisible(m.getDate())));
        }
        ficheLieu.getChildren().addAll(nom, lieu, puces, infos);

        if (m != null) {
            GridPane valeurs = new GridPane();
            valeurs.setHgap(10);
            valeurs.setVgap(6);
            for (int i = 0; i < 4; i++) {
                Label v = new Label(Saisie.format(m.getValeur(PARAMETRES[i])) + SUFFIXES[i]);
                v.getStyleClass().add("zone-nom");
                NiveauAlerte ni = niveau(PARAMETRES[i], m.getValeur(PARAMETRES[i]));
                if (ni != null) {
                    v.setText(v.getText() + " ▲");
                    v.getStyleClass().add(ni == NiveauAlerte.ALERTE ? "valeur-hors" : "valeur-avert");
                }
                VBox bloc = new VBox(0, petit(NOMS[i]), v);
                valeurs.add(bloc, i % 2, i / 2);
            }
            ficheLieu.getChildren().add(valeurs);
        }
    }

    private static Label petit(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("aide");
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    private static Label valeur(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill: -ag-encre;");
        l.setWrapText(true);
        return l;
    }

    private static String coordonnee(double v, String positif, String negatif) {
        return String.format(java.util.Locale.FRANCE, "%.4f° %s", Math.abs(v), v >= 0 ? positif : negatif);
    }

    /** Fiche de la zone (administrateur) : libellés au-dessus des champs, rien n'est tronqué. */
    private VBox creerFicheZone() {
        lblTitreFiche = new Label("Modifier la zone");
        lblTitreFiche.getStyleClass().add("titre-carte");

        champNomZone = new TextField();
        champNomZone.setPromptText("Nom de la zone");
        champLocalisation = new TextField();
        champLocalisation.setPromptText("ex. Plage de Gabès, côté nord");
        comboType = new ComboBox<TypeZone>();
        comboType.getItems().addAll(TypeZone.values());
        comboType.setValue(TypeZone.PLAGE);
        comboType.setMaxWidth(Double.MAX_VALUE);
        spinnerPriorite = new Spinner<Integer>(ZoneSurveillance.PRIORITE_MIN, ZoneSurveillance.PRIORITE_MAX, 3);
        spinnerPriorite.setMaxWidth(Double.MAX_VALUE);
        champLatitude = new TextField();
        champLatitude.setPromptText("ex. 33,905");
        champLongitude = new TextField();
        champLongitude.setPromptText("ex. 10,115");
        Saisie.nombre(champLatitude, true);
        Saisie.nombre(champLongitude, true);
        champNomZone.textProperty().addListener((o, a, n) -> Saisie.erreur(champNomZone,
                n.isEmpty() ? null : Saisie.verifierTexte(n, "Nom", 60, true)));
        champLatitude.textProperty().addListener((o, a, n) -> verifierPosition());
        champLongitude.textProperty().addListener((o, a, n) -> verifierPosition());

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(4);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        grille.getColumnConstraints().addAll(c1, c2);
        grille.add(libelle("Nom"), 0, 0, 2, 1);
        grille.add(champNomZone, 0, 1, 2, 1);
        grille.add(libelle("Lieu"), 0, 2, 2, 1);
        grille.add(champLocalisation, 0, 3, 2, 1);
        grille.add(libelle("Type"), 0, 4);
        grille.add(libelle("Priorité (1 à 5)"), 1, 4);
        grille.add(comboType, 0, 5);
        grille.add(spinnerPriorite, 1, 5);
        grille.add(libelle("Latitude"), 0, 6);
        grille.add(libelle("Longitude"), 1, 6);
        grille.add(champLatitude, 0, 7);
        grille.add(champLongitude, 1, 7);

        Label astuce = new Label("Cliquez sur la carte pour placer la zone, puis faites glisser le repère pour ajuster.");
        astuce.getStyleClass().add("aide");
        astuce.setWrapText(true);
        astuce.setMinHeight(Region.USE_PREF_SIZE);

        Button btnAjouter = new Button("Ajouter comme nouvelle zone");
        btnAjouter.setMaxWidth(Double.MAX_VALUE);
        btnModifier = new Button("Enregistrer les modifications");
        btnModifier.getStyleClass().add("bouton-principal");
        btnModifier.setMaxWidth(Double.MAX_VALUE);
        btnSupprimer = new Button("Supprimer la zone");
        btnSupprimer.getStyleClass().add("bouton-danger");
        btnSupprimer.setMaxWidth(Double.MAX_VALUE);
        // Rouge et actif seulement quand une zone est sélectionnée
        btnSupprimer.disableProperty().bind(listeZones.getSelectionModel().selectedItemProperty().isNull());
        btnModifier.disableProperty().bind(listeZones.getSelectionModel().selectedItemProperty().isNull());
        btnAjouter.setOnAction(e -> ajouterZone());
        btnModifier.setOnAction(e -> modifierZone());
        btnSupprimer.setOnAction(e -> supprimerZone());

        lblMessageFiche = new Label();
        lblMessageFiche.setWrapText(true);
        lblMessageFiche.setMinHeight(Region.USE_PREF_SIZE);

        VBox fiche = new VBox(8, lblTitreFiche, grille, astuce, btnModifier, btnAjouter, btnSupprimer, lblMessageFiche);
        fiche.getStyleClass().add(Effets.CARTE);
        return fiche;
    }

    private static Label libelle(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("libelle-champ");
        GridPane.setMargin(l, new Insets(6, 0, 0, 0));
        return l;
    }

    /** Vérifie la latitude et la longitude pendant la frappe et place le repère sur la carte. */
    private String verifierPosition() {
        String mLat = Saisie.verifierNombre(champLatitude, "Latitude", -90, 90, false);
        String mLon = Saisie.verifierNombre(champLongitude, "Longitude", -180, 180, false);
        Double lat = Saisie.lire(champLatitude), lon = Saisie.lire(champLongitude);
        if (mLat == null && mLon == null && lat != null && lon != null) {
            carte.placerRepere(lat, lon);
        } else {
            carte.placerRepere(null, null);
        }
        if (mLat != null) {
            return mLat;
        }
        if (mLon != null) {
            return mLon;
        }
        if ((lat == null) != (lon == null)) {
            return "Indiquez la latitude et la longitude, ou laissez les deux vides.";
        }
        return null;
    }

    /** Vide la fiche pour saisir une nouvelle zone (aucune zone sélectionnée). */
    private void nouvelleZone() {
        listeZones.getSelectionModel().clearSelection();
        viderFormulaireZone();
        lblTitreFiche.setText("Nouvelle zone");
        onglets.getSelectionModel().select(ongletCarte);
        Saisie.message(lblMessageFiche, "Remplissez la fiche et cliquez sur la carte pour placer la zone.", true);
        champNomZone.requestFocus();
    }

    /** Contrôles communs à l'ajout et à la modification ; renvoie le message d'erreur. */
    private String verifierFicheZone() {
        String m = Saisie.verifierTexte(champNomZone.getText(), "Nom", 60, true);
        Saisie.erreur(champNomZone, m);
        if (m != null) {
            return m;
        }
        m = Saisie.verifierTexte(champLocalisation.getText(), "Lieu", 120, false);
        Saisie.erreur(champLocalisation, m);
        if (m != null) {
            return m;
        }
        return verifierPosition();
    }

    private void ajouterZone() {
        String m = verifierFicheZone();
        if (m != null) {
            Saisie.message(lblMessageFiche, m, false);
            return;
        }
        try {
            ZoneSurveillance z = zoneService.ajouterZone(champNomZone.getText(), champLocalisation.getText(),
                    comboType.getValue(), spinnerPriorite.getValue(), Saisie.lire(champLatitude), Saisie.lire(champLongitude));
            rafraichirZones(zoneService.getZones());
            listeZones.getSelectionModel().select(z);
            Saisie.message(lblMessageFiche, "Zone « " + z.getNom() + " » ajoutée.", true);
            afficherSucces("Zone « " + z.getNom() + " » ajoutée.");
        } catch (IllegalArgumentException ex) {
            Saisie.message(lblMessageFiche, ex.getMessage(), false);
        }
    }

    private void modifierZone() {
        ZoneSurveillance z = listeZones.getSelectionModel().getSelectedItem();
        if (z == null) {
            Saisie.message(lblMessageFiche, "Sélectionnez une zone à modifier.", false);
            return;
        }
        String m = verifierFicheZone();
        if (m != null) {
            Saisie.message(lblMessageFiche, m, false);
            return;
        }
        try {
            zoneService.modifierZone(z, champNomZone.getText(), champLocalisation.getText(),
                    comboType.getValue(), spinnerPriorite.getValue(), Saisie.lire(champLatitude), Saisie.lire(champLongitude));
            rafraichirZones(zoneService.getZones());
            listeZones.getSelectionModel().select(z);
            afficherZone(z);
            Saisie.message(lblMessageFiche, "Zone « " + z.getNom() + " » modifiée.", true);
        } catch (IllegalArgumentException ex) {
            Saisie.message(lblMessageFiche, ex.getMessage(), false);
        }
    }

    private void supprimerZone() {
        ZoneSurveillance z = listeZones.getSelectionModel().getSelectedItem();
        if (z == null) {
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Supprimer la zone « " + z.getNom() + " » et ses " + z.getNombreMesures() + " mesure(s) ?",
                ButtonType.YES, ButtonType.NO);
        confirmation.setTitle("Confirmation");
        confirmation.setHeaderText(null);
        Theme.appliquer(confirmation);
        confirmation.showAndWait().ifPresent(reponse -> {
            if (reponse == ButtonType.YES) {
                zoneService.supprimerZone(z.getId());
                rafraichirZones(zoneService.getZones());
                listeZones.getSelectionModel().clearSelection();
                viderFormulaireZone();
                Saisie.message(lblMessageFiche, "Zone supprimée.", true);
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
        Saisie.erreur(champNomZone, null);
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

    /** Met à jour les symboles de la carte et le résumé des états. */
    private void rafraichirCarte() {
        if (carte == null) {
            return;
        }
        carte.afficherZones(zoneService.getZones());
        carte.selectionner(listeZones.getSelectionModel().getSelectedItem());
        int alerte = 0, avert = 0, ok = 0, nonPlacees = 0;
        for (ZoneSurveillance z : zoneService.getZones()) {
            NiveauAlerte n = niveauZone(z);
            if (n == NiveauAlerte.ALERTE) {
                alerte++;
            } else if (n == NiveauAlerte.AVERTISSEMENT) {
                avert++;
            } else {
                ok++;
            }
            if (!z.aDesCoordonnees()) {
                nonPlacees++;
            }
        }
        lblResumeCarte.setText(zoneService.getZones().size() + " zone(s) · " + alerte + " en alerte · " + avert
                + " en avertissement · " + ok + " dans la norme"
                + (nonPlacees > 0 ? " · " + nonPlacees + " non placée(s) sur la carte" : ""));
    }

    private void afficherZone(ZoneSurveillance zone) {
        if (lblMessage != null && zone != null && zone != zoneAffichee) {
            lblMessage.setText("");   // le message concernait la zone précédente
        }
        zoneAffichee = zone;
        if (carte != null) {
            carte.selectionner(zone);   // la carte se centre sur la zone choisie
        }
        majBandeau(zone);
        if (ficheLieu != null) {
            majFicheLieu(zone);
        }
        for (int i = 0; i < 4; i++) {
            majLigne(i);
        }
        if (zone == null) {
            lblZoneSelectionnee.setText(estAdministrateur() ? "Nouvelle zone" : "Aucune zone sélectionnée");
            lblLieu.setText("");
            badgeEtat.setVisible(false);
            tableMesures.getItems().clear();
            return;
        }
        lblZoneSelectionnee.setText(zone.getNom());
        lblLieu.setText((zone.getLocalisation().isEmpty() ? "" : zone.getLocalisation() + " · ")
                + zone.getType().getLibelle() + " · priorité " + zone.getPriorite() + " sur " + ZoneSurveillance.PRIORITE_MAX
                + " · " + zone.getNombreMesures() + " mesure(s)");
        NiveauAlerte n = niveauZone(zone);
        badgeEtat.setVisible(zone.getDerniereMesure() != null);
        badgeEtat.getStyleClass().removeAll("badge-alerte", "badge-avert", "badge-ok");
        badgeEtat.getStyleClass().add(n == NiveauAlerte.ALERTE ? "badge-alerte" : n == NiveauAlerte.AVERTISSEMENT ? "badge-avert" : "badge-ok");
        badgeEtat.setText(n == NiveauAlerte.ALERTE ? "Alerte" : n == NiveauAlerte.AVERTISSEMENT ? "Avertissement" : "Dans la norme");

        ArrayList<MesureEau> mesures = zoneService.getMesuresParZone(zone);
        ArrayList<MesureEau> plusRecentes = new ArrayList<MesureEau>();
        for (int i = mesures.size() - 1; i >= 0; i--) {
            plusRecentes.add(mesures.get(i));
        }
        tableMesures.getItems().setAll(plusRecentes);

        if (champNomZone != null) {
            lblTitreFiche.setText("Modifier « " + zone.getNom() + " »");
            champNomZone.setText(zone.getNom());
            champLocalisation.setText(zone.getLocalisation());
            comboType.setValue(zone.getType());
            spinnerPriorite.getValueFactory().setValue(zone.getPriorite());
            champLatitude.setText(zone.aDesCoordonnees() ? String.valueOf(zone.getLatitude()).replace('.', ',') : "");
            champLongitude.setText(zone.aDesCoordonnees() ? String.valueOf(zone.getLongitude()).replace('.', ',') : "");
            carte.placerRepere(null, null);   // la zone a déjà son symbole
            lblMessageFiche.setText("");
        }
    }

    /** Bandeau en haut des mesures : valeurs hors seuil de la dernière mesure, ou tout va bien. */
    private void majBandeau(ZoneSurveillance zone) {
        bandeau.getStyleClass().removeAll("bandeau-alerte", "bandeau-avert", "bandeau-ok", "bandeau-info");
        MesureEau m = zone == null ? null : zone.getDerniereMesure();
        if (m == null) {
            bandeau.getStyleClass().add("bandeau-info");
            lblBandeau.setText(zone == null ? "Choisissez une zone pour voir ses mesures."
                    : "Aucune mesure pour cette zone : faites un premier relevé.");
            return;
        }
        List<String> hors = new ArrayList<String>();
        boolean grave = false;
        for (int i = 0; i < 4; i++) {
            NiveauAlerte n = niveau(PARAMETRES[i], m.getValeur(PARAMETRES[i]));
            if (n != null) {
                hors.add(NOMS[i] + " " + Saisie.format(m.getValeur(PARAMETRES[i])) + SUFFIXES[i]);
                grave = grave || n == NiveauAlerte.ALERTE;
            }
        }
        String quand = heureLisible(m.getDate());
        if (hors.isEmpty()) {
            bandeau.getStyleClass().add("bandeau-ok");
            lblBandeau.setText("Dernière mesure " + quand + " : toutes les valeurs sont dans la norme.");
        } else {
            bandeau.getStyleClass().add(grave ? "bandeau-alerte" : "bandeau-avert");
            String nombre = hors.size() == 1 ? "Une valeur" : (hors.size() == 2 ? "Deux valeurs" : hors.size() + " valeurs");
            lblBandeau.setText(nombre + " hors seuil " + quand + " : " + String.join(", ", hors)
                    + ". Le responsable environnemental a reçu " + (hors.size() == 1 ? "une alerte." : "des alertes."));
        }
    }

    /** Niveau d'une valeur par rapport au seuil de son paramètre (null : normale ou pas de seuil). */
    private NiveauAlerte niveau(Parametre p, double v) {
        Seuil s = alerteService == null ? null : alerteService.trouverSeuil(p);
        if (s == null || !s.estDepasse(v)) {
            return null;
        }
        return s.calculerNiveau(v);
    }

    /** Pire niveau de la dernière mesure d'une zone (null : normale ou pas de mesure). */
    private NiveauAlerte niveauZone(ZoneSurveillance z) {
        MesureEau m = z.getDerniereMesure();
        if (m == null) {
            return null;
        }
        NiveauAlerte pire = null;
        for (Parametre p : PARAMETRES) {
            NiveauAlerte n = niveau(p, m.getValeur(p));
            if (n == NiveauAlerte.ALERTE) {
                return n;
            }
            if (n != null) {
                pire = n;
            }
        }
        return pire;
    }

    /** « Aujourd'hui, 10 h 42 », « Hier, 9 h 05 » ou « 12/12/2026, 18 h 30 ». */
    static String dateLisible(String date) {
        try {
            LocalDateTime d = LocalDateTime.parse(date, MesureEau.FORMAT_DATE);
            String heure = d.getHour() + " h " + String.format("%02d", d.getMinute());
            LocalDate jour = d.toLocalDate();
            if (jour.equals(LocalDate.now())) {
                return "Aujourd'hui, " + heure;
            }
            if (jour.equals(LocalDate.now().minusDays(1))) {
                return "Hier, " + heure;
            }
            return String.format("%02d/%02d/%d, ", jour.getDayOfMonth(), jour.getMonthValue(), jour.getYear()) + heure;
        } catch (RuntimeException e) {
            return date;
        }
    }

    private static String heureLisible(String date) {
        String d = dateLisible(date);
        return d.startsWith("Aujourd'hui, ") ? "à " + d.substring(13) : "le " + d.replace(",", " à");
    }

    private void afficherSucces(String texte) {
        Saisie.message(lblMessage, texte, true);
    }

    private void afficherErreur(String texte) {
        Saisie.message(lblMessage, texte, false);
    }
}
