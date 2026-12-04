package mail.mailclient;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import mail.mailclient.controller.LoginController;
import mail.mailclient.controller.MainController;
import mail.mailclient.model.ClientModel;
import mail.mailclient.network.MailServerGateway;
import mail.mailclient.service.InboxPoller;

import java.io.IOException;

/**
 * Main JavaFX application for MailClient.
 */
public class ClientApplication extends Application {

    private MailServerGateway gateway;
    private InboxPoller poller;

    @Override
    public void start(Stage stage) throws IOException {
        gateway = new MailServerGateway();

        FXMLLoader loader = new FXMLLoader(ClientApplication.class.getResource("login_view.fxml"));
        Scene loginScene = new Scene(loader.load());

        LoginController loginController = loader.getController();
        loginController.init(gateway, email -> showMainWindow(stage, email));

        stage.setTitle("MailClient — Login");
        stage.setScene(loginScene);
        stage.setOnCloseRequest(event -> shutdownPoller());
        stage.show();
    }

    private void showMainWindow(Stage stage, String userEmail) {
        try {
            ClientModel model = new ClientModel(userEmail, Platform::runLater);
            model.setConnected(true);
            poller = new InboxPoller(model, gateway);

            FXMLLoader loader = new FXMLLoader(ClientApplication.class.getResource("main_view.fxml"));
            Scene mainScene = new Scene(loader.load());

            MainController mainController = loader.getController();
            mainController.init(stage, model, gateway);

            stage.setTitle("MailClient — " + userEmail);
            stage.setScene(mainScene);
            stage.centerOnScreen();

            poller.start();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare main_view.fxml", e);
        }
    }

    @Override
    public void stop() {
        shutdownPoller();
    }

    private void shutdownPoller() {
        if (poller != null) {
            poller.shutdown();
        }
    }
}
