package mail.mailclient.network;

import com.google.gson.JsonParseException;
import mail.mailclient.model.Email;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProtocolCodecTest {

    @Test
    void emailMultilineEQuoteRestaSuUnaRiga() {
        Email email = new Email(0, "alice@mail.com", List.of("bob@mail.com"),
                "Ciao \"mondo\"", "riga1\nriga2\r\nriga3 \\ fine", "2026-12-01T10:00:00");
        Request request = Request.send("alice@mail.com", email);

        String line = ProtocolCodec.encode(request);

        assertFalse(line.contains("\n"));
        assertFalse(line.contains("\r"));
        assertEquals(request, ProtocolCodec.decodeRequest(line));
    }

    @Test
    void rispostaConEmailEHasMoreFaIlGiroCompleto() {
        Email email = new Email(7, "alice@mail.com", List.of("bob@mail.com"),
                "Oggetto", "Testo", "2026-12-01T10:00:00");
        Response response = Response.ok(List.of(email), true);

        String line = ProtocolCodec.encode(response);

        assertFalse(line.contains("\n"));
        assertEquals(response, ProtocolCodec.decodeResponse(line));
    }

    @Test
    void comandoSconosciutoDiventaNull() {
        Request request = ProtocolCodec.decodeRequest(
                "{\"command\":\"BOH\",\"user\":\"alice@mail.com\"}");

        assertNull(request.command());
    }

    @Test
    void jsonMalformatoLanciaJsonParseException() {
        assertThrows(JsonParseException.class,
                () -> ProtocolCodec.decodeRequest("questo non e' json"));
        assertThrows(JsonParseException.class,
                () -> ProtocolCodec.decodeRequest(""));
    }
}