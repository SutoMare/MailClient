package mail.mailclient.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClientModelTest {

    private Email email(long id, String topic) {
        return new Email(id, "bob@mia.mail.com", List.of("alice@mia.mail.com"), topic, "Body", "2026-12-01T10:00:00Z");
    }

    @Test
    void initialLoadUpdatesInboxAndCursorWithoutNotification() {
        ClientModel model = new ClientModel("alice@mia.mail.com", Runnable::run);

        model.applyFetchedBatch(List.of(email(1L, "Primo"), email(2L, "Secondo")), true);

        assertEquals(2L, model.getLastKnownId());
        assertEquals(List.of(2L, 1L), model.getInbox().stream().map(Email::id).toList());
        assertEquals("", model.getNotificationMessage());
    }

    @Test
    void subsequentLoadDeduplicatesAndNotifiesNewMessages() {
        ClientModel model = new ClientModel("alice@mia.mail.com", Runnable::run);
        model.applyFetchedBatch(List.of(email(1L, "Uno")), true);

        model.applyFetchedBatch(List.of(email(1L, "Uno"), email(2L, "Due"), email(3L, "Tre")), false);

        assertEquals(3L, model.getLastKnownId());
        assertEquals(3, model.getInbox().size());
        assertEquals("2 nuovi messaggi ricevuti", model.getNotificationMessage());

        model.clearNotification();
        assertEquals("", model.getNotificationMessage());
    }

    @Test
    void removeEmailUpdatesInbox() {
        ClientModel model = new ClientModel("alice@mia.mail.com", Runnable::run);
        model.applyFetchedBatch(List.of(email(1L, "Uno"), email(2L, "Due")), true);

        model.removeEmail(1L);

        assertEquals(List.of(2L), model.getInbox().stream().map(Email::id).toList());
    }
}
