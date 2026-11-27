package chaimae.net.cache;

/** Les mutations et lectures mises en cache utilisent le moniteur de l'objet. */
public interface Versioned {
    long version();
}
