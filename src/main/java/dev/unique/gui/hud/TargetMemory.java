package dev.unique.gui.hud;

/** A recent target belongs to one world and expires unless observed again. */
final class TargetMemory<T> {
    private final long lifetime;
    private Object world;
    private T target;
    private long observed;

    TargetMemory(long lifetime) {
        if (lifetime <= 0) throw new IllegalArgumentException("Target lifetime must be positive");
        this.lifetime = lifetime;
    }

    void remember(Object world, T target, long now) {
        this.world = java.util.Objects.requireNonNull(world);
        this.target = java.util.Objects.requireNonNull(target);
        observed = now;
    }

    T current(Object world, long now) {
        return current(world, now, lifetime);
    }

    T current(Object world, long now, long customLifetime) {
        if (this.world != world || now - observed >= customLifetime) clear();
        return target;
    }

    void clear() {
        world = null;
        target = null;
        observed = 0;
    }
}
