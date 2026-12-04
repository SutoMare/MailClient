package mail.mailclient.service;

import mail.mailclient.model.ClientModel;
import mail.mailclient.network.GatewayResult;
import mail.mailclient.network.MailServerGateway;
import mail.mailclient.network.Status;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Periodically polls the server for new emails (also acting as a connection heartbeat).
 */
public class InboxPoller {

    public static final long DEFAULT_INTERVAL_SECONDS = 3L;

    private final ClientModel model;
    private final MailServerGateway gateway;
    private final long intervalSeconds;
    private final ScheduledExecutorService scheduler;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private volatile boolean initialSyncDone = false;

    public InboxPoller(ClientModel model, MailServerGateway gateway) {
        this(model, gateway, DEFAULT_INTERVAL_SECONDS);
    }

    public InboxPoller(ClientModel model, MailServerGateway gateway, long intervalSeconds) {
        this.model = Objects.requireNonNull(model, "model must not be null");
        this.gateway = Objects.requireNonNull(gateway, "gateway must not be null");
        this.intervalSeconds = intervalSeconds;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "inbox-poller");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        if (started.compareAndSet(false, true)) {
            scheduler.scheduleWithFixedDelay(this::pollOnce, 0, intervalSeconds, TimeUnit.SECONDS);
        }
    }

    public void pollOnce() {
        boolean hasMore;
        do {
            GatewayResult result = gateway.fetchNew(model.getUserEmail(), model.getLastKnownId());
            if (!result.reachable()) {
                model.setConnected(false);
                return;
            }
            model.setConnected(true);

            if (result.response().status() != Status.OK) {
                return;
            }

            model.applyFetchedBatch(result.response().emails(), !initialSyncDone);
            hasMore = result.response().hasMore();
            if (!hasMore) {
                initialSyncDone = true;
            }
        } while (hasMore);
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
