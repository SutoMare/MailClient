package mail.mailclient.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import mail.mailclient.network.GatewayResult;
import mail.mailclient.network.MailServerGateway;
import mail.mailclient.util.EmailValidator;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Controller for {@code login_view.fxml}.
 */
public class LoginController {

    @FXML
    private TextField emailField;

    @FXML
    private Label errorLabel;

    @FXML
    private Button loginButton;

    private MailServerGateway gateway;
    private Consumer<String> onAuthenticated;

    public void init(MailServerGateway gateway, Consumer<String> onAuthenticated) {
        this.gateway = gateway;
        this.onAuthenticated = onAuthenticated;
    }

    @FXML
    private void onLogin() {
        String raw = emailField.getText();
        String email = raw == null ? "" : raw.trim();

        if (!EmailValidator.isValid(email)) {
            errorLabel.setText("Indirizzo email sintatticamente non valido.");
            return;
        }

        errorLabel.setText("");
        setBusy(true);

        CompletableFuture.supplyAsync(() -> gateway.auth(email))
                .thenAccept(result -> Platform.runLater(() -> handleAuthResult(email, result)));
    }

    private void handleAuthResult(String email, GatewayResult result) {
        setBusy(false);
        if (!result.reachable()) {
            errorLabel.setText(result.networkError());
            return;
        }
        if (!result.isOk()) {
            errorLabel.setText(result.response().message());
            return;
        }
        onAuthenticated.accept(email);
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        emailField.setDisable(busy);
    }
}
