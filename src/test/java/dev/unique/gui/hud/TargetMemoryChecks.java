package dev.unique.gui.hud;

public final class TargetMemoryChecks {
    public static void main(String[] args) {
        Object world = new Object(), otherWorld = new Object();
        var memory = new TargetMemory<String>(100);
        check(memory.current(world, 0) == null, "Empty tracker retained a target");
        memory.remember(world, "first", 10);
        check("first".equals(memory.current(world, 109)), "Target expired too soon");
        check(memory.current(world, 110) == null, "Target remained after timeout");
        memory.remember(world, "first", 200);
        memory.remember(world, "first", 290);
        check("first".equals(memory.current(world, 350)), "Observing again did not refresh timeout");
        memory.remember(world, "second", 360);
        check("second".equals(memory.current(world, 361)), "New target did not replace previous target");
        check(memory.current(otherWorld, 362) == null, "Target leaked across worlds");
        check(memory.current(world, 363) == null, "Old target returned after changing worlds");
        memory.remember(world, "first", 400);
        memory.clear();
        check(memory.current(world, 401) == null, "Disabling tracker retained a target");
        memory.remember(world, "first", 500);
        check(memory.current(null, 501) == null, "Disconnect retained a target");
        System.out.println("Target memory: 9 lifecycle checks passed");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
