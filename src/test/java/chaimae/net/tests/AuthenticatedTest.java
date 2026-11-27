package chaimae.net.tests;

import chaimae.net.aop.CacheAspect;
import chaimae.net.container.Container;
import chaimae.net.model.*;
import chaimae.net.security.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.aspectj.lang.Aspects;
import org.junit.jupiter.api.*;

abstract class AuthenticatedTest {
    protected static final String PASSWORD = "Test-Only-2026!";
    protected static final AuthenticationService AUTH = accounts();
    protected final CacheAspect cache = Aspects.aspectOf(CacheAspect.class);
    private Level oldLevel;

    private static AuthenticationService accounts() {
        var authentication = new AuthenticationService();
        char[] password = PASSWORD.toCharArray();
        try {
            authentication.register("admin", password, Set.of("ADMIN"));
            authentication.register("trader", password, Set.of("TRADER"));
            authentication.register("reader", password, Set.of("READER"));
            return authentication;
        } finally { Arrays.fill(password, '\0'); }
    }

    protected static void authenticate(String name) {
        char[] password = PASSWORD.toCharArray();
        try { AUTH.authenticate(name, password); }
        finally { Arrays.fill(password, '\0'); }
    }

    @BeforeEach
    void prepareIdentity() {
        var logger = Logger.getLogger("chaimae.net.audit");
        oldLevel = logger.getLevel();
        logger.setLevel(Level.OFF);
        authenticate("admin");
        Container.getInstance().clear();
        cache.clear();
    }

    @AfterEach
    void releaseIdentity() {
        SecurityContext.logout();
        Logger.getLogger("chaimae.net.audit").setLevel(oldLevel);
    }

    protected static Transaction transaction(String id, String amount, TransactionType type) {
        return Transaction.builder().id(id).date(LocalDate.of(2026, 11, 27)).amount(amount).type(type).build();
    }

    protected static Transaction sale(String id, String amount) {
        return transaction(id, amount, TransactionType.VENTE);
    }
}
