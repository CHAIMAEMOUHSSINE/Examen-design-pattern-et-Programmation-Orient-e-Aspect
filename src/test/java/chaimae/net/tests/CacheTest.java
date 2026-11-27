package chaimae.net.tests;

import chaimae.net.agent.*;
import chaimae.net.annotation.*;
import chaimae.net.cache.Versioned;
import chaimae.net.security.SecurityContext;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CacheTest extends AuthenticatedTest {
    @Test
    void deuxLecturesNeCalculentQuUneFois() {
        var agent = new Agent("Alice");
        var tx = sale("T1", "10");
        agent.addTransaction(tx);
        assertSame(tx, agent.largestTransaction().orElseThrow());
        assertSame(tx, agent.largestTransaction().orElseThrow());
        assertEquals(1, cache.statistics().misses());
        assertEquals(1, cache.statistics().hits());
        assertEquals(1, cache.statistics().entries());
    }

    @Test
    void resultatVideEstAussiMisEnCachePuisInvalideParLAjout() {
        var agent = new Agent("Alice");
        assertTrue(agent.largestTransaction().isEmpty());
        assertTrue(agent.largestTransaction().isEmpty());
        agent.addTransaction(sale("T1", "10"));
        assertEquals("T1", agent.largestTransaction().orElseThrow().id());
        assertEquals(2, cache.statistics().misses());
        assertEquals(1, cache.statistics().hits());
    }

    @Test
    void maximumEstRecalculeApresUnAjoutPlusGrandOuPlusPetit() {
        var agent = new Agent("Alice");
        agent.addTransaction(sale("T1", "10"));
        agent.largestTransaction();
        agent.addTransaction(sale("T2", "20"));
        assertEquals("T2", agent.largestTransaction().orElseThrow().id());
        agent.addTransaction(sale("T3", "1"));
        assertEquals("T2", agent.largestTransaction().orElseThrow().id());
        assertEquals(3, cache.statistics().misses());
        assertEquals(1, cache.statistics().entries());
    }

    @Test
    void agentsDeMemeNomNePartagentPasLeurCache() {
        var first = new Agent("Alice");
        var second = new Agent("Alice");
        first.addTransaction(sale("T1", "10"));
        second.addTransaction(sale("T2", "99"));
        assertEquals("T1", first.largestTransaction().orElseThrow().id());
        assertEquals("T2", second.largestTransaction().orElseThrow().id());
        assertEquals(2, cache.statistics().entries());
    }

    @Test
    void ajoutRejeteNInvalidePasUneVersionValide() {
        var agent = new Agent("Alice");
        agent.addTransaction(sale("T1", "10"));
        agent.largestTransaction();
        assertThrows(IllegalArgumentException.class, () -> agent.addTransaction(sale("T1", "99")));
        assertEquals("T1", agent.largestTransaction().orElseThrow().id());
        assertEquals(1, cache.statistics().misses());
        assertEquals(1, cache.statistics().hits());
    }

    @Test
    void notificationNeModifiantPasLesTransactionsPropresNInvalidePasLeMaximum() {
        var source = new Agent("Source");
        var observer = new Agent("Observer");
        observer.setStrategy(new ScoringStrategy());
        observer.subscribeTo(source);
        observer.addTransaction(sale("Own", "5"));
        observer.largestTransaction();
        source.addTransaction(sale("Other", "100"));
        assertEquals("Own", observer.largestTransaction().orElseThrow().id());
        assertEquals(1, cache.statistics().hits());
    }

    @Test
    void exceptionNonMemoriseeEtVersionsRemplacentLesEntrees() {
        var probe = new Probe();
        probe.fail = true;
        assertThrows(IllegalStateException.class, probe::compute);
        probe.fail = false;
        assertEquals("value-2", probe.compute());
        assertEquals("value-2", probe.compute());
        probe.bump();
        assertEquals("value-3", probe.compute());
        assertEquals(3, probe.calls);
        assertEquals(3, cache.statistics().misses());
        assertEquals(1, cache.statistics().entries());
    }

    @Test
    void identiteEtSignatureFontPartieDeLaCle() {
        var first = new Probe();
        var second = new Probe();
        assertEquals(first, second); // Meme equals : le cache doit quand meme utiliser l'identite.
        first.compute();
        second.compute();
        assertEquals("other", first.other());
        assertEquals(1, first.calls);
        assertEquals(1, second.calls);
        assertEquals(3, cache.statistics().entries());
    }

    @Test
    void contratSansArgumentEstExplicite() {
        assertThrows(IllegalArgumentException.class, () -> new Probe().withArgument("x"));
    }

    @Test
    void deuxAppelsConcurrentsDuneMemeVersionNeRecalculentPas() throws Exception {
        var probe = new Probe();
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        Callable<String> call = () -> {
            authenticate("admin");
            try { start.await(); return probe.compute(); }
            finally { SecurityContext.logout(); }
        };
        try {
            var first = pool.submit(call);
            var second = pool.submit(call);
            start.countDown();
            assertEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, probe.calls);
            assertEquals(1, cache.statistics().misses());
            assertEquals(1, cache.statistics().hits());
        } finally { pool.shutdownNow(); }
    }

    public static final class Probe implements Versioned {
        private long version;
        int calls;
        boolean fail;
        @Override public synchronized long version() { return version; }
        synchronized void bump() { version++; }
        @Cachable @SecuredBy(roles = {"ADMIN"})
        public String compute() {
            calls++;
            if (fail) { throw new IllegalStateException("failure"); }
            return "value-" + calls;
        }
        @Cachable public String other() { return "other"; }
        @Cachable public String withArgument(String value) { return value; }
        @Override public boolean equals(Object other) { return other instanceof Probe; }
        @Override public int hashCode() { return 1; }
    }
}
