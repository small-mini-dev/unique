package dev.unique.gui.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Health follows one open U; only the retreating edge sheds short-lived square chips. */
final class TargetHealthAnimation {
    private static final float[][] CONTOUR = contour();
    private static final float[] LENGTHS = lengths();
    static final float LENGTH = LENGTHS[LENGTHS.length - 1];
    final List<Chip> chips = new ArrayList<>();
    private final Random random = new Random();
    private float shown, start, target, elapsed, debris;

    float shown() { return shown; }

    void reset(float value) {
        shown = start = target = clamp(value);
        elapsed = .45f;
        debris = 0;
        chips.clear();
    }

    void update(float value, double seconds, boolean motion) {
        value = clamp(value);
        if (!motion || !Double.isFinite(seconds) || seconds > 2) { reset(value); return; }
        if (value != target) {
            start = shown;
            target = value;
            elapsed = 0;
            debris = 0;
        }
        double remaining = Math.max(0, seconds);
        while (remaining > .000001) {
            float dt = (float)Math.min(remaining, 1.0 / 120);
            remaining -= dt;
            for (var chip : chips) chip.age += dt;
            chips.removeIf(chip -> chip.age >= chip.life);
            float before = shown;
            elapsed = Math.min(.45f, elapsed + dt);
            float t = elapsed / .45f;
            shown = elapsed >= .45f ? target : start + (target - start) * (1 - (float)Math.pow(1 - t, 3));
            float lost = (before - shown) * LENGTH;
            if (lost > 0) {
                float until = 1.6f - debris;
                while (until <= lost && chips.size() < 64) {
                    float fraction = before - until / LENGTH;
                    float[] p = point(fraction), a = point(fraction - .002f), b = point(fraction + .002f);
                    float dx = b[0] - a[0], dy = b[1] - a[1];
                    float length = Math.max(.001f, (float)Math.hypot(dx, dy));
                    float speed = 6 + random.nextFloat() * 10;
                    chips.add(new Chip(p[0], p[1], -dy / length * speed + random.nextFloat() * 6 - 3,
                        dx / length * speed - 3, 1.2f + random.nextFloat() * 1.4f,
                        .38f + random.nextFloat() * .32f, random.nextFloat() * 2 - 1, fraction <= .2f));
                    until += 1.6f;
                }
                debris = (debris + lost) % 1.6f;
            }
        }
    }

    static final class Chip {
        final float x, y, vx, vy, size, life, spin;
        final boolean low;
        float age;
        Chip(float x, float y, float vx, float vy, float size, float life, float spin, boolean low) {
            this.x=x; this.y=y; this.vx=vx; this.vy=vy; this.size=size; this.life=life; this.spin=spin; this.low=low;
        }
        float x() { return x + vx * age; }
        float y() { return y + vy * age + 35 * age * age; }
        float remaining() { return Math.max(0, 1 - age / life); }
    }

    /** Coordinates normalized to the renderer's 20-unit icon grid. */
    static float[][] stroke(float fraction) {
        if (fraction <= 0) return new float[0][];
        float distance = clamp(fraction) * LENGTH;
        var points = new ArrayList<Float>();
        for (int i = 0; i < CONTOUR.length && LENGTHS[i] < distance; i++) {
            points.add(CONTOUR[i][0] * 20 / 68); points.add(CONTOUR[i][1] * 20 / 68);
        }
        float[] end = point(fraction);
        points.add(end[0] * 20 / 68); points.add(end[1] * 20 / 68);
        float[] path = new float[points.size()];
        for (int i=0; i<path.length; i++) path[i] = points.get(i);
        return new float[][]{path};
    }

    static float[] point(float fraction) {
        float distance = clamp(fraction) * LENGTH;
        for (int i=1; i<LENGTHS.length; i++) if (distance <= LENGTHS[i]) {
            float t = (distance - LENGTHS[i-1]) / (LENGTHS[i] - LENGTHS[i-1]);
            return new float[]{CONTOUR[i-1][0] + (CONTOUR[i][0]-CONTOUR[i-1][0])*t,
                CONTOUR[i-1][1] + (CONTOUR[i][1]-CONTOUR[i-1][1])*t};
        }
        return new float[]{64,5};
    }

    private static float clamp(float value) { return Float.isFinite(value) ? Math.clamp(value,0,1) : 0; }
    private static float[][] contour() {
        var p = new ArrayList<float[]>();
        p.add(new float[]{4,5}); p.add(new float[]{4,44});
        for (int i=1;i<=20;i++) { float t=i/20f; p.add(new float[]{4+20*t*t,44+40*t-20*t*t}); }
        p.add(new float[]{44,64});
        for (int i=1;i<=20;i++) { float t=i/20f; p.add(new float[]{44+40*t-20*t*t,64-20*t*t}); }
        p.add(new float[]{64,5});
        return p.toArray(float[][]::new);
    }
    private static float[] lengths() {
        float[] lengths = new float[CONTOUR.length];
        for (int i=1;i<lengths.length;i++) lengths[i]=lengths[i-1]+(float)Math.hypot(
            CONTOUR[i][0]-CONTOUR[i-1][0],CONTOUR[i][1]-CONTOUR[i-1][1]);
        return lengths;
    }
}
