package mail.mailclient.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import mail.mailclient.ClientApplication;
import mail.mailclient.model.ClientModel;
import mail.mailclient.model.Email;
import mail.mailclient.model.MailComposer;
import mail.mailclient.network.GatewayResult;
import mail.mailclient.network.MailServerGateway;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/**
 * Controller for {@code main_view.fxml}.
 */
public class MainController {

    @FXML
    private Label accountLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private HBox notificationBanner;

    @FXML
    private Label notificationLabel;

    @FXML
    private ListView<Email> inboxListView;

    @FXML
    private Label detailTopicLabel;

    @FXML
    private Label detailFromLabel;

    @FXML
    private Label detailToLabel;

    @FXML
    private Label detailDateLabel;

    @FXML
    private TextArea detailBodyArea;

    @FXML
    private Button replyButton;

    @FXML
    private Button replyAllButton;

    @FXML
    private Button forwardButton;

    @FXML
    private Button deleteButton;

    private Stage ownerStage;
    private ClientModel model;
    private MailServerGateway gateway;

    public void init(Stage ownerStage, ClientModel model, MailServerGateway gateway) {
        this.ownerStage = ownerStage;
        this.model = model;
        this.gateway = gateway;

        accountLabel.textProperty().bind(model.userEmailProperty());
        updateConnectionBadge(model.isConnected());
        model.connectedProperty().addListener((obs, oldVal, newVal) -> updateConnectionBadge(newVal));

        model.notificationMessageProperty().addListener((obs, oldVal, newVal) -> {
            boolean show = newVal != null && !newVal.isBlank();
            notificationLabel.setText(show ? newVal : "");
            notificationBanner.setVisible(show);
            notificationBanner.setManaged(show);
        });

        inboxListView.setItems(model.getInbox());
        inboxListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Email item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label sender = new Label(item.sender());
                    sender.setStyle("-fx-font-weight: bold;");
                    Label topic = new Label(item.topic().isBlank() ? "(nessun oggetto)" : item.topic());
                    Label date = new Label(item.sentDate());
                    date.setStyle("-fx-font-size: 11px; -fx-text-fill: #666666;");
                    VBox box = new VBox(2, sender, topic, date);
                    setGraphic(box);
                }
            }
        });

        inboxListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) ->
                showEmailDetail(selected));
    }

    private void updateConnectionBadge(boolean connected) {
        if (connected) {
            statusLabel.setText("● Connesso");
            statusLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-weight: bold;");
        } else {
            statusLabel.setText("● Non connesso");
            statusLabel.setStyle("-fx-text-fill: #c62828; -fx-font-weight: bold;");
        }
    }

    private void showEmailDetail(Email email) {
        boolean hasSelection = email != null;
        replyButton.setDisable(!hasSelection);
        replyAllButton.setDisable(!hasSelection);
        forwardButton.setDisable(!hasSelection);
        deleteButton.setDisable(!hasSelection);

        if (!hasSelection) {
            detailTopicLabel.setText("Seleziona un messaggio");
            detailFromLabel.setText("");
            detailToLabel.setText("");
            detailDateLabel.setText("");
            detailBodyArea.setText("");
            return;
        }

        detailTopicLabel.setText(email.topic().isBlank() ? "(nessun oggetto)" : email.topic());
        detailFromLabel.setText("Da: " + email.sender());
        detailToLabel.setText("A: " + String.join(", ", email.recipients()));
        detailDateLabel.setText("Data: " + email.sentDate());
        detailBodyArea.setText(email.text());
    }

    @FXML
    private void onDismissNotification() {
        model.clearNotification();
    }

    @FXML
    private void onNewEmail() {
        openComposeDialog("Nuova Email", null);
    }

    @FXML
    private void onReply() {
        Email selected = inboxListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openComposeDialog("Rispondi", MailComposer.replyDraft(selected));
        }
    }

    @FXML
    private void onReplyAll() {
        Email selected = inboxListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openComposeDialog("Rispondi a tutti", MailComposer.replyAllDraft(selected));
        }
    }

    @FXML
    private void onForward() {
        Email selected = inboxListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openComposeDialog("Inoltra", MailComposer.forwardDraft(selected));
        }
    }

    @FXML
    private void onDelete() {
        Email selected = inboxListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        deleteButton.setDisable(true);

        CompletableFuture.supplyAsync(() -> gateway.delete(model.getUserEmail(), selected.id()))
                .thenAccept(result -> Platform.runLater(() -> handleDeleteResult(selected, result)));
    }

    private void handleDeleteResult(Email selected, GatewayResult result) {
        if (!result.reachable()) {
            model.setConnected(false);
            deleteButton.setDisable(false);
            showErrorAlert("Errore di connessione", result.networkError());
            return;
        }
        model.setConnected(true);
        if (!result.isOk()) {
            deleteButton.setDisable(false);
            showErrorAlert("Errore eliminazione", result.response().message());
            return;
        }
        model.removeEmail(selected.id());
    }

    private void openComposeDialog(String title, MailComposer.Draft draft) {
        try {
            FXMLLoader loader = new FXMLLoader(ClientApplication.class.getResource("compose_view.fxml"));
            Scene scene = new Scene(loader.load());

            Stage dialog = new Stage();
            dialog.initOwner(ownerStage);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle(title);
            dialog.setScene(scene);

            ComposeController controller = loader.getController();
            controller.init(dialog, gateway, model, draft);
            dialog.show();
        } catch (IOException e) {
            showErrorAlert("Errore apertura finestra", e.getMessage());
        }
    }

    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(ownerStage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
