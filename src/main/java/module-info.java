module mail.mailclient {
    requires javafx.controls;
    requires javafx.fxml;


    opens mail.mailclient to javafx.fxml;
    exports mail.mailclient;
}