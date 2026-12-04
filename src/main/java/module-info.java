module mail.mailclient {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.google.gson;

    opens mail.mailclient to javafx.fxml;
    opens mail.mailclient.controller to javafx.fxml;
    opens mail.mailclient.model to com.google.gson;
    opens mail.mailclient.network to com.google.gson;

    exports mail.mailclient;
}