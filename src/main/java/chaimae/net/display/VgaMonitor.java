package chaimae.net.display;

import java.io.PrintStream;
import java.util.Objects;

public final class VgaMonitor implements VGA {
    private final PrintStream output;
    public VgaMonitor() { this(System.out); }
    public VgaMonitor(PrintStream output) { this.output = Objects.requireNonNull(output); }
    @Override public void show(String content) { output.println("[VGA] " + content); }
}
