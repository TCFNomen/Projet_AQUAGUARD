package Views;

import Models.Administrateur;
import Models.AgentSurveillance;
import Models.MembreEquipe;
import Models.ResponsableEnvironnemental;
import Models.Utilisateur;
import Services.UtilisateurService;
import java.util.ArrayList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class GestionUtilisateursView {
    private UtilisateurService utilisateurService;
    private Utilisateur utilisateurConnecte;
    private ListView<Utilisateur> listeVue;

    public GestionUtilisateursView(UtilisateurService utilisateurService, Utilisateur utilisateurConnecte) {
        this.utilisateurService = utilisateurService;
        this.utilisateurConnecte = utilisateurConnecte;
    }

    public VBox getVue() {
        Label titre = new Label("Gestion des utilisateurs");
        titre.getStyleClass().add("titre-ecran");

        TextField champRecherche = new TextField();
        champRecherche.setPromptText("Rechercher par nom ou email...");
        champRecherche.setPrefWidth(260);

        Button btnRechercher = new Button("Rechercher");
        Button btnReinitialiser = new Button("Tout afficher");

        HBox barreRecherche = new HBox(10, champRecherche, btnRechercher, btnReinitialiser);

        listeVue = new ListView<Utilisateur>();
        listeVue.setCellFactory(l -> new CelluleUtilisateur());
        listeVue.setFixedCellSize(56);
        listeVue.setPrefHeight(200);
        rafraichirListe(utilisateurService.getUtilisateurs());

        btnRechercher.setOnAction(e -> {
            String motCle = champRecherche.getText().trim();
            rafraichirListe(utilisateurService.rechercher(motCle));
        });

        btnReinitialiser.setOnAction(e -> {
            champRecherche.clear();
            rafraichirListe(utilisateurService.getUtilisateurs());
        });

        GridPane formulaire = new GridPane();
        formulaire.setHgap(10);
        formulaire.setVgap(10);

        TextField champNom = new TextField();
        champNom.setPromptText("Nom complet");

        TextField champEmail = new TextField();
        champEmail.setPromptText("email@aquaguard.tn");

        PasswordField champMdp = new PasswordField();
        champMdp.setPromptText("Mot de passe");

        ComboBox<String> comboRole = new ComboBox<String>();
        comboRole.getItems().addAll(
                "Administrateur",
                "Agent de surveillance",
                "Responsable environnemental",
                "Membre d'équipe"
        );
        comboRole.setValue("Agent de surveillance");

        Label labelMatricule = new Label("Matricule :");
        TextField champMatricule = new TextField();
        champMatricule.setPromptText("Ex: AG-002");

        comboRole.setOnAction(e -> {
            boolean estAgent = comboRole.getValue().equals("Agent de surveillance");
            labelMatricule.setVisible(estAgent);
            champMatricule.setVisible(estAgent);
        });

        formulaire.add(new Label("Nom :"), 0, 0);
        formulaire.add(champNom, 1, 0);
        formulaire.add(new Label("Email :"), 2, 0);
        formulaire.add(champEmail, 3, 0);

        formulaire.add(new Label("Mot de passe :"), 0, 1);
        formulaire.add(champMdp, 1, 1);
        formulaire.add(new Label("Rôle :"), 2, 1);
        formulaire.add(comboRole, 3, 1);

        formulaire.add(labelMatricule, 0, 2);
        formulaire.add(champMatricule, 1, 2);

        Label messageStatut = new Label("");
        messageStatut.setWrapText(true);
        // Vérification de l'email pendant la frappe
        champEmail.textProperty().addListener((o, a, n) -> Saisie.erreur(champEmail,
                n.trim().isEmpty() ? null : Saisie.verifierEmail(n)));

        Button btnAjouter = new Button("Ajouter utilisateur");
        btnAjouter.setStyle("-fx-background-color: -ag-bouton-principal; -fx-text-fill: white; -fx-font-weight: bold;");

        Button btnSupprimer = new Button("Supprimer la sélection");
        btnSupprimer.getStyleClass().add("bouton-danger");
        // Rouge et actif seulement quand un utilisateur est sélectionné
        btnSupprimer.disableProperty().bind(listeVue.getSelectionModel().selectedItemProperty().isNull());

        btnAjouter.setOnAction(e -> {
            String nom = champNom.getText().trim();
            String email = champEmail.getText().trim();
            String mdp = champMdp.getText().trim();
            String role = comboRole.getValue();
            String matricule = champMatricule.getText().trim();

            String erreur = verifierFormulaire(nom, email, champMdp.getText(), role, matricule);
            Saisie.erreur(champNom, null);
            Saisie.erreur(champEmail, null);
            Saisie.erreur(champMdp, null);
            Saisie.erreur(champMatricule, null);
            if (erreur != null) {
                // le champ concerné passe en rouge
                if (erreur.contains("nom")) {
                    Saisie.erreur(champNom, erreur);
                } else if (erreur.contains("mail")) {
                    Saisie.erreur(champEmail, erreur);
                } else if (erreur.contains("mot de passe")) {
                    Saisie.erreur(champMdp, erreur);
                } else if (erreur.contains("atricule")) {
                    Saisie.erreur(champMatricule, erreur);
                }
                Saisie.message(messageStatut, erreur, false);
                return;
            }

            int nouvelId = utilisateurService.genererId();
            Utilisateur nouveau = null;

            switch (role) {
                case "Administrateur":
                    nouveau = new Administrateur(nouvelId, nom, email, mdp);
                    break;
                case "Agent de surveillance":
                    nouveau = new AgentSurveillance(nouvelId, nom, email, mdp, matricule);
                    break;
                case "Responsable environnemental":
                    nouveau = new ResponsableEnvironnemental(nouvelId, nom, email, mdp);
                    break;
                case "Membre d'équipe":
                    nouveau = new MembreEquipe(nouvelId, nom, email, mdp);
                    break;
                default:
                    break;
            }

            if (nouveau != null) {
                utilisateurService.ajouterUtilisateur(nouveau);
                rafraichirListe(utilisateurService.getUtilisateurs());

                champNom.clear();
                champEmail.clear();
                champMdp.clear();
                champMatricule.clear();
                messageStatut.setStyle("-fx-text-fill: -ag-ok-texte; -fx-font-weight: bold;");
                messageStatut.setText("Utilisateur ajouté avec succès.");
            }
        });

        btnSupprimer.setOnAction(e -> {
            Utilisateur selection = listeVue.getSelectionModel().getSelectedItem();
            if (selection == null) {
                messageStatut.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
                messageStatut.setText("Veuillez sélectionner un utilisateur à supprimer.");
                return;
            }
            if (selection.getId() == utilisateurConnecte.getId()) {
                messageStatut.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
                messageStatut.setText("Impossible de supprimer le compte actuellement connecté.");
                return;
            }

            javafx.scene.control.Alert confirmation = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.CONFIRMATION,
                    "Supprimer le compte de « " + selection.getNom() + " » ?",
                    javafx.scene.control.ButtonType.YES, javafx.scene.control.ButtonType.NO);
            confirmation.setHeaderText(null);
            confirmation.setTitle("Confirmation");
            Theme.appliquer(confirmation);
            if (confirmation.showAndWait().orElse(javafx.scene.control.ButtonType.NO) != javafx.scene.control.ButtonType.YES) {
                return;
            }
            utilisateurService.supprimerUtilisateur(selection.getId());
            rafraichirListe(utilisateurService.getUtilisateurs());
            messageStatut.setStyle("-fx-text-fill: -ag-ok-texte; -fx-font-weight: bold;");
            messageStatut.setText("Utilisateur supprimé.");
        });

        HBox boutonsActions = new HBox(12, btnAjouter, btnSupprimer);

        Label titreFormulaire = new Label("Nouveau compte");
        titreFormulaire.getStyleClass().add("titre-carte");
        VBox carteFormulaire = new VBox(12, titreFormulaire, formulaire, boutonsActions, messageStatut);
        carteFormulaire.getStyleClass().add(Effets.CARTE);
        VBox.setVgrow(listeVue, javafx.scene.layout.Priority.ALWAYS);
        VBox conteneur = new VBox(15, titre, barreRecherche, listeVue, carteFormulaire);
        conteneur.setPadding(new Insets(20));
        return conteneur;
    }

    /**
     * Contrôles de saisie d'un nouveau compte ; renvoie le premier message d'erreur, ou null.
     * Le « ; » est refusé partout : il sépare les colonnes du fichier des utilisateurs.
     */
    String verifierFormulaire(String nom, String email, String mdp, String role, String matricule) {
        String m = Saisie.verifierTexte(nom, "Nom", 60, true);
        if (m != null) {
            return m.replace("« Nom »", "nom");
        }
        if (!nom.trim().matches("[\\p{L}][\\p{L} '\\-.]*")) {
            return "Le nom ne doit contenir que des lettres, des espaces, des tirets ou des apostrophes.";
        }
        m = Saisie.verifierEmail(email);
        if (m != null) {
            return m;
        }
        if (utilisateurService.emailExiste(email.trim())) {
            return "Cet email est déjà utilisé.";
        }
        if (mdp == null || mdp.isEmpty()) {
            return "Le mot de passe est obligatoire.";
        }
        if (mdp.length() < 6) {
            return "Le mot de passe doit contenir au moins 6 caractères.";
        }
        if (mdp.contains(";") || !mdp.equals(mdp.trim())) {
            return "Le mot de passe ne doit pas contenir « ; » ni commencer ou finir par un espace.";
        }
        if ("Agent de surveillance".equals(role)) {
            if (matricule.isEmpty()) {
                return "Veuillez saisir le matricule de l'agent.";
            }
            if (!matricule.matches("[A-Za-z0-9-]{2,15}")) {
                return "Matricule invalide : lettres, chiffres et tirets, par exemple AG-002.";
            }
        }
        return null;
    }

    /** Un compte : pastille aux initiales (couleur du rôle), nom, email, badge du rôle. */
    private static class CelluleUtilisateur extends javafx.scene.control.ListCell<Utilisateur> {
        @Override
        protected void updateItem(Utilisateur u, boolean vide) {
            super.updateItem(u, vide);
            if (vide || u == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            String[] mots = u.getNom().trim().split("\\s+");
            String initiales = (mots[0].substring(0, 1) + (mots.length > 1 ? mots[mots.length - 1].substring(0, 1) : "")).toUpperCase();
            Label pastille = new Label(initiales);
            String couleur = "Administrateur".equals(u.getRole()) ? "#0C2D3A" : "Agent de surveillance".equals(u.getRole()) ? "#10706A"
                    : "Responsable environnemental".equals(u.getRole()) ? "#85540E" : "#5B6B70";
            pastille.setStyle("-fx-background-color: " + couleur + "; -fx-background-radius: 999; -fx-text-fill: white; "
                    + "-fx-font-weight: bold; -fx-alignment: center; -fx-border-color: rgba(255,255,255,0.35); -fx-border-radius: 999;");
            pastille.setMinSize(36, 36);
            pastille.setMaxSize(36, 36);
            Label nom = new Label(u.getNom());
            nom.getStyleClass().add("zone-nom");
            String detail = u.getEmail() + (u instanceof Models.AgentSurveillance
                    ? " · matricule " + ((Models.AgentSurveillance) u).getMatricule() : "");
            Label email = new Label(detail);
            email.getStyleClass().add("zone-detail");
            VBox textes = new VBox(1, nom, email);
            javafx.scene.layout.Region espace = new javafx.scene.layout.Region();
            HBox.setHgrow(espace, javafx.scene.layout.Priority.ALWAYS);
            Label role = new Label(u.getRole());
            role.getStyleClass().addAll("badge", "badge-neutre");
            HBox ligne = new HBox(12, pastille, textes, espace, role);
            ligne.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            setText(null);
            setGraphic(ligne);
        }
    }

    private void rafraichirListe(ArrayList<Utilisateur> liste) {
        listeVue.getItems().clear();
        for (int i = 0; i < liste.size(); i++) {
            listeVue.getItems().add(liste.get(i));
        }
    }
}