package de.erqf1.minementiers.data;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class TierServiceTest {

    private final AtomicLong now = new AtomicLong(1_000_000);
    private final List<URI> requested = new ArrayList<>();
    private final List<CompletableFuture<TierService.Response>> pending = new ArrayList<>();
    private TierService service;

    @BeforeEach
    void setUp() {
        service = new TierService(uri -> {
            requested.add(uri);
            CompletableFuture<TierService.Response> f = new CompletableFuture<>();
            pending.add(f);
            return f;
        }, now::get, 750);
    }

    private static UUID uuid(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    @Test
    void getNeverBlocksAndQueuesOnce() {
        UUID id = uuid(1);
        for (int i = 0; i < 100; i++) {
            assertNull(service.get(id, "Alice", Section.MODERN));
        }
        assertEquals(1, service.queued());
        assertEquals(0, requested.size(), "nothing is sent before the queue is pumped");
        service.pump();
        assertEquals(1, requested.size());
        assertEquals("https://minemen.club/player/Alice/practice/modern", requested.get(0).toString());
        // more frames while in flight: no second request
        for (int i = 0; i < 100; i++) {
            service.get(id, "Alice", Section.MODERN);
            service.pump();
        }
        assertEquals(1, requested.size());
    }

    @Test
    void cachesResultPerUuidAndSection() throws Exception {
        UUID id = uuid(2);
        service.get(id, "Bob", Section.MODERN);
        service.pump();
        pending.get(0).complete(new TierService.Response(200, PlayerPageParserTest.fixture("modern.html")));
        PlayerStats stats = service.get(id, "Bob", Section.MODERN);
        assertNotNull(stats);
        assertEquals("HT3", stats.overall().tier());
        assertEquals(0, service.queued(), "cached, no new lookup");
        // a different player is a separate lookup
        assertNull(service.get(uuid(99), "Bob", Section.MODERN));
        assertEquals(1, service.queued());
    }

    @Test
    void rateLimitsRequests() {
        for (int i = 0; i < 5; i++) {
            service.get(uuid(10 + i), "P" + i, Section.MODERN);
        }
        service.pump();
        service.pump();
        assertEquals(1, requested.size(), "second request has to wait for the interval");
        now.addAndGet(750);
        service.pump();
        assertEquals(2, requested.size());
        now.addAndGet(750);
        service.pump();
        assertEquals(2, requested.size(), "at most two in flight");
        pending.get(0).complete(new TierService.Response(404, ""));
        service.pump();
        assertEquals(3, requested.size());
    }

    @Test
    void notFoundIsCachedLonger() {
        UUID id = uuid(3);
        service.get(id, "Nobody", Section.MODERN);
        service.pump();
        pending.get(0).complete(new TierService.Response(404, ""));
        assertEquals(TierService.State.NOT_FOUND, service.entry(id, Section.MODERN).state());
        now.addAndGet(TierService.TTL_OK_MS + 1000);
        service.get(id, "Nobody", Section.MODERN);
        assertEquals(0, service.queued(), "404 is still cached");
        now.addAndGet(TierService.TTL_NOT_FOUND_MS);
        service.get(id, "Nobody", Section.MODERN);
        assertEquals(1, service.queued(), "expired, asks again");
    }

    @Test
    void tooManyRequestsPausesTheQueue() {
        service.get(uuid(4), "A", Section.MODERN);
        service.get(uuid(5), "B", Section.MODERN);
        service.pump();
        pending.get(0).complete(new TierService.Response(429, ""));
        now.addAndGet(5_000);
        service.pump();
        assertEquals(1, requested.size(), "paused after 429");
        now.addAndGet(TierService.BACKOFF_429_MS);
        service.pump();
        assertEquals(2, requested.size());
    }

    @Test
    void errorKeepsStaleDataAndRetriesLater() throws Exception {
        UUID id = uuid(6);
        service.get(id, "Carl", Section.MODERN);
        service.pump();
        pending.get(0).complete(new TierService.Response(200, PlayerPageParserTest.fixture("modern.html")));
        now.addAndGet(TierService.TTL_OK_MS + 1);
        assertNotNull(service.get(id, "Carl", Section.MODERN), "stale data shown while refreshing");
        now.addAndGet(1000);
        service.pump();
        pending.get(1).completeExceptionally(new RuntimeException("offline"));
        assertNotNull(service.get(id, "Carl", Section.MODERN));
        assertEquals(TierService.State.ERROR, service.entry(id, Section.MODERN).state());
    }

    @Test
    void rejectsInvalidNames() {
        assertNull(service.get(uuid(7), "bad name!", Section.MODERN));
        assertNull(service.get(uuid(7), "../../etc", Section.MODERN));
        assertNull(service.get(null, "Alice", Section.MODERN));
        assertEquals(0, service.queued());
    }
}
