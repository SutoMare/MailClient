package mail.mailclient.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import mail.mailclient.model.ClientModel;
import mail.mailclient.model.Email;
import mail.mailclient.model.MailComposer;
import mail.mailclient.network.GatewayResult;
import mail.mailclient.network.MailServerGateway;
import mail.mailclient.util.EmailValidator;

import java.util.concurrent.CompletableFuture;

/**
 * Controller for {@code compose_view.fxml}.
 */
public class ComposeController {

    @FXML
    private TextField recipientsField;

    @FXML
    private TextField topicField;

    @FXML
    private TextArea bodyArea;

    @FXML
    private Label errorLabel;

    @FXML
    private Button cancelButton;

    @FXML
    private Button sendButton;

    private Stage dialogStage;
    private MailServerGateway gateway;
    private ClientModel model;

    public void init(Stage dialogStage, MailServerGateway gateway, ClientModel model, MailComposer.Draft draft) {
        this.dialogStage = dialogStage;
        this.gateway = gateway;
        this.model = model;

        if (draft != null) {
            recipientsField.setText(String.join(", ", draft.recipients()));
            topicField.setText(draft.topic());
            bodyArea.setText(draft.body());
        }
    }

    @FXML
    private void onCancel() {
        dialogStage.close();
    }

    @FXML
    private void onSend() {
        EmailValidator.ParseResult parsed = EmailValidator.parseRecipients(recipientsField.getText());
        if (parsed.hasInvalid()) {
            errorLabel.setText("Indirizzi non validi: " + String.join(", ", parsed.invalid()));
            return;
        }
        if (parsed.valid().isEmpty()) {
            errorLabel.setText("Inserisci almeno un destinatario valido.");
            return;
        }

        String topic = topicField.getText() == null ? "" : topicField.getText().trim();
        String body = bodyArea.getText() == null ? "" : bodyArea.getText();

        Email draft = new Email(0L, model.getUserEmail(), parsed.valid(), topic, body, "");
        errorLabel.setText("");
        setBusy(true);

        CompletableFuture.supplyAsync(() -> gateway.send(model.getUserEmail(), draft))
                .thenAccept(result -> Platform.runLater(() -> handleSendResult(result)));
    }

    private void handleSendResult(GatewayResult result) {
        setBusy(false);
        if (!result.reachable()) {
            model.setConnected(false);
            errorLabel.setText(result.networkError());
            return;
        }
        model.setConnected(true);

        if (result.isOk()) {
            dialogStage.close();
            return;
        }

        StringBuilder sb = new StringBuilder(result.response().message());
        if (!result.response().invalidRecipients().isEmpty()) {
            sb.append(": ").append(String.join(", ", result.response().invalidRecipients()));
        }
        errorLabel.setText(sb.toString());
    }

    private void setBusy(boolean busy) {
        sendButton.setDisable(busy);
        cancelButton.setDisable(busy);
    }
}
