package mail.mailclient.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure helper for building Reply, Reply-All, and Forward email drafts.
 */
public final class MailComposer {

    public record Draft(List<String> recipients, String topic, String body) {
        public Draft {
            recipients = recipients == null ? List.of() : List.copyOf(recipients);
            topic = topic == null ? "" : topic;
            body = body == null ? "" : body;
        }
    }

    private MailComposer() {
    }

    public static Draft replyDraft(Email original) {
        Objects.requireNonNull(original, "original must not be null");
        List<String> recipients = original.sender().isBlank()
                ? List.of()
                : List.of(original.sender());
        return new Draft(
                recipients,
                prefixTopic(original.topic(), "Re: "),
                formatQuotedBody(original)
        );
    }

    /**
     * Reply-All includes the original sender plus all original recipients,
     * deduplicated and without excluding anyone (including the current user).
     */
    public static Draft replyAllDraft(Email original) {
        Objects.requireNonNull(original, "original must not be null");
        Set<String> recipients = new LinkedHashSet<>();
        if (!original.sender().isBlank()) {
            recipients.add(original.sender());
        }
        for (String recipient : original.recipients()) {
            if (recipient != null && !recipient.isBlank()) {
                recipients.add(recipient);
            }
        }
        return new Draft(
                new ArrayList<>(recipients),
                prefixTopic(original.topic(), "Re: "),
                formatQuotedBody(original)
        );
    }

    public static Draft forwardDraft(Email original) {
        Objects.requireNonNull(original, "original must not be null");
        return new Draft(
                List.of(),
                prefixTopic(original.topic(), "Fwd: "),
                formatForwardedBody(original)
        );
    }

    private static String prefixTopic(String topic, String prefix) {
        String safeTopic = topic == null ? "" : topic;
        if (safeTopic.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return safeTopic;
        }
        return prefix + safeTopic;
    }

    private static String formatQuotedBody(Email original) {
        return "\n\n--- Messaggio originale da " + original.sender()
                + " (" + original.sentDate() + ") ---\n" + original.text();
    }

    private static String formatForwardedBody(Email original) {
        return "\n\n--- Messaggio inoltrato ---\n"
                + "Da: " + original.sender() + "\n"
                + "A: " + String.join(", ", original.recipients()) + "\n"
                + "Data: " + original.sentDate() + "\n"
                + "Oggetto: " + original.topic() + "\n\n"
                + original.text();
    }
}
