package chaimae.net.security;

import java.util.Objects;
import java.util.Set;

public record User(String username, Set<String> roles) {
    public User {
        Objects.requireNonNull(username);
        if (username.isBlank()) { throw new IllegalArgumentException("Identifiant vide."); }
        roles = Set.copyOf(Objects.requireNonNull(roles));
        if (roles.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Role vide.");
        }
    }
}
