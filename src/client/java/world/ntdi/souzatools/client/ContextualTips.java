package world.ntdi.souzatools.client;

import java.util.Set;

/** Vanilla gameplay advice; sources and trigger ranges are documented in docs/contextual-tips.md. */
final class ContextualTips {
    private static final Set<String> BADLANDS = Set.of("badlands", "eroded_badlands", "wooded_badlands");
    private static final Set<String> MOUNTAINS = Set.of("meadow", "cherry_grove", "grove", "snowy_slopes",
            "jagged_peaks", "frozen_peaks", "stony_peaks", "windswept_hills", "windswept_forest",
            "windswept_gravelly_hills");

    record Context(String dimension, String biome, int y, boolean inPowderSnow,
                   boolean leatherBoots, boolean holdingBed) { }

    static String select(Context context) {
        boolean nether = context.dimension().equals("minecraft:the_nether");
        boolean end = context.dimension().equals("minecraft:the_end");
        if (context.holdingBed() && (nether || end)) {
            return "Careful: using a bed here causes an explosion";
        }
        if (context.inPowderSnow() && !context.leatherBoots()) {
            return "Powder snow: leather boots prevent sinking";
        }
        if (nether) {
            if (context.y() >= 8 && context.y() <= 22) {
                return context.y() == 15 ? "Y=15: ideal for ancient debris mining"
                        : "Ancient debris: try mining at Y=15";
            }
            return "";
        }
        if (!context.dimension().equals("minecraft:overworld")) return "";

        String biome = context.biome().startsWith("minecraft:") ? context.biome().substring(10) : "";
        int y = context.y();
        // Biome survival advice takes priority over ore-elevation advice.
        if (biome.equals("deep_dark")) return "Deep dark: sneak; wool blocks vibrations";
        if ((biome.equals("grove") || biome.equals("snowy_slopes")) && !context.leatherBoots()) {
            return "Powder snow ahead? Wear leather boots";
        }
        if (BADLANDS.contains(biome) && y >= 32 && y <= 256) {
            return "Badlands: extra gold generates at Y=32–256";
        }
        if (MOUNTAINS.contains(biome) && y >= 160) {
            return "High mountains: look for iron and emeralds";
        }
        if (y >= -59 && y <= -54) return "Deep mining: diamonds and redstone; watch for lava";
        if (y >= -24 && y <= -8) return "Gold ore is most common around Y=-16";
        if (y >= -4 && y <= 4) return "Lapis lazuli is most common around Y=0";
        if (y >= 12 && y <= 20) return "Underground iron peaks around Y=16";
        return "";
    }
}
