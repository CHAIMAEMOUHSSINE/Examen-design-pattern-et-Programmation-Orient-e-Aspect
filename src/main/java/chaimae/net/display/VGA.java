package chaimae.net.display;

/** Contrat historique incompatible avec HDMI. */
@FunctionalInterface
public interface VGA {
    void show(String content);
}
