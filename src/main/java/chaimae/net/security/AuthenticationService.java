package chaimae.net.security;

import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Inscription reservee au bootstrap de confiance ; comptes locaux en memoire. */
public final class AuthenticationService {
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private record Account(User user, byte[] salt, byte[] hash) { }
    private final Map<String, Account> accounts = new HashMap<>();
    private final SecureRandom random = new SecureRandom();

    public synchronized void register(String username, char[] password, Set<String> roles) {
        String name = Objects.requireNonNull(username).strip();
        Objects.requireNonNull(password);
        if (name.isEmpty() || password.length < 8 || accounts.containsKey(name)) {
            throw new IllegalArgumentException("Identifiant unique et mot de passe d'au moins 8 caracteres requis.");
        }
        User user = new User(name, roles);
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        accounts.put(name, new Account(user, salt, derive(password, salt)));
    }

    public User authenticate(String username, char[] password) {
        SecurityContext.logout();
        Objects.requireNonNull(password);
        Account account;
        synchronized (this) { account = accounts.get(username == null ? null : username.strip()); }
        byte[] candidate = derive(password, account == null ? new byte[SALT_BYTES] : account.salt());
        try {
            if (account == null || !MessageDigest.isEqual(account.hash(), candidate)) {
                throw new SecurityException("Identifiants incorrects.");
            }
            SecurityContext.login(account.user());
            return account.user();
        } finally {
            Arrays.fill(candidate, (byte) 0);
        }
    }

    private static byte[] derive(char[] password, byte[] salt) {
        var specification = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(specification).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("PBKDF2 indisponible.", error);
        } finally {
            specification.clearPassword();
        }
    }
}
