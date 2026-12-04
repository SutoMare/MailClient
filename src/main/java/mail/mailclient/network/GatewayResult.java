package mail.mailclient.network;

/**
 * Outcome of a stateless request to the mail server.
 * Distinguishes network unreachability ({@code reachable == false})
 * from an application-level {@link Status#ERROR} returned by the server.
 */
public record GatewayResult(boolean reachable, Response response, String networkError) {

    public static GatewayResult reachable(Response response) {
        return new GatewayResult(true, response, "");
    }

    public static GatewayResult unreachable(String networkError) {
        return new GatewayResult(false, null, networkError == null ? "Server non raggiungibile" : networkError);
    }

    public boolean isOk() {
        return reachable && response != null && response.status() == Status.OK;
    }
}
