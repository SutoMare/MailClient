package mail.mailclient.service;

import mail.mailclient.model.ClientModel;
import mail.mailclient.model.Email;
import mail.mailclient.network.MailServerGateway;
import mail.mailclient.network.ProtocolCodec;
import mail.mailclient.network.Request;
import mail.mailclient.network.Response;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InboxPollerTest {

    private Email email(long id, String topic) {
        return new Email(id, "bob@mia.mail.com", List.of("alice@mia.mail.com"), topic, "Body", "2026-12-01T10:00:00Z");
    }

    @Test
    void pollOnceLoopsUntilHasMoreIsFalseAndTracksConnection() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            int port = server.getLocalPort();

            Thread serverThread = new Thread(() -> {
                try {
                    // First batch: hasMore = true
                    try (Socket s1 = server.accept()) {
                        respond(s1, Response.ok(List.of(email(1L, "Uno")), true));
                    }
                    // Second batch: hasMore = false
                    try (Socket s2 = server.accept()) {
                        respond(s2, Response.ok(List.of(email(2L, "Due")), false));
                    }
                    // Subsequent poll with new message
                    try (Socket s3 = server.accept()) {
                        respond(s3, Response.ok(List.of(email(3L, "Tre")), false));
                    }
                } catch (IOException ignored) {
                }
            });
            serverThread.setDaemon(true);
            serverThread.start();

            ClientModel model = new ClientModel("alice@mia.mail.com", Runnable::run);
            InboxPoller poller = new InboxPoller(model, new MailServerGateway("localhost", port));

            poller.pollOnce();
            assertTrue(model.isConnected());
            assertEquals(2, model.getInbox().size());
            assertEquals(2L, model.getLastKnownId());
            assertEquals("", model.getNotificationMessage());

            poller.pollOnce();
            assertTrue(model.isConnected());
            assertEquals(3, model.getInbox().size());
            assertEquals("1 nuovo messaggio ricevuto", model.getNotificationMessage());
        }

        // Now server socket is closed: pollOnce should set connected = false without throwing
        int closedPort;
        try (ServerSocket ss = new ServerSocket(0)) {
            closedPort = ss.getLocalPort();
        }
        ClientModel offlineModel = new ClientModel("alice@mia.mail.com", Runnable::run);
        offlineModel.setConnected(true);
        InboxPoller offlinePoller = new InboxPoller(offlineModel, new MailServerGateway("localhost", closedPort));

        offlinePoller.pollOnce();
        assertFalse(offlineModel.isConnected());
    }

    private void respond(Socket socket, Response response) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        Request req = ProtocolCodec.decodeRequest(in.readLine());
        assertNotNull(req);
        out.write(ProtocolCodec.encode(response));
        out.newLine();
        out.flush();
    }
}
