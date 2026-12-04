package mail.mailclient.network;

import mail.mailclient.model.Email;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MailServerGatewayTest {

    @Test
    void roundTripCommandsWithMockServer() throws Exception {
        Email sample = new Email(1L, "alice@mia.mail.com", List.of("bob@mia.mail.com"), "Hi", "Body", "2026-12-01T10:00:00Z");

        try (ServerSocket server = new ServerSocket(0)) {
            int port = server.getLocalPort();
            AtomicReference<Request> lastRequest = new AtomicReference<>();

            Thread serverThread = new Thread(() -> {
                try {
                    for (int i = 0; i < 4; i++) {
                        try (Socket client = server.accept()) {
                            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
                            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8));

                            Request req = ProtocolCodec.decodeRequest(in.readLine());
                            lastRequest.set(req);

                            Response res = switch (req.command()) {
                                case AUTH, SEND, DELETE -> Response.ok();
                                case FETCH_NEW -> Response.ok(List.of(sample), false);
                            };
                            out.write(ProtocolCodec.encode(res));
                            out.newLine();
                            out.flush();
                        }
                    }
                } catch (IOException ignored) {
                }
            });
            serverThread.setDaemon(true);
            serverThread.start();

            MailServerGateway gateway = new MailServerGateway("localhost", port);

            GatewayResult auth = gateway.auth("alice@mia.mail.com");
            assertTrue(auth.isOk());
            assertEquals(Command.AUTH, lastRequest.get().command());

            GatewayResult fetch = gateway.fetchNew("bob@mia.mail.com", null);
            assertTrue(fetch.isOk());
            assertEquals(1, fetch.response().emails().size());
            assertEquals(sample, fetch.response().emails().get(0));

            GatewayResult send = gateway.send("alice@mia.mail.com", sample);
            assertTrue(send.isOk());

            GatewayResult del = gateway.delete("bob@mia.mail.com", 1L);
            assertTrue(del.isOk());

            serverThread.join(2000);
        }
    }

    @Test
    void applicationErrorKeepsReachableTrue() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            int port = server.getLocalPort();
            Thread t = new Thread(() -> {
                try (Socket client = server.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
                    BufferedWriter out = new BufferedWriter(new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8));
                    in.readLine();
                    out.write(ProtocolCodec.encode(Response.invalidRecipients("Destinatari inesistenti", List.of("ghost@mia.mail.com"))));
                    out.newLine();
                    out.flush();
                } catch (IOException ignored) {
                }
            });
            t.setDaemon(true);
            t.start();

            MailServerGateway gateway = new MailServerGateway("localhost", port);
            Email draft = new Email(0L, "alice@mia.mail.com", List.of("ghost@mia.mail.com"), "Hi", "Body", "");
            GatewayResult res = gateway.send("alice@mia.mail.com", draft);

            assertTrue(res.reachable());
            assertFalse(res.isOk());
            assertEquals(Status.ERROR, res.response().status());
            assertEquals(List.of("ghost@mia.mail.com"), res.response().invalidRecipients());
        }
    }

    @Test
    void unreachableServerReturnsUnreachableWithoutThrowing() throws Exception {
        int closedPort;
        try (ServerSocket ss = new ServerSocket(0)) {
            closedPort = ss.getLocalPort();
        }

        MailServerGateway gateway = new MailServerGateway("localhost", closedPort);
        GatewayResult res = gateway.auth("alice@mia.mail.com");

        assertFalse(res.reachable());
        assertFalse(res.isOk());
        assertNull(res.response());
        assertFalse(res.networkError().isBlank());
    }

    @Test
    void malformedJsonResponseReturnsUnreachable() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            int port = server.getLocalPort();
            Thread t = new Thread(() -> {
                try (Socket client = server.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
                    BufferedWriter out = new BufferedWriter(new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8));
                    in.readLine();
                    out.write("{broken json");
                    out.newLine();
                    out.flush();
                } catch (IOException ignored) {
                }
            });
            t.setDaemon(true);
            t.start();

            MailServerGateway gateway = new MailServerGateway("localhost", port);
            GatewayResult res = gateway.auth("alice@mia.mail.com");

            assertFalse(res.reachable());
            assertFalse(res.isOk());
        }
    }
}
