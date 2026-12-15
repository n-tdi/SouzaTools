# Contextual tips

Tips assume vanilla Java 26.2 world generation. The trigger bands below are UI choices: they put advice near relevant locations, not predictions that an ore exists nearby. One tip is shown at a time; outside these contexts the second bar collapses. Equipment/hazard tips take priority, followed by biome tips, then height tips.

| Context | Advice | Source |
| --- | --- | --- |
| Holding a bed in the Nether or End | Using it causes an explosion | [Nether beds, Mojang](https://www.minecraft.net/en-us/article/how-to-find-ancient-debris), [The End, Minecraft Wiki](https://minecraft.wiki/w/End) |
| Inside powder snow without leather boots; or in groves/snowy slopes without them | Wear leather boots to prevent sinking | [Leather boots, Minecraft Wiki](https://minecraft.wiki/w/Leather_Boots) |
| Nether, Y=8–22 | Mine ancient debris with feet at Y=15; special wording at exactly 15 | [Ancient-debris mining, Minecraft Wiki](https://minecraft.wiki/w/Tutorial%3AAncient_Debris) |
| Deep dark | Sneak and use wool to block vibrations | [Exploring the deep dark, Minecraft Wiki](https://minecraft.wiki/w/Tutorial%3AExploring_the_deep_dark_and_ancient_city) |
| Badlands variants, Y=32–256 | Extra gold generation | [Ore distribution, Minecraft Wiki](https://minecraft.wiki/w/Ore) |
| Dripstone caves, Y=-16–112 | Larger copper deposits | [Copper ore, Minecraft Wiki](https://minecraft.wiki/w/Copper_ore) |
| Mountain biomes, Y≥160 | Look for iron and emeralds | [Ore distribution, Minecraft Wiki](https://minecraft.wiki/w/Ore) |
| Overworld, Y=-59–-54 | Deep diamond/redstone mining; watch for lava | [Ore distribution, Minecraft Wiki](https://minecraft.wiki/w/Ore) |
| Overworld, Y=-24–-8 | Gold is most common around -16 | [Mojang's ore distribution notes](https://feedback.minecraft.net/hc/en-us/articles/4415128577293-Minecraft-Java-Edition-1-18) |
| Overworld, Y=-4–4 | Lapis is most common around 0 | [Mojang's ore distribution notes](https://feedback.minecraft.net/hc/en-us/articles/4415128577293-Minecraft-Java-Edition-1-18) |
| Overworld, Y=12–20 | Underground iron peaks around 16 | [Mojang's ore distribution notes](https://feedback.minecraft.net/hc/en-us/articles/4415128577293-Minecraft-Java-Edition-1-18) |
| Overworld, Y=40–56 | Copper peaks around 48 | [Copper ore, Minecraft Wiki](https://minecraft.wiki/w/Copper_ore) |
| Overworld, Y=96–136 | High ground is useful for coal | [Mojang's ore distribution notes](https://feedback.minecraft.net/hc/en-us/articles/4415128577293-Minecraft-Java-Edition-1-18) |
| Other Overworld locations below 0 | Deepslate takes longer to mine than stone | Existing tip |

No biome is inferred from terrain or ores. The actual biome at the player's feet is used. Modded dimensions do not receive vanilla ore-elevation advice.

# Ore outlines

Ancient debris, diamond ore, deepslate diamond ore, emerald ore, and deepslate emerald ore receive a thin rainbow border on visible faces. The gradient travels around each face over six seconds. The fill and original texture are unchanged.

Only loaded blocks within 12 blocks of the camera are considered. The candidate scan refreshes every 10 ticks and is capped at the nearest 128 exposed ores. Each frame revalidates block type, distance, exposed faces, camera-facing direction, view frustum, and line of sight to each face center. Fully enclosed blocks are excluded. Face-center visibility is deliberately conservative: a small sliver of a face may remain unhighlighted until its center is visible.

The actual lines use Minecraft's normal depth-tested line pipeline and main render target. There is no glowing-entity pass, depth-test bypass, or view-offset transform. Per-pixel depth testing hides occluded edge segments even on a partially visible face. Outlines hide with F1/F3. Removed blocks stop highlighting immediately; newly exposed ores can take up to half a second at 20 TPS to appear.

# Verification

- `./gradlew build` runs the dependency-free tip/compass checks and builds the mod.
- `./gradlew runClientGameTest -PclientGameTests` runs the opt-in graphical test in `build/run/clientGameTest`, separately from normal development saves. It captures exposed and animated ores, a blocking stone wall, and fully buried ore. Bright rainbow pixels must appear for exposed ores and be absent behind the wall and when buried.
- Screenshots are saved by Fabric's client game-test runner for visual review. These tests exercise vanilla rendering; shader packs and third-party rendering mods are not covered.
