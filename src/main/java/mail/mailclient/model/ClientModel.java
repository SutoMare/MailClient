package mail.mailclient.model;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;

/**
 * Observable client state (user email, connection status, inbox list, notifications).
 * All JavaFX property/list mutations are dispatched through {@code uiExecutor}.
 */
public class ClientModel {

    private final StringProperty userEmail = new SimpleStringProperty("");
    private final BooleanProperty connected = new SimpleBooleanProperty(false);
    private final StringProperty notificationMessage = new SimpleStringProperty("");

    private final ObservableList<Email> inbox = FXCollections.observableArrayList();
    private final ObservableList<Email> readOnlyInbox = FXCollections.unmodifiableObservableList(inbox);

    private final Set<Long> knownIds = new HashSet<>();
    private Long lastKnownId;
    private final Executor uiExecutor;

    public ClientModel(String userEmail, Executor uiExecutor) {
        this.userEmail.set(Objects.requireNonNull(userEmail, "userEmail must not be null"));
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor must not be null");
    }

    public String getUserEmail() {
        return userEmail.get();
    }

    public ReadOnlyStringProperty userEmailProperty() {
        return userEmail;
    }

    public boolean isConnected() {
        return connected.get();
    }

    public ReadOnlyBooleanProperty connectedProperty() {
        return connected;
    }

    public void setConnected(boolean value) {
        uiExecutor.execute(() -> connected.set(value));
    }

    public String getNotificationMessage() {
        return notificationMessage.get();
    }

    public ReadOnlyStringProperty notificationMessageProperty() {
        return notificationMessage;
    }

    public void clearNotification() {
        uiExecutor.execute(() -> notificationMessage.set(""));
    }

    public ObservableList<Email> getInbox() {
        return readOnlyInbox;
    }

    public synchronized Long getLastKnownId() {
        return lastKnownId;
    }

    public void applyFetchedBatch(List<Email> batch, boolean initialLoad) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        List<Email> added = new ArrayList<>();
        synchronized (this) {
            for (Email email : batch) {
                if (email == null) {
                    continue;
                }
                if (lastKnownId == null || email.id() > lastKnownId) {
                    lastKnownId = email.id();
                }
                if (knownIds.add(email.id())) {
                    added.add(email);
                }
            }
        }

        if (added.isEmpty()) {
            return;
        }

        uiExecutor.execute(() -> {
            inbox.addAll(added);
            inbox.sort(Comparator.comparingLong(Email::id).reversed());
            if (!initialLoad) {
                int count = added.size();
                notificationMessage.set(count == 1
                        ? "1 nuovo messaggio ricevuto"
                        : count + " nuovi messaggi ricevuti");
            }
        });
    }

    public void removeEmail(long emailId) {
        synchronized (this) {
            knownIds.remove(emailId);
        }
        uiExecutor.execute(() -> inbox.removeIf(e -> e.id() == emailId));
    }
}
