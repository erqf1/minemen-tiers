package de.erqf1.minementiers.data;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

/**
 * Looks up player pages on minemen.club without ever blocking the render thread.
 *
 * <ul>
 *   <li>{@link #get} only reads the cache and, on a miss, queues a lookup. It never waits.</li>
 *   <li>One cache entry per player UUID and section; successful pages live 15 minutes,
 *       unknown players an hour, failures two minutes.</li>
 *   <li>Requests leave one at a time from a queue, at most one every {@code minIntervalMs},
 *       with at most two in flight. HTTP 429 pauses the queue for a minute.</li>
 * </ul>
 */
public final class TierService {

    public static final String BASE_URL = "https://minemen.club/player/";
    public static final String USER_AGENT = "MinemenTiers-Mod/1.1 (Fabric client mod; +https://github.com/erqf1/minemen-tiers)";

    static final long TTL_OK_MS = TimeUnit.MINUTES.toMillis(15);
    static final long TTL_NOT_FOUND_MS = TimeUnit.MINUTES.toMillis(60);
    static final long TTL_ERROR_MS = TimeUnit.MINUTES.toMillis(2);
    static final long BACKOFF_429_MS = TimeUnit.MINUTES.toMillis(1);
    static final int MAX_IN_FLIGHT = 2;
    static final int MAX_QUEUE = 300;
    static final int MAX_CACHE = 4000;

    private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");

    /** Minimal HTTP abstraction so the queue and cache can be tested without the network. */
    public interface Fetcher {
        CompletableFuture<Response> fetch(URI uri);
    }

    public record Response(int status, String body) {
    }

    public enum State {LOADING, OK, NOT_FOUND, ERROR}

    public record Entry(State state, PlayerStats stats, long expiresAt) {
    }

    private record Key(UUID uuid, Section section) {
    }

    private record Pending(Key key, String name) {
    }

    private final Fetcher fetcher;
    private final LongSupplier clock;
    private final long minIntervalMs;
    private final Map<Key, Entry> cache = new ConcurrentHashMap<>();
    private final LinkedHashMap<Key, Pending> queue = new LinkedHashMap<>();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger requestsSent = new AtomicInteger();
    private volatile long nextAllowedAt;
    private ScheduledExecutorService scheduler;

    public TierService(Fetcher fetcher, LongSupplier clock, long minIntervalMs) {
        this.fetcher = Objects.requireNonNull(fetcher);
        this.clock = Objects.requireNonNull(clock);
        this.minIntervalMs = minIntervalMs;
    }

    /** The production service: real HTTP, wall clock, background dispatcher thread. */
    public static TierService createDefault() {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .executor(Executors.newFixedThreadPool(MAX_IN_FLIGHT, r -> {
                    Thread t = new Thread(r, "MinemenTiers-HTTP");
                    t.setDaemon(true);
                    return t;
                }))
                .build();
        Fetcher fetcher = uri -> client.sendAsync(
                        HttpRequest.newBuilder(uri)
                                .timeout(Duration.ofSeconds(12))
                                .header("User-Agent", USER_AGENT)
                                .header("Accept", "text/html")
                                .GET().build(),
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(r -> new Response(r.statusCode(), r.body()));
        TierService service = new TierService(fetcher, System::currentTimeMillis, 750);
        service.start();
        return service;
    }

    public synchronized void start() {
        if (scheduler != null) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "MinemenTiers-Queue");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(this::pump, 250, 250, TimeUnit.MILLISECONDS);
    }

    public synchronized void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    /**
     * Returns the cached stats or {@code null}. On a miss or an expired entry the player is queued.
     * Safe to call every frame from the render thread.
     */
    public PlayerStats get(UUID uuid, String name, Section section) {
        if (uuid == null || name == null || !VALID_NAME.matcher(name).matches()) {
            return null;
        }
        Key key = new Key(uuid, section);
        Entry entry = cache.get(key);
        long now = clock.getAsLong();
        if (entry != null && (entry.state() == State.LOADING || entry.expiresAt() > now)) {
            return entry.stats();
        }
        enqueue(key, name, entry);
        return entry == null ? null : entry.stats();
    }

    public Entry entry(UUID uuid, Section section) {
        return cache.get(new Key(uuid, section));
    }

    public void clear() {
        synchronized (queue) {
            queue.clear();
        }
        cache.clear();
    }

    public int requestsSent() {
        return requestsSent.get();
    }

    public int queued() {
        synchronized (queue) {
            return queue.size();
        }
    }

    /** Test hook: put a result straight into the cache. */
    public void put(UUID uuid, Section section, PlayerStats stats) {
        cache.put(new Key(uuid, section), new Entry(State.OK, stats, clock.getAsLong() + TTL_OK_MS));
    }

    private void enqueue(Key key, String name, Entry previous) {
        synchronized (queue) {
            if (queue.containsKey(key)) {
                return;
            }
            if (queue.size() >= MAX_QUEUE) {
                // Drop the oldest request; whoever is still on screen asks again next frame.
                Iterator<Key> it = queue.keySet().iterator();
                Key oldest = it.next();
                it.remove();
                cache.remove(oldest, cache.get(oldest));
            }
            queue.put(key, new Pending(key, name));
            // Keep showing stale data while the refresh is pending.
            cache.put(key, new Entry(State.LOADING, previous == null ? null : previous.stats(), Long.MAX_VALUE));
        }
    }

    /** Sends at most one queued request. Called by the scheduler, and directly by tests. */
    public void pump() {
        long now = clock.getAsLong();
        if (now < nextAllowedAt || inFlight.get() >= MAX_IN_FLIGHT) {
            return;
        }
        Pending next;
        synchronized (queue) {
            Iterator<Pending> it = queue.values().iterator();
            if (!it.hasNext()) {
                return;
            }
            next = it.next();
            it.remove();
        }
        nextAllowedAt = now + minIntervalMs;
        inFlight.incrementAndGet();
        requestsSent.incrementAndGet();
        URI uri = URI.create(BASE_URL + URLEncoder.encode(next.name(), StandardCharsets.UTF_8)
                + "/practice/" + next.key().section().path());
        CompletableFuture<Response> future;
        try {
            future = fetcher.fetch(uri);
        } catch (RuntimeException e) {
            future = CompletableFuture.failedFuture(e);
        }
        future.whenComplete((response, error) -> {
            try {
                complete(next.key(), response, error);
            } finally {
                inFlight.decrementAndGet();
            }
        });
    }

    private void complete(Key key, Response response, Throwable error) {
        long now = clock.getAsLong();
        Entry old = cache.get(key);
        PlayerStats stale = old == null ? null : old.stats();
        Entry result;
        if (error != null || response == null) {
            result = new Entry(State.ERROR, stale, now + TTL_ERROR_MS);
        } else if (response.status() == 200) {
            PlayerStats stats;
            try {
                stats = PlayerPageParser.parse(response.body());
            } catch (RuntimeException e) {
                stats = PlayerStats.EMPTY;
            }
            result = new Entry(State.OK, stats, now + TTL_OK_MS);
        } else if (response.status() == 404) {
            result = new Entry(State.NOT_FOUND, PlayerStats.EMPTY, now + TTL_NOT_FOUND_MS);
        } else {
            if (response.status() == 429 || response.status() == 503) {
                nextAllowedAt = Math.max(nextAllowedAt, now + BACKOFF_429_MS);
            }
            result = new Entry(State.ERROR, stale, now + TTL_ERROR_MS);
        }
        cache.put(key, result);
        trim();
    }

    private void trim() {
        if (cache.size() <= MAX_CACHE) {
            return;
        }
        long now = clock.getAsLong();
        cache.entrySet().removeIf(e -> e.getValue().state() != State.LOADING && e.getValue().expiresAt() <= now);
        if (cache.size() > MAX_CACHE) {
            // Still too big: drop arbitrary finished entries until it fits.
            Iterator<Map.Entry<Key, Entry>> it = cache.entrySet().iterator();
            while (cache.size() > MAX_CACHE * 3 / 4 && it.hasNext()) {
                if (it.next().getValue().state() != State.LOADING) {
                    it.remove();
                }
            }
        }
    }
}
