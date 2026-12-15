package world.ntdi.souzatools.client;

/** Run via ./gradlew verifyClientLogic (also part of check/build). */
public final class ClientLogicChecks {
    private static int checks;

    public static void main(String[] args) {
        expect("ideal for ancient debris", "the_nether", "nether_wastes", 15);
        expect("try mining at Y=15", "the_nether", "nether_wastes", 8);
        expect("try mining at Y=15", "the_nether", "nether_wastes", 22);
        expect("", "the_nether", "nether_wastes", 7);
        expect("", "the_nether", "nether_wastes", 23);
        expect("diamonds and redstone", "overworld", "plains", -59);
        expect("diamonds and redstone", "overworld", "plains", -54);
        expect("", "overworld", "plains", -60);
        expect("", "overworld", "plains", -53);
        expect("Gold ore", "overworld", "plains", -16);
        expect("Lapis", "overworld", "plains", 0);
        expect("iron peaks", "overworld", "plains", 16);
        expect("", "overworld", "plains", 48);
        expect("", "overworld", "plains", 96);
        expect("extra gold", "overworld", "eroded_badlands", 48);
        expect("extra gold", "overworld", "wooded_badlands", 256);
        expect("", "overworld", "badlands", 257);
        expect("iron peaks", "overworld", "dripstone_caves", 16);
        expect("iron and emeralds", "overworld", "jagged_peaks", 200);
        expect("wool blocks vibrations", "overworld", "deep_dark", -59);
        expect("leather boots", "overworld", "snowy_slopes", 160);
        expect("", "overworld", "plains", 64);
        expect("", "the_end", "end_highlands", 48);
        check(new ContextualTips.Context("minecraft:overworld", "minecraft:snowy_slopes", 200,
                false, true, false), "iron and emeralds");
        check(new ContextualTips.Context("minecraft:the_nether", "minecraft:nether_wastes", 15,
                false, false, true), "explosion");
        check(new ContextualTips.Context("minecraft:the_end", "minecraft:the_end", 64,
                false, false, true), "explosion");
        check(new ContextualTips.Context("minecraft:overworld", "minecraft:plains", 64,
                true, false, false), "prevent sinking");
        check(new ContextualTips.Context("minecraft:overworld", "minecraft:plains", 64,
                true, true, false), "");
        check(new ContextualTips.Context("mod:overworld", "minecraft:plains", 16,
                false, false, false), "");
        check(new ContextualTips.Context("minecraft:overworld", "mod:badlands", 64,
                false, false, false), "");

        float[] yaw = {0, 45, 90, 135, 180, 225, 270, 315, 360, -45, -90, -180, -360, 22.49f, 22.5f, -22.51f};
        String[] expected = {"S", "SW", "W", "NW", "N", "NE", "E", "SE", "S", "SE", "E", "N", "S", "S", "SW", "SE"};
        for (int i = 0; i < yaw.length; i++) {
            if (!CoordinateHud.heading(yaw[i]).equals(expected[i])) throw new AssertionError("Heading: " + yaw[i]);
            checks++;
        }
        System.out.println("Passed " + checks + " contextual-tip and compass checks.");
    }

    private static void expect(String expected, String dimension, String biome, int y) {
        check(new ContextualTips.Context("minecraft:" + dimension, "minecraft:" + biome, y,
                false, false, false), expected);
    }

    private static void check(ContextualTips.Context context, String expected) {
        String actual = ContextualTips.select(context);
        if (expected.isEmpty() ? !actual.isEmpty() : !actual.contains(expected)) {
            throw new AssertionError(context + ": expected '" + expected + "', got '" + actual + "'");
        }
        checks++;
    }
}
