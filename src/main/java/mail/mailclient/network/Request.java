package mail.mailclient.network;

import mail.mailclient.model.Email;

public record Request(Command command, String user, Long lastKnownId,
                      Email email, Long emailId) {

    public static Request auth(String user) {
        return new Request(Command.AUTH, user, null, null, null);
    }

    public static Request fetchNew(String user, Long lastKnownId) {
        return new Request(Command.FETCH_NEW, user, lastKnownId, null, null);
    }

    public static Request send(String user, Email email) {
        return new Request(Command.SEND, user, null, email, null);
    }

    public static Request delete(String user, long emailId) {
        return new Request(Command.DELETE, user, null, null, emailId);
    }
}