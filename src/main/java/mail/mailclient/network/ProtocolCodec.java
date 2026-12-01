package mail.mailclient.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

public final class ProtocolCodec {

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private ProtocolCodec() { }

    public static String encode(Request request) {
        return GSON.toJson(request);
    }

    public static String encode(Response response) {
        return GSON.toJson(response);
    }

    public static Request decodeRequest(String line) {
        return parse(line, Request.class);
    }

    public static Response decodeResponse(String line) {
        return parse(line, Response.class);
    }

    private static <T> T parse(String line, Class<T> type) {
        if (line == null || line.isBlank()) {
            throw new JsonParseException("Messaggio vuoto");
        }
        T value = GSON.fromJson(line, type);
        if (value == null) {
            throw new JsonParseException("Messaggio vuoto");
        }
        return value;
    }
}