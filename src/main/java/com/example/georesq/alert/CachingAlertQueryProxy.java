package com.example.georesq.alert;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Proxy that briefly caches public active disaster alerts and evicts on alert mutations.
 */
@Component
@Primary
public class CachingAlertQueryProxy implements ActiveAlertQuery {
    private static final Duration DEFAULT_TTL = Duration.ofSeconds(30);

    private final ActiveAlertQuery delegate;
    private final Clock clock;
    private final Duration ttl;
    private List<AlertResponse> cachedAlerts;
    private Instant expiresAt;

    @Autowired
    public CachingAlertQueryProxy(DatabaseActiveAlertQuery delegate) {
        this(delegate, Clock.systemUTC(), DEFAULT_TTL);
    }

    CachingAlertQueryProxy(ActiveAlertQuery delegate, Clock clock, Duration ttl) {
        this.delegate = delegate;
        this.clock = clock;
        this.ttl = ttl;
    }

    @Override
    public synchronized List<AlertResponse> findActiveAlerts() {
        Instant now = clock.instant();
        if (cachedAlerts != null && expiresAt != null && now.isBefore(expiresAt)) {
            return cachedAlerts;
        }
        List<AlertResponse> fresh = List.copyOf(delegate.findActiveAlerts());
        cachedAlerts = fresh;
        expiresAt = now.plus(ttl);
        return fresh;
    }

    public synchronized void evict() {
        cachedAlerts = null;
        expiresAt = null;
    }
}
