package mail.mailclient.network;

import com.google.gson.JsonParseException;
import mail.mailclient.model.Email;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Stateless socket client for communicating with MailServer.
 * Opens a fresh TCP socket per operation, sends one JSON line, reads one JSON line, and closes.
 */
public class MailServerGateway {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 9090;
    public static final int CONNECT_TIMEOUT_MS = 3000;
    public static final int SOCKET_TIMEOUT_MS = 5000;

    private final String host;
    private final int port;

    public MailServerGateway() {
        this(DEFAULT_HOST, DEFAULT_PORT);
    }

    public MailServerGateway(String host, int port) {
        this.host = Objects.requireNonNull(host, "host must not be null");
        this.port = port;
    }

    public GatewayResult auth(String user) {
        return execute(Request.auth(user));
    }

    public GatewayResult fetchNew(String user, Long lastKnownId) {
        return execute(Request.fetchNew(user, lastKnownId));
    }

    public GatewayResult send(String user, Email email) {
        return execute(Request.send(user, email));
    }

    public GatewayResult delete(String user, long emailId) {
        return execute(Request.delete(user, emailId));
    }

    public GatewayResult execute(Request request) {
        Objects.requireNonNull(request, "request must not be null");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(SOCKET_TIMEOUT_MS);

            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            writer.write(ProtocolCodec.encode(request));
            writer.newLine();
            writer.flush();

            String responseLine = reader.readLine();
            if (responseLine == null || responseLine.isBlank()) {
                return GatewayResult.unreachable("Connessione chiusa dal server senza risposta");
            }
            Response response = ProtocolCodec.decodeResponse(responseLine);
            return GatewayResult.reachable(response);
        } catch (IOException | JsonParseException e) {
            return GatewayResult.unreachable("Server non raggiungibile: " + e.getMessage());
        }
    }
}
