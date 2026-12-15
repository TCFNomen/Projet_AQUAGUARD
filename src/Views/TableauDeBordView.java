package Views;

import Models.Alerte;
import Models.EtatAlerte;
import Models.Incident;
import Models.Intervention;
import Models.MesureEau;
import Models.NiveauAlerte;
import Models.Parametre;
import Models.Seuil;
import Models.StatutIntervention;
import Models.Utilisateur;
import Models.ZoneSurveillance;
import Services.AlerteService;
import Services.RapportService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

/**
 * Tableau de bord : l'essentiel en un coup d'œil.
 * - chiffres clés (zones, alertes ouvertes, incidents et interventions en cours) ;
 * - une carte par zone : état, paramètre le plus proche de son seuil et sa courbe sur 48 h ;
 * - alertes des 7 derniers jours (barres), alertes ouvertes et incidents en cours.
 */
public class TableauDeBordView {
    private static final Parametre[] PARAMETRES = Parametre.values();
    private static final String[] NOMS = {"pH", "Température", "Turbidité", "Conductivité"};
    private static final String[] SUFFIXES = {"", " °C", " NTU", " µS/cm"};

    private RapportService rapportService;
    private Utilisateur utilisateurConnecte;
    private VBox contenu;

    private Runnable recharger;

    /** recharger : relit toutes les données après un chargement d'exemples depuis le tableau de bord. */
    public TableauDeBordView(RapportService rapportService, Utilisateur utilisateurConnecte, Runnable recharger) {
        this(rapportService, utilisateurConnecte);
        this.recharger = recharger;
    }

    public TableauDeBordView(RapportService rapportService, Utilisateur utilisateurConnecte) {
        this.rapportService = rapportService;
        this.utilisateurConnecte = utilisateurConnecte;
    }

    public Node getVue() {
        contenu = new VBox(18);
        contenu.setPadding(new Insets(20, 24, 24, 24));
        contenu.setMaxWidth(1500);
        rafraichir();
        StackPane centre = new StackPane(contenu);
        StackPane.setAlignment(contenu, Pos.TOP_CENTER);
        ScrollPane defilement = new ScrollPane(centre);
        defilement.setFitToWidth(true);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return defilement;
    }

    private void rafraichir() {
        contenu.getChildren().clear();
        AlerteService alertes = rapportService.getAlerteService();
        List<ZoneSurveillance> zones = rapportService.getZoneService().getZones();

        // ----- En-tête -----
        String prenom = utilisateurConnecte == null ? "" : utilisateurConnecte.getNom().split(" ")[0];
        Label titre = new Label("Bonjour" + (prenom.isEmpty() ? "" : ", " + prenom));
        titre.getStyleClass().add("titre-ecran");
        List<String> aSurveiller = new ArrayList<String>();
        int nbMesures = 0;
        for (ZoneSurveillance z : zones) {
            nbMesures += z.getNombreMesures();
            if (niveauZone(z) != null) {
                aSurveiller.add(z.getNom());
            }
        }
        Label resume = new Label(nbMesures == 0 ? "Aucune mesure pour l'instant."
                : aSurveiller.isEmpty() ? "Toutes les zones sont dans la norme."
                : (aSurveiller.size() == 1 ? "Une zone demande votre attention : " : aSurveiller.size() + " zones demandent votre attention : ")
                + String.join(", ", aSurveiller) + ".");
        resume.getStyleClass().add("sous-titre-ecran");
        resume.setWrapText(true);
        Button btnActualiser = new Button("Actualiser");
        btnActualiser.setOnAction(e -> rafraichir());
        Button btnSauvegarder = new Button("Sauvegarder toutes les données");
        btnSauvegarder.setOnAction(e -> {
            rapportService.sauvegarderToutesLesDonnees();
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Persistance");
            a.setHeaderText(null);
            a.setContentText("Toutes les données du projet ont été sauvegardées.");
            Theme.appliquer(a);
            a.showAndWait();
        });
        Region e1 = new Region();
        HBox.setHgrow(e1, Priority.ALWAYS);
        VBox titres = new VBox(2, titre, resume);
        titres.setMinWidth(0);
        HBox.setHgrow(titres, Priority.SOMETIMES);
        HBox entete = new HBox(10, titres, e1, btnActualiser, btnSauvegarder);
        entete.setAlignment(Pos.CENTER_LEFT);
        contenu.getChildren().add(entete);

        // Peu de données : on explique comment remplir le tableau de bord (boutons directs pour l'administrateur)
        if (nbMesures < 20) {
            boolean admin = utilisateurConnecte != null && "Administrateur".equals(utilisateurConnecte.getRole()) && recharger != null;
            Label vide = new Label((nbMesures == 0 ? "Aucune mesure pour l'instant. " : "Très peu de mesures pour l'instant. ")
                    + (admin ? "Pour une démonstration complète, chargez un jeu de données :"
                    : "Pour une démonstration complète, l'administrateur peut charger des exemples dans Paramètres › Données."));
            vide.setWrapText(true);
            vide.setMinHeight(Region.USE_PREF_SIZE);
            HBox.setHgrow(vide, Priority.ALWAYS);
            HBox bandeau = new HBox(10, Theme.icone(Theme.TABLEAU, 15), vide);
            bandeau.setAlignment(Pos.CENTER_LEFT);
            bandeau.getStyleClass().addAll("bandeau", "bandeau-info");
            if (admin) {
                Button exemples = new Button("Charger les exemples (Gabès, simulés)");
                exemples.getStyleClass().add("bouton-principal");
                exemples.setOnAction(e -> {
                    if (confirmer("Remplacer les données par 10 jours d'exemples simulés sur 6 zones de Gabès ?")) {
                        Services.DonneesDemo.generer(new Services.PersistanceService());
                        recharger.run();
                    }
                });
                Button reelles = new Button("Charger les données réelles (Hub'Eau)");
                reelles.setOnAction(e -> {
                    if (confirmer("Remplacer les données par les analyses réelles de 6 stations françaises (Hub'Eau, 2018 à 2026) ?")) {
                        try {
                            Services.DonneesReelles.charger(new Services.PersistanceService());
                            recharger.run();
                        } catch (java.io.IOException ex) {
                            vide.setText("Impossible de charger les données réelles : " + ex.getMessage());
                        }
                    }
                });
                exemples.setMinWidth(Region.USE_PREF_SIZE);
                reelles.setMinWidth(Region.USE_PREF_SIZE);
                bandeau.getChildren().addAll(exemples, reelles);
            }
            contenu.getChildren().add(bandeau);
        }

        // ----- Chiffres clés -----
        int alerteZones = 0, avertZones = 0;
        for (ZoneSurveillance z : zones) {
            NiveauAlerte n = niveauZone(z);
            if (n == NiveauAlerte.ALERTE) {
                alerteZones++;
            } else if (n == NiveauAlerte.AVERTISSEMENT) {
                avertZones++;
            }
        }
        int ouvertes = rapportService.compterAlertesOuvertes();
        int ouvertes24 = 0;
        LocalDateTime hier = LocalDateTime.now().minusHours(24);
        for (Alerte a : alertes.getAlertes()) {
            if (a.getEtat() == EtatAlerte.OUVERTE && date(a.getDate()).isAfter(hier)) {
                ouvertes24++;
            }
        }
        List<Incident> incidents = rapportService.getIncidentsEnCours();
        int itvEnCours = 0, itvPlanifiees = 0;
        for (Intervention itv : rapportService.getInterventionService().getInterventions()) {
            if (itv.getStatut() == StatutIntervention.EN_COURS) {
                itvEnCours++;
            } else if (itv.getStatut() == StatutIntervention.PLANIFIEE) {
                itvPlanifiees++;
            }
        }
        HBox chiffres = new HBox(14,
                chiffre(Theme.ZONE, "Zones suivies", String.valueOf(zones.size()),
                        alerteZones + " en alerte · " + avertZones + " en avertissement", alerteZones > 0 ? "valeur-hors" : null),
                chiffre(Theme.CLOCHE, "Alertes ouvertes", String.valueOf(ouvertes),
                        ouvertes24 + " depuis 24 h", ouvertes > 0 ? "valeur-hors" : null),
                chiffre(Theme.TRIANGLE, "Incidents en cours", String.valueOf(incidents.size()),
                        incidents.isEmpty() ? "aucun incident à traiter" : "nouveaux ou en cours", incidents.isEmpty() ? null : "valeur-avert"),
                chiffre(Theme.CAMION, "Interventions", String.valueOf(itvEnCours + itvPlanifiees),
                        itvEnCours + " en cours · " + itvPlanifiees + " planifiée(s)", null));
        for (Node n : chiffres.getChildren()) {
            HBox.setHgrow(n, Priority.ALWAYS);
        }
        contenu.getChildren().add(chiffres);

        // ----- État des zones -----
        contenu.getChildren().add(titreSection("État des zones", "paramètre le plus proche de son seuil, sur 48 h"));
        TilePane tuiles = new TilePane(14, 14);
        tuiles.setPrefTileWidth(300);
        tuiles.setPrefColumns(3);
        for (ZoneSurveillance z : zones) {
            tuiles.getChildren().add(carteZone(z, alertes));
        }
        contenu.getChildren().add(tuiles);

        // ----- Activité et listes -----
        VBox activite = carteActivite(alertes.getAlertes());
        VBox listeAlertes = carteAlertesOuvertes(alertes.getAlertes());
        VBox listeIncidents = carteIncidents(incidents);
        HBox bas = new HBox(14, activite, listeAlertes, listeIncidents);
        for (Node n : bas.getChildren()) {
            HBox.setHgrow(n, Priority.ALWAYS);
            ((Region) n).setMaxWidth(Double.MAX_VALUE);
            ((Region) n).setPrefWidth(300);
        }
        contenu.getChildren().add(bas);
    }

    // ===================== Composants =====================

    private VBox chiffre(String icone, String libelle, String valeur, String detail, String classeDetail) {
        Region ic = Theme.icone(icone, 16);
        Label l = new Label(libelle);
        l.getStyleClass().add("chiffre-libelle");
        HBox haut = new HBox(8, ic, l);
        haut.setAlignment(Pos.CENTER_LEFT);
        Label v = new Label(valeur);
        v.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");
        Label d = new Label(detail);
        d.getStyleClass().add(classeDetail == null ? "aide" : classeDetail);
        VBox carte = new VBox(4, haut, v, d);
        carte.getStyleClass().add(Effets.CARTE);
        carte.setMinWidth(170);
        return carte;
    }

    private static HBox titreSection(String titre, String aide) {
        Label t = new Label(titre);
        t.getStyleClass().add("titre-carte");
        t.setStyle("-fx-font-size: 15px;");
        Label a = new Label(aide);
        a.getStyleClass().add("aide");
        HBox h = new HBox(10, t, a);
        h.setAlignment(Pos.BASELINE_LEFT);
        h.setPadding(new Insets(6, 0, 0, 0));
        return h;
    }

    /** Une zone : nom, état, paramètre le plus proche du seuil avec sa valeur et sa courbe. */
    private VBox carteZone(ZoneSurveillance z, AlerteService alertes) {
        Label nom = new Label(z.getNom());
        nom.getStyleClass().add("zone-nom");
        nom.setMinWidth(0);
        Label type = new Label(z.getType().getLibelle() + " · priorité " + z.getPriorite());
        type.getStyleClass().add("zone-detail");
        VBox textes = new VBox(0, nom, type);
        textes.setMinWidth(0);
        HBox.setHgrow(textes, Priority.ALWAYS);
        HBox haut = new HBox(8, textes);
        haut.setAlignment(Pos.CENTER_LEFT);
        NiveauAlerte n = niveauZone(z);
        MesureEau derniere = z.getDerniereMesure();
        Label badge = new Label(derniere == null ? "Pas de mesure" : n == NiveauAlerte.ALERTE ? "Alerte"
                : n == NiveauAlerte.AVERTISSEMENT ? "Avertissement" : "Dans la norme");
        badge.getStyleClass().addAll("badge", derniere == null ? "badge-neutre" : n == NiveauAlerte.ALERTE ? "badge-alerte"
                : n == NiveauAlerte.AVERTISSEMENT ? "badge-avert" : "badge-ok");
        badge.setMinWidth(Region.USE_PREF_SIZE);
        haut.getChildren().add(badge);

        VBox carte = new VBox(8, haut);
        carte.getStyleClass().add(Effets.CARTE);
        if (derniere == null) {
            Label vide = new Label("Aucune mesure pour cette zone.");
            vide.getStyleClass().add("aide");
            carte.getChildren().add(vide);
            return carte;
        }

        // Paramètre le plus « tendu » : le plus loin du centre de sa plage normale
        int choix = 0;
        double pire = -1;
        for (int i = 0; i < PARAMETRES.length; i++) {
            Seuil s = alertes.trouverSeuil(PARAMETRES[i]);
            if (s == null) {
                continue;
            }
            double centre = (s.getValeurMin() + s.getValeurMax()) / 2, demi = Math.max((s.getValeurMax() - s.getValeurMin()) / 2, 1e-6);
            double tension = Math.abs(derniere.getValeur(PARAMETRES[i]) - centre) / demi;
            if (tension > pire) {
                pire = tension;
                choix = i;
            }
        }
        Parametre p = PARAMETRES[choix];
        Seuil s = alertes.trouverSeuil(p);
        double v = derniere.getValeur(p);
        Label lp = new Label(NOMS[choix]);
        lp.getStyleClass().add("aide");
        Label lv = new Label(Saisie.format(v) + SUFFIXES[choix]);
        lv.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        lv.getStyleClass().add(n == null || s == null || !s.estDepasse(v) ? "zone-nom"
                : s.calculerNiveau(v) == NiveauAlerte.ALERTE ? "valeur-hors" : "valeur-avert");
        Label plage = new Label(s == null ? "" : "normal : " + Saisie.format(s.getValeurMin()) + " – " + Saisie.format(s.getValeurMax()));
        plage.getStyleClass().add("aide");
        VBox valeur = new VBox(0, lp, lv, plage);
        valeur.setMinWidth(Region.USE_PREF_SIZE);

        MiniCourbe courbe = new MiniCourbe();
        courbe.setDonnees(serie(z, p), s == null ? null : s.getValeurMin(), s == null ? null : s.getValeurMax());
        HBox.setHgrow(courbe, Priority.ALWAYS);
        courbe.setMaxWidth(Double.MAX_VALUE);
        HBox milieu = new HBox(12, valeur, courbe);
        milieu.setAlignment(Pos.CENTER_LEFT);

        Label quand = new Label("Dernière mesure : " + ZonesMesuresView.dateLisible(derniere.getDate()).toLowerCase(Locale.FRENCH)
                + " · " + z.getNombreMesures() + (z.getNombreMesures() > 1 ? " mesures" : " mesure"));
        quand.getStyleClass().add("aide");
        carte.getChildren().addAll(milieu, quand);
        return carte;
    }

    /** Valeurs d'un paramètre sur les 48 dernières heures (au moins les 20 dernières mesures). */
    private static List<Double> serie(ZoneSurveillance z, Parametre p) {
        List<MesureEau> mesures = new ArrayList<MesureEau>(z.getMesures());
        mesures.sort(Comparator.comparing(MesureEau::getDate));
        LocalDateTime limite = LocalDateTime.now().minusHours(48);
        List<Double> res = new ArrayList<Double>();
        for (int i = 0; i < mesures.size(); i++) {
            if (date(mesures.get(i).getDate()).isAfter(limite) || i >= mesures.size() - 20) {
                res.add(mesures.get(i).getValeur(p));
            }
        }
        return res;
    }

    /**
     * Barres des alertes (alerte en corail, avertissement en ambre) : les 7 derniers jours,
     * ou les 12 derniers mois quand les données sont des analyses espacées (aucune alerte récente).
     */
    private VBox carteActivite(List<Alerte> toutes) {
        LocalDate aujourdhui = LocalDate.now();
        boolean recentes = false;
        LocalDate derniere = null;
        for (Alerte a : toutes) {
            LocalDate j = date(a.getDate()).toLocalDate();
            if (!j.isBefore(aujourdhui.minusDays(6))) {
                recentes = true;
            }
            if (derniere == null || j.isAfter(derniere)) {
                derniere = j;
            }
        }
        boolean parMois = !recentes && derniere != null;
        LocalDate fin = parMois ? derniere.withDayOfMonth(1) : aujourdhui;
        int n = parMois ? 12 : 7;
        Label t = new Label(parMois ? "Alertes des 12 derniers mois de données" : "Alertes des 7 derniers jours");
        t.getStyleClass().add("titre-carte");
        int[] graves = new int[n], legeres = new int[n];
        int max = 1;
        for (Alerte a : toutes) {
            LocalDate j = date(a.getDate()).toLocalDate();
            long i = parMois ? java.time.temporal.ChronoUnit.MONTHS.between(j.withDayOfMonth(1), fin)
                    : java.time.temporal.ChronoUnit.DAYS.between(j, fin);
            if (i >= 0 && i < n) {
                int k = n - 1 - (int) i;
                if (a.getNiveau() == NiveauAlerte.ALERTE) {
                    graves[k]++;
                } else {
                    legeres[k]++;
                }
                max = Math.max(max, graves[k] + legeres[k]);
            }
        }
        HBox barres = new HBox(parMois ? 4 : 8);
        barres.setAlignment(Pos.BOTTOM_CENTER);
        barres.setPrefHeight(130);
        int total = 0;
        for (int i = 0; i < n; i++) {
            total += graves[i] + legeres[i];
            Region rg = new Region();
            rg.setStyle("-fx-background-color: -ag-corail; -fx-background-radius: 3 3 0 0;");
            rg.setPrefHeight(100.0 * graves[i] / max);
            rg.setMinHeight(Region.USE_PREF_SIZE);
            Region rl = new Region();
            rl.setStyle("-fx-background-color: -ag-ambre-trait; -fx-background-radius: " + (graves[i] == 0 ? "3 3 0 0" : "0") + ";");
            rl.setPrefHeight(100.0 * legeres[i] / max);
            rl.setMinHeight(Region.USE_PREF_SIZE);
            Region socle = new Region();
            socle.setStyle("-fx-background-color: -ag-separateur;");
            socle.setPrefHeight(2);
            socle.setMinHeight(2);
            VBox pile = new VBox(0, rg, rl, socle);
            pile.setAlignment(Pos.BOTTOM_CENTER);
            pile.setMaxWidth(26);
            pile.setPrefWidth(26);
            int nb = graves[i] + legeres[i];
            Label nbl = new Label(nb == 0 ? "" : String.valueOf(nb));
            nbl.getStyleClass().add("aide");
            String etiquette;
            if (parMois) {
                LocalDate mois = fin.minusMonths(n - 1 - i);
                etiquette = mois.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRENCH);
            } else {
                LocalDate jour = fin.minusDays(n - 1 - i);
                etiquette = i == n - 1 ? "auj." : jour.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.FRENCH);
            }
            Label j = new Label(etiquette);
            j.getStyleClass().add("aide");
            VBox colonne = new VBox(3, nbl, pile, j);
            colonne.setAlignment(Pos.BOTTOM_CENTER);
            HBox.setHgrow(colonne, Priority.ALWAYS);
            colonne.setMaxWidth(Double.MAX_VALUE);
            barres.getChildren().add(colonne);
        }
        Label carreA = new Label("■");
        carreA.setStyle("-fx-text-fill: -ag-corail;");
        Label txtA = new Label("alerte");
        txtA.getStyleClass().add("aide");
        Label carreB = new Label("■");
        carreB.setStyle("-fx-text-fill: -ag-ambre-trait;");
        Label txtB = new Label("avertissement   ·   " + total + (parMois ? " sur 12 mois" : " sur 7 jours"));
        txtB.getStyleClass().add("aide");
        HBox legende = new HBox(4, carreA, txtA, new Label("  "), carreB, txtB);
        legende.setAlignment(Pos.CENTER_LEFT);
        VBox carte = new VBox(10, t, barres, legende);
        carte.getStyleClass().add(Effets.CARTE);
        return carte;
    }

    private VBox carteAlertesOuvertes(List<Alerte> toutes) {
        Label t = new Label("Alertes à vérifier");
        t.getStyleClass().add("titre-carte");
        VBox lignes = new VBox(8);
        List<Alerte> ouvertes = new ArrayList<Alerte>();
        for (Alerte a : toutes) {
            if (a.getEtat() == EtatAlerte.OUVERTE) {
                ouvertes.add(a);
            }
        }
        ouvertes.sort((a, b) -> b.getDate().compareTo(a.getDate()));
        for (int i = 0; i < Math.min(5, ouvertes.size()); i++) {
            Alerte a = ouvertes.get(i);
            Label badge = new Label(a.getNiveau() == NiveauAlerte.ALERTE ? "Alerte" : "Avert.");
            badge.getStyleClass().addAll("badge", a.getNiveau() == NiveauAlerte.ALERTE ? "badge-alerte" : "badge-avert");
            badge.setMinWidth(Region.USE_PREF_SIZE);
            int k = a.getParametre().ordinal();
            Label quoi = new Label((a.getZone() == null ? "?" : a.getZone().getNom()) + " · " + NOMS[k] + " "
                    + Saisie.format(a.getValeurObservee()) + SUFFIXES[k]);
            quoi.setStyle("-fx-text-fill: -ag-encre;");
            quoi.setMinWidth(0);
            Label quand = new Label(ZonesMesuresView.dateLisible(a.getDate()));
            quand.getStyleClass().add("aide");
            lignes.getChildren().add(new VBox(1, new HBox(8, badge, quoi), quand));
        }
        if (ouvertes.isEmpty()) {
            Label vide = new Label("Aucune alerte en attente.");
            vide.getStyleClass().add("aide");
            lignes.getChildren().add(vide);
        } else if (ouvertes.size() > 5) {
            Label plus = new Label("et " + (ouvertes.size() - 5) + " autre(s) dans « Liste des alertes »");
            plus.getStyleClass().add("aide");
            lignes.getChildren().add(plus);
        }
        VBox carte = new VBox(10, t, lignes);
        carte.getStyleClass().add(Effets.CARTE);
        return carte;
    }

    private VBox carteIncidents(List<Incident> incidents) {
        Label t = new Label("Incidents en cours");
        t.getStyleClass().add("titre-carte");
        VBox lignes = new VBox(8);
        for (Incident inc : incidents) {
            Label statut = new Label(inc.getStatut().name().equals("NOUVEAU") ? "Nouveau" : "En cours");
            statut.getStyleClass().addAll("badge", inc.getStatut().name().equals("NOUVEAU") ? "badge-avert" : "badge-neutre");
            statut.setMinWidth(Region.USE_PREF_SIZE);
            Label quoi = new Label(libelleType(inc.getTypeIncident()) + " · " + inc.getNomZone());
            quoi.setStyle("-fx-text-fill: -ag-encre;");
            quoi.setMinWidth(0);
            Label detail = new Label("gravité " + inc.getGravite() + "/5 · déclaré le " + inc.getDate());
            detail.getStyleClass().add("aide");
            lignes.getChildren().add(new VBox(1, new HBox(8, statut, quoi), detail));
        }
        if (incidents.isEmpty()) {
            Label vide = new Label("Aucun incident en cours.");
            vide.getStyleClass().add("aide");
            lignes.getChildren().add(vide);
        }
        VBox carte = new VBox(10, t, lignes);
        carte.getStyleClass().add(Effets.CARTE);
        return carte;
    }

    private static boolean confirmer(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message + "\nLes comptes et les rapports sont conservés.",
                javafx.scene.control.ButtonType.YES, javafx.scene.control.ButtonType.NO);
        a.setTitle("Données de démonstration");
        a.setHeaderText("Remplacer les données actuelles ?");
        Theme.appliquer(a);
        return a.showAndWait().orElse(javafx.scene.control.ButtonType.NO) == javafx.scene.control.ButtonType.YES;
    }

    // ===================== Calculs =====================

    private static String libelleType(String type) {
        if (type == null) {
            return "Incident";
        }
        if (type.contains("Chimique")) {
            return "Pollution chimique";
        }
        if (type.contains("Organique")) {
            return "Pollution organique";
        }
        if (type.contains("Penurie") || type.contains("Pénurie")) {
            return "Pénurie";
        }
        return type;
    }

    /** Pire niveau de la dernière mesure d'une zone (null : normale ou pas de mesure). */
    private NiveauAlerte niveauZone(ZoneSurveillance z) {
        MesureEau m = z.getDerniereMesure();
        if (m == null) {
            return null;
        }
        NiveauAlerte pire = null;
        for (Parametre p : PARAMETRES) {
            Seuil s = rapportService.getAlerteService().trouverSeuil(p);
            if (s != null && s.estDepasse(m.getValeur(p))) {
                if (s.calculerNiveau(m.getValeur(p)) == NiveauAlerte.ALERTE) {
                    return NiveauAlerte.ALERTE;
                }
                pire = NiveauAlerte.AVERTISSEMENT;
            }
        }
        return pire;
    }

    private static LocalDateTime date(String d) {
        try {
            return LocalDateTime.parse(d, MesureEau.FORMAT_DATE);
        } catch (RuntimeException e) {
            try {
                return LocalDate.parse(d.length() >= 10 ? d.substring(0, 10) : d).atStartOfDay();
            } catch (RuntimeException e2) {
                return LocalDateTime.MIN;
            }
        }
    }
}
