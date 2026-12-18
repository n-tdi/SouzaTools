# SouzaTools

Minimal client-side coordinate HUD for **Minecraft 26.2 / Fabric**, using Minecraft's default font.

The top-left overlay shows `X: 123  Y: 15  Z: -456 (NW)` on a translucent black bar. Coordinates are block coordinates (negative values floor correctly), and heading follows the player's facing direction in eight compass directions.

- A second bar shows biome, elevation, and survival advice: ore mining levels, badlands gold, dripstone copper, deep-dark vibrations, powder snow, and explosive beds. It collapses completely when no tip applies. See [all triggers and research sources](docs/contextual-tips.md).
- Both bars hide with the F3 debug overlay or F1 HUD toggle.
- Run `/souzatools afk` to toggle automatic sleep. At night in the Overworld, stay within normal interaction reach of an unobstructed, unoccupied bed. The mode turns off when you disconnect.
- Press **K** to open the positioning screen, then left-drag either bar. Right-click to reset to the top left; **Esc** closes the editor. The key is rebindable under **Options → Controls → Key Binds → SouzaTools**.
- Positions save on mouse release and editor close to `config/souzatools-hud.properties`. They are clamped to the current screen size so GUI-scale and window changes cannot leave the HUD offscreen. The editor shows a sample tip when none applies.
- Visible ancient debris, diamond ore, and emerald ore (including deepslate variants) get an animated rainbow outline within 48 blocks. Visibility checks and normal depth testing prevent outlines through walls. Buried ore is excluded; outlines hide with F1/F3.

Install Fabric Loader 0.19.3 or newer and Fabric API for Minecraft 26.2, then put `souzatools-1.1.2.jar` in your client `mods` folder. No server installation is needed.

Build with Java 25 or newer using `./gradlew build`; the mod jar is in `build/libs` (use the jar without `-sources`). Use `./gradlew runClient` for a development client.

The build includes 46 tip/compass checks. Run the separate graphical occlusion test with `./gradlew runClientGameTest -PclientGameTests`; it creates its own test world under `build/run/clientGameTest`.

Rendering uses Fabric's HUD API and Minecraft's GUI render pipeline, which handles OpenGL rendering and the optional Vulkan backend. Raw OpenGL calls are [unsupported in Minecraft 26.2](https://docs.fabricmc.net/develop/rendering/basic-concepts). The Nether tip refers to [mining with your feet at Y=15](https://minecraft.wiki/w/Tutorial%3AAncient_Debris), rather than promising ore at any particular position. Tips assume vanilla world generation.

Manual in-game checks: walk across zero into negative coordinates; turn through all eight headings; toggle F3 and F1; enter/leave the Nether mining band and the Overworld underground; drag to each edge; change GUI scale; restart and confirm the saved position. Check the editor at a location without a tip as well.
