package mail.mailclient.network;

import mail.mailclient.model.Email;

import java.util.List;

public record Response(Status status, String message, List<Email> emails,
                       boolean hasMore, List<String> invalidRecipients) {

    public Response {
        message = message == null ? "" : message;
        emails = emails == null ? List.of() : List.copyOf(emails);
        invalidRecipients = invalidRecipients == null
                ? List.of() : List.copyOf(invalidRecipients);
    }

    public static Response ok() {
        return new Response(Status.OK, "", List.of(), false, List.of());
    }

    public static Response ok(List<Email> emails, boolean hasMore) {
        return new Response(Status.OK, "", emails, hasMore, List.of());
    }

    public static Response error(String message) {
        return new Response(Status.ERROR, message, List.of(), false, List.of());
    }

    public static Response invalidRecipients(String message, List<String> invalid) {
        return new Response(Status.ERROR, message, List.of(), false, invalid);
    }
}