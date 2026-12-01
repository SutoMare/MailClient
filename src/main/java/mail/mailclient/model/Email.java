package mail.mailclient.model;

import java.util.List;
import java.util.Objects;

public record Email(long id, String sender, List<String> recipients,
                    String topic, String text, String sentDate) {

    public Email {
        recipients = recipients == null
                ? List.of()
                : recipients.stream().filter(Objects::nonNull).toList();
    }

    public Email withId(long newId) {
        return new Email(newId, sender, recipients, topic, text, sentDate);
    }

    public Email withSenderAndDate(String newSender, String newSentDate) {
        return new Email(id, newSender, recipients, topic, text, newSentDate);
    }
}