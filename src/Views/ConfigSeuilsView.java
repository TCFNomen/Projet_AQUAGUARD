package Views;

import Models.Parametre;
import Models.Seuil;
import Services.AlerteService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ConfigSeuilsView {
    private AlerteService alerteService;
    private ListView<Seuil> listeVue;
    private ComboBox<Parametre> comboParametre;
    private TextField champMin;
    private TextField champMax;
    private Label messageStatut;

    public ConfigSeuilsView(AlerteService alerteService) {
        this.alerteService = alerteService;
    }

    public VBox getVue() {
        Label titre = new Label("Configuration des seuils d'alerte");
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");

        Label note = new Label("Seuils fictifs et strictement pédagogiques : ils servent à la démonstration, "
                + "pas à juger la qualité réelle d'une eau.");
        note.setStyle("-fx-text-fill: -ag-texte-2;");

        listeVue = new ListView<Seuil>();
        listeVue.setPrefHeight(200);

        comboParametre = new ComboBox<Parametre>();
        comboParametre.getItems().addAll(Parametre.values());
        comboParametre.setValue(Parametre.PH);

        champMin = new TextField();
        champMin.setPromptText("Valeur minimale");

        champMax = new TextField();
        champMax.setPromptText("Valeur maximale");

        // Quand on clique sur un seuil de la liste, le formulaire se remplit avec ses valeurs
        listeVue.getSelectionModel().selectedItemProperty().addListener((obs, ancien, courant) -> {
            if (courant != null) {
                comboParametre.setValue(courant.getParametre());
                champMin.setText(String.valueOf(courant.getValeurMin()));
                champMax.setText(String.valueOf(courant.getValeurMax()));
            }
        });

        HBox formulaire = new HBox(10,
                new Label("Paramètre :"), comboParametre,
                new Label("Min :"), champMin,
                new Label("Max :"), champMax);
        formulaire.setAlignment(Pos.CENTER_LEFT);

        Button btnAjouter = new Button("Ajouter un seuil");
        btnAjouter.setStyle("-fx-background-color: -ag-bouton-principal; -fx-text-fill: white; -fx-font-weight: bold;");
        btnAjouter.setOnAction(e -> ajouter());

        Button btnModifier = new Button("Modifier le seuil sélectionné");
        btnModifier.setOnAction(e -> modifier());

        Button btnSupprimer = new Button("Supprimer la sélection");
        btnSupprimer.setStyle("-fx-background-color: #C8413A; -fx-text-fill: white;");
        btnSupprimer.setOnAction(e -> supprimer());

        HBox boutons = new HBox(12, btnAjouter, btnModifier, btnSupprimer);

        messageStatut = new Label("");

        VBox conteneur = new VBox(15, titre, note, listeVue, formulaire, boutons, messageStatut);
        conteneur.setPadding(new Insets(20));

        rafraichirListe();
        return conteneur;
    }

    private void ajouter() {
        if (!champsRemplis()) {
            afficherErreur("Veuillez remplir le minimum et le maximum.");
            return;
        }
        try {
            double min = lireNombre(champMin);
            double max = lireNombre(champMax);
            alerteService.ajouterSeuil(comboParametre.getValue(), min, max);
            rafraichirListe();
            viderFormulaire();
            afficherSucces("Seuil ajouté avec succès.");
        } catch (NumberFormatException e) {
            afficherErreur("Veuillez saisir des nombres valides (exemple : 6.5).");
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void modifier() {
        Seuil selection = listeVue.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherErreur("Veuillez sélectionner un seuil à modifier.");
            return;
        }
        if (!champsRemplis()) {
            afficherErreur("Veuillez remplir le minimum et le maximum.");
            return;
        }
        try {
            double min = lireNombre(champMin);
            double max = lireNombre(champMax);
            alerteService.modifierSeuil(selection, min, max);
            rafraichirListe();
            afficherSucces("Seuil modifié avec succès.");
        } catch (NumberFormatException e) {
            afficherErreur("Veuillez saisir des nombres valides (exemple : 6.5).");
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void supprimer() {
        Seuil selection = listeVue.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherErreur("Veuillez sélectionner un seuil à supprimer.");
            return;
        }
        alerteService.supprimerSeuil(selection);
        rafraichirListe();
        viderFormulaire();
        afficherSucces("Seuil supprimé.");
    }

    private boolean champsRemplis() {
        return !champMin.getText().trim().isEmpty() && !champMax.getText().trim().isEmpty();
    }

    // Transforme le texte tapé en nombre (accepte aussi la virgule : 6,5)
    private double lireNombre(TextField champ) {
        String texte = champ.getText().trim().replace(',', '.');
        return Double.parseDouble(texte);
    }

    private void rafraichirListe() {
        listeVue.getItems().setAll(alerteService.getSeuils());
    }

    private void viderFormulaire() {
        champMin.clear();
        champMax.clear();
        listeVue.getSelectionModel().clearSelection();
    }

    private void afficherErreur(String message) {
        messageStatut.setStyle("-fx-text-fill: -ag-corail-texte; -fx-font-weight: bold;");
        messageStatut.setText(message);
    }

    private void afficherSucces(String message) {
        messageStatut.setStyle("-fx-text-fill: -ag-ok-texte; -fx-font-weight: bold;");
        messageStatut.setText(message);
    }
}