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
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");

        TextField champRecherche = new TextField();
        champRecherche.setPromptText("Rechercher par nom ou email...");
        champRecherche.setPrefWidth(260);

        Button btnRechercher = new Button("Rechercher");
        Button btnReinitialiser = new Button("Tout afficher");

        HBox barreRecherche = new HBox(10, champRecherche, btnRechercher, btnReinitialiser);

        listeVue = new ListView<Utilisateur>();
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

        Button btnAjouter = new Button("Ajouter utilisateur");
        btnAjouter.setStyle("-fx-background-color: -ag-bouton-principal; -fx-text-fill: white; -fx-font-weight: bold;");

        Button btnSupprimer = new Button("Supprimer la sélection");
        btnSupprimer.setStyle("-fx-background-color: #C8413A; -fx-text-fill: white;");

        btnAjouter.setOnAction(e -> {
            String nom = champNom.getText().trim();
            String email = champEmail.getText().trim();
            String mdp = champMdp.getText().trim();
            String role = comboRole.getValue();
            String matricule = champMatricule.getText().trim();

            if (nom.isEmpty() || email.isEmpty() || mdp.isEmpty()) {
                messageStatut.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
                messageStatut.setText("Veuillez remplir le nom, l'email et le mot de passe.");
                return;
            }
            if (!email.contains("@")) {
                messageStatut.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
                messageStatut.setText("Format d'email invalide.");
                return;
            }
            if (utilisateurService.emailExiste(email)) {
                messageStatut.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
                messageStatut.setText("Cet email est déjà utilisé.");
                return;
            }
            if (role.equals("Agent de surveillance") && matricule.isEmpty()) {
                messageStatut.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
                messageStatut.setText("Veuillez saisir le matricule de l'agent.");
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

            utilisateurService.supprimerUtilisateur(selection.getId());
            rafraichirListe(utilisateurService.getUtilisateurs());
            messageStatut.setStyle("-fx-text-fill: -ag-ok-texte; -fx-font-weight: bold;");
            messageStatut.setText("Utilisateur supprimé.");
        });

        HBox boutonsActions = new HBox(12, btnAjouter, btnSupprimer);

        VBox conteneur = new VBox(15, titre, barreRecherche, listeVue, formulaire, boutonsActions, messageStatut);
        conteneur.setPadding(new Insets(20));
        return conteneur;
    }

    private void rafraichirListe(ArrayList<Utilisateur> liste) {
        listeVue.getItems().clear();
        for (int i = 0; i < liste.size(); i++) {
            listeVue.getItems().add(liste.get(i));
        }
    }
}