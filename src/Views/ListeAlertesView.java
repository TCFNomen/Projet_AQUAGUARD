package Views;

import Models.Alerte;
import Models.EtatAlerte;
import Services.AlerteService;
import java.util.ArrayList;
import java.util.Collections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ListeAlertesView {
    private AlerteService alerteService;
    private ListView<Alerte> listeVue;
    private ComboBox<String> comboFiltre;
    private Label lblOuvertes;
    private Label messageStatut;

    public ListeAlertesView(AlerteService alerteService) {
        this.alerteService = alerteService;
    }

    public VBox getVue() {
        Label titre = new Label("Liste des alertes");
        titre.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -ag-encre;");

        Label note = new Label("Une alerte est un signal d'aide à la vérification, pas un diagnostic sanitaire.");
        note.setStyle("-fx-text-fill: -ag-texte-2;");

        listeVue = new ListView<Alerte>();
        listeVue.setPrefHeight(300);

        comboFiltre = new ComboBox<String>();
        comboFiltre.getItems().addAll("Toutes", "Ouvertes", "Vérifiées", "Ignorées");
        comboFiltre.setValue("Toutes");
        comboFiltre.setOnAction(e -> rafraichir());

        lblOuvertes = new Label("");
        lblOuvertes.setStyle("-fx-font-weight: bold;");

        HBox barreFiltre = new HBox(10, new Label("Afficher :"), comboFiltre, lblOuvertes);
        barreFiltre.setAlignment(Pos.CENTER_LEFT);

        Button btnValider = new Button("Valider (vrai problème)");
        btnValider.setStyle("-fx-background-color: -ag-bouton-principal; -fx-text-fill: white; -fx-font-weight: bold;");
        btnValider.setOnAction(e -> validerSelection());

        Button btnIgnorer = new Button("Ignorer (fausse alerte)");
        btnIgnorer.setStyle("-fx-background-color: -ag-bouton; -fx-text-fill: -ag-encre;");
        btnIgnorer.setOnAction(e -> ignorerSelection());

        Button btnActualiser = new Button("Actualiser");
        btnActualiser.setOnAction(e -> rafraichir());

        HBox boutons = new HBox(12, btnValider, btnIgnorer, btnActualiser);

        messageStatut = new Label("");

        VBox conteneur = new VBox(15, titre, note, barreFiltre, listeVue, boutons, messageStatut);
        conteneur.setPadding(new Insets(20));

        rafraichir();
        return conteneur;
    }

    private void validerSelection() {
        Alerte alerte = getAlerteOuverteSelectionnee();
        if (alerte == null) {
            return;
        }
        alerte.valider();
        rafraichir();
        afficherSucces("Alerte validée : le problème est confirmé.");
    }

    private void ignorerSelection() {
        Alerte alerte = getAlerteOuverteSelectionnee();
        if (alerte == null) {
            return;
        }
        alerte.ignorer();
        rafraichir();
        afficherSucces("Alerte ignorée (fausse alerte).");
    }

    // Rend l'alerte sélectionnée si elle est encore ouverte, sinon affiche une erreur et rend null
    private Alerte getAlerteOuverteSelectionnee() {
        Alerte selection = listeVue.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherErreur("Veuillez sélectionner une alerte dans la liste.");
            return null;
        }
        if (selection.getEtat() != EtatAlerte.OUVERTE) {
            afficherErreur("Cette alerte a déjà été traitée.");
            return null;
        }
        return selection;
    }

    private EtatAlerte etatChoisi() {
        String choix = comboFiltre.getValue();
        if (choix.equals("Ouvertes")) {
            return EtatAlerte.OUVERTE;
        }
        if (choix.equals("Vérifiées")) {
            return EtatAlerte.VERIFIEE;
        }
        if (choix.equals("Ignorées")) {
            return EtatAlerte.IGNOREE;
        }
        return null; // "Toutes"
    }

    private void rafraichir() {
        ArrayList<Alerte> liste = alerteService.getAlertesParEtat(etatChoisi());
        Collections.reverse(liste); // les plus récentes en premier
        listeVue.getItems().setAll(liste);

        int nbOuvertes = alerteService.getAlertesParEtat(EtatAlerte.OUVERTE).size();
        lblOuvertes.setText("Alertes ouvertes : " + nbOuvertes);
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