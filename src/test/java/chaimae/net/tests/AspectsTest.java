package chaimae.net.tests;

import chaimae.net.agent.*;
import chaimae.net.annotation.*;
import chaimae.net.container.Container;
import chaimae.net.security.*;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class AspectsTest extends AuthenticatedTest {
    private final Logger audit = Logger.getLogger("chaimae.net.audit");
    private final List<String> messages = new ArrayList<>();
    private boolean oldParents;
    private final Handler capture = new Handler() {
        @Override public void publish(LogRecord record) { messages.add(record.getMessage()); }
        @Override public void flush() { }
        @Override public void close() { }
    };

    @BeforeEach
    void captureLogs() {
        oldParents = audit.getUseParentHandlers();
        audit.setUseParentHandlers(false);
        audit.setLevel(Level.INFO);
        capture.setLevel(Level.ALL);
        audit.addHandler(capture);
    }

    @AfterEach
    void stopCapture() {
        audit.removeHandler(capture);
        audit.setUseParentHandlers(oldParents);
    }

    @Test
    void anonymeNePeutNiLireNiEcrire() {
        var agent = new Agent("Alice");
        SecurityContext.logout();
        assertThrows(SecurityException.class, agent::largestTransaction);
        assertThrows(SecurityException.class, () -> agent.addTransaction(sale("T1", "1")));
        assertThrows(SecurityException.class, () -> Container.getInstance().findAgent("Alice"));
    }

    @Test
    void lecteurPeutLireMaisPasModifierLeModele() {
        var agent = new Agent("Alice");
        Container.getInstance().addAgent(agent);
        agent.addTransaction(sale("T1", "10"));
        authenticate("reader");
        assertEquals("T1", agent.largestTransaction().orElseThrow().id());
        assertTrue(Container.getInstance().findAgent("Alice").isPresent());
        assertThrows(SecurityException.class, () -> agent.addTransaction(sale("T2", "20")));
        assertThrows(SecurityException.class, () -> agent.setStrategy(new HistoryStrategy()));
        assertThrows(SecurityException.class, () -> agent.subscribeTo(new Agent("Bob")));
        assertThrows(SecurityException.class, () -> Container.getInstance().removeAgent("Alice"));
        assertEquals(1, agent.transactions().size());
    }

    @Test
    void traderPeutTraiterLesTransactionsMaisPasAdministrerLeConteneur() {
        var agent = new Agent("Alice");
        Container.getInstance().addAgent(agent);
        authenticate("trader");
        agent.addTransaction(sale("T1", "10"));
        agent.setStrategy(new HistoryStrategy());
        assertEquals(1, agent.transactions().size());
        assertThrows(SecurityException.class, () -> Container.getInstance().addAgent(new Agent("Bob")));
    }

    @Test
    void securitePrecedeLeCacheMemeApresUneLectureAutorisee() {
        var agent = new Agent("Alice");
        agent.addTransaction(sale("T1", "10"));
        agent.largestTransaction();
        long hits = cache.statistics().hits();
        long misses = cache.statistics().misses();
        SecurityContext.logout();
        assertThrows(SecurityException.class, agent::largestTransaction);
        assertEquals(hits, cache.statistics().hits());
        assertEquals(misses, cache.statistics().misses());
        assertTrue(messages.stream().anyMatch(s -> s.contains("status=ERROR:SecurityException")));
    }

    @Test
    void logMesureLaDureeEtConserveLeResultat() {
        var probe = new SecuredProbe();
        assertEquals("result", probe.logged());
        assertTrue(messages.stream().anyMatch(s -> s.contains("SecuredProbe.logged")
                && s.matches(".*duration_us=\\d+ status=OK")));
    }

    @Test
    void logTraceAussiLesExceptionsEtLesPropage() {
        assertThrows(IllegalStateException.class, () -> new SecuredProbe().fail());
        assertTrue(messages.stream().anyMatch(s -> s.contains("SecuredProbe.fail")
                && s.contains("status=ERROR:IllegalStateException")));
    }

    @Test
    void methodeSansLogNeProduitPasDeTrace() {
        assertEquals("plain", new SecuredProbe().plain());
        assertTrue(messages.isEmpty());
    }

    @Test
    void cacheHitEstJournaliseEtLesMotsDePasseNeLeSontPas() {
        var agent = new Agent("Alice");
        agent.largestTransaction();
        agent.largestTransaction();
        assertEquals(2, messages.stream().filter(s -> s.contains("Agent.largestTransaction")).count());
        assertFalse(messages.stream().anyMatch(s -> s.contains(PASSWORD)));
    }

    @Test
    void rolesVidesRefusentEtUnDesRolesSuffit() {
        var probe = new SecuredProbe();
        assertThrows(SecurityException.class, probe::noRoles);
        authenticate("trader");
        assertEquals("allowed", probe.anyRole());
    }

    @Test
    void appelsInternesSontProtegesParLeVraiTissage() {
        authenticate("reader");
        assertThrows(SecurityException.class, () -> new SecuredProbe().internalCall());
    }

    @Test
    void mauvaisMotDePasseEffaceLaSessionEtUtilisateurInconnuEstRefuse() {
        assertNotNull(SecurityContext.current());
        assertThrows(SecurityException.class, () -> AUTH.authenticate("admin", "wrong".toCharArray()));
        assertNull(SecurityContext.current());
        assertThrows(SecurityException.class, () -> AUTH.authenticate("absent", PASSWORD.toCharArray()));
    }

    @Test
    void identiteNestPasTransmiseImplicitementAUnAutreThread() throws Exception {
        var observed = new AtomicReference<User>();
        var thread = new Thread(() -> observed.set(SecurityContext.current()));
        thread.start();
        thread.join();
        assertNull(observed.get());
        assertNotNull(SecurityContext.current());
    }

    @Test
    void identiteEtInscriptionValidentLeursContrats() {
        var roles = new HashSet<>(Set.of("READER"));
        var user = new User("test", roles);
        roles.add("ADMIN");
        assertEquals(Set.of("READER"), user.roles());
        assertThrows(UnsupportedOperationException.class, () -> user.roles().clear());
        assertThrows(IllegalArgumentException.class, () -> new User(" ", Set.of("ADMIN")));
        assertThrows(IllegalArgumentException.class, () -> AUTH.register("admin", PASSWORD.toCharArray(), Set.of("ADMIN")));
        assertThrows(IllegalArgumentException.class, () -> AUTH.register("short", "x".toCharArray(), Set.of("ADMIN")));
    }

    @Test
    void toutesLesOperationsPubliquesDuModeleSontProtegees() {
        for (Class<?> type : List.of(Agent.class, Container.class)) {
            for (var method : type.getDeclaredMethods()) {
                if (Modifier.isPublic(method.getModifiers()) && !method.isSynthetic()
                        && !method.getName().startsWith("ajc$") && !method.getName().equals("getInstance")) {
                    assertNotNull(method.getAnnotation(SecuredBy.class), method.toString());
                }
            }
        }
    }

    public static final class SecuredProbe {
        @Log @SecuredBy(roles = {"ADMIN"})
        public String logged() { return "result"; }
        @Log public String fail() { throw new IllegalStateException("failure"); }
        public String plain() { return "plain"; }
        @SecuredBy(roles = {})
        public String noRoles() { return "forbidden"; }
        @SecuredBy(roles = {"ADMIN", "TRADER"})
        public String anyRole() { return "allowed"; }
        public String internalCall() { return logged(); }
    }
}
