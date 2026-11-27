package chaimae.net.display;

import java.util.Objects;

public final class VgaHdmiAdapter implements HDMI {
    private final VGA legacy;
    public VgaHdmiAdapter(VGA legacy) { this.legacy = Objects.requireNonNull(legacy); }
    @Override public void display(String content) { legacy.show(content); }
}
