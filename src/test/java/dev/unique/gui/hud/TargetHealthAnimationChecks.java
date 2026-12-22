package dev.unique.gui.hud;

public final class TargetHealthAnimationChecks {
    public static void main(String[] args) {
        var animation = new TargetHealthAnimation();
        animation.reset(1);
        animation.update(.4f, .08, true);
        check(animation.shown() > .4f && animation.shown() < 1, "Damage jumped to its final value");
        check(!animation.chips.isEmpty(), "Retreating health did not crumble");
        for (var chip : animation.chips) {
            check(chip.x >= 4 && chip.x <= 64 && chip.y >= 5 && chip.y <= 64, "Chip did not originate on the U");
            float[] edge = TargetHealthAnimation.point(.99f);
            check(edge[0] == 64, "Wrong contour endpoint");
            check(chip.life < 1 && chip.y() >= chip.y - 3, "Unbounded debris motion");
        }
        float before = animation.shown();
        animation.update(.1f, 0, true);
        check(animation.shown() == before, "Consecutive damage caused a jump");
        for (int i=0;i<60;i++) {
            animation.update(.1f, 1.0/60, true);
            check(animation.shown() <= before, "Damage increased the shown HP");
            check(animation.chips.size() <= 64, "Unbounded particle count");
            before = animation.shown();
        }
        check(Math.abs(animation.shown()-.1f)<.00001f, "Damage never settled");
        animation.update(.1f, 1, true);
        check(animation.chips.isEmpty(), "Particles did not expire");
        animation.update(.8f, .1, true);
        check(animation.shown() > .1f && animation.shown() < .8f && animation.chips.isEmpty(), "Healing emitted damage debris");
        animation.update(.2f, .1, false);
        check(animation.shown() == .2f && animation.chips.isEmpty(), "Reduced motion retained animation");
        animation.update(0, .1, true);
        animation.reset(.9f);
        check(animation.shown() == .9f && animation.chips.isEmpty(), "New target inherited damage");
        animation.update(.1f, 5, true);
        check(animation.shown() == .1f && animation.chips.isEmpty(), "Resume created stale debris");
        var slow = new TargetHealthAnimation(); var fast = new TargetHealthAnimation();
        slow.reset(1); fast.reset(1);
        for(int i=0;i<6;i++) slow.update(0,.05,true);
        for(int i=0;i<36;i++) fast.update(0,1.0/120,true);
        check(Math.abs(slow.shown()-fast.shown()) < .00001f, "Animation depends on frame rate");
        check(slow.chips.size() == fast.chips.size(), "Emission density depends on frame rate");
        check(TargetHealthAnimation.stroke(0).length == 0, "Zero HP retained a colored line");
        System.out.println("Target health: damage, interruptions, origin, healing, expiry, motion and frame-rate checks passed");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
