package chaimae.net.display;

import java.io.PrintStream;
import java.util.Objects;

public final class HdmiScreen implements HDMI {
    private final PrintStream output;
    public HdmiScreen() { this(System.out); }
    public HdmiScreen(PrintStream output) { this.output = Objects.requireNonNull(output); }
    @Override public void display(String content) { output.println("[HDMI] " + content); }
}
