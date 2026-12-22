package dev.unique.gui.component;

/** One short vertical reveal, with a matching inverse transform for pointer coordinates. */
public final class MenuOpening {
    private final Transition reveal = new Transition(220_000_000L, 0);
    public float offset(boolean reducedMotion, long now) { return 6 * (1 - reveal.update(1,reducedMotion,now)); }
}
