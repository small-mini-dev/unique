package dev.unique.gui.component;

import dev.unique.gui.overlay.OverlayLayout.Box;

/** Activation belongs to one press/release pair and its original, unanimated bounds. */
public final class PointerCapture<T> {
    private T value;
    private Box bounds;
    private int button;

    public void press(T value, Box bounds, int button) { this.value=value; this.bounds=bounds; this.button=button; }
    public boolean holds(T candidate) { return value == candidate; }
    public boolean active() { return value != null; }
    public void cancel() { value=null; bounds=null; }
    public T release(double x, double y, int button) {
        if (value == null || this.button != button) return null;
        T activated = bounds.contains(x,y) ? value : null;
        cancel();
        return activated;
    }
}
