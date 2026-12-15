package world.ntdi.souzatools.client;

import net.fabricmc.loader.api.FabricLoader;
import world.ntdi.souzatools.SouzaTools;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Coordinates are GUI pixels, independent of framebuffer resolution. */
final class HudPosition {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("souzatools-hud.properties");
    int x = 4;
    int y = 4;
    boolean tipsEnabled = true;

    static HudPosition load() {
        HudPosition position = new HudPosition();
        if (!Files.exists(FILE)) return position;
        try (var reader = Files.newBufferedReader(FILE)) {
            Properties properties = new Properties();
            properties.load(reader);
            int x = Integer.parseInt(properties.getProperty("x", "4"));
            int y = Integer.parseInt(properties.getProperty("y", "4"));
            position.x = Math.max(0, x);
            position.y = Math.max(0, y);
            position.tipsEnabled = !"false".equalsIgnoreCase(properties.getProperty("tipsEnabled"));
        } catch (IOException | IllegalArgumentException exception) {
            SouzaTools.LOGGER.warn("Could not load HUD position; using top left", exception);
        }
        return position;
    }

    void save() {
        Path temporary = null;
        try {
            Files.createDirectories(FILE.getParent());
            temporary = Files.createTempFile(FILE.getParent(), "souzatools-hud-", ".tmp");
            Properties properties = new Properties();
            properties.setProperty("x", Integer.toString(x));
            properties.setProperty("y", Integer.toString(y));
            properties.setProperty("tipsEnabled", Boolean.toString(tipsEnabled));
            try (var writer = Files.newBufferedWriter(temporary)) {
                properties.store(writer, "SouzaTools HUD position (GUI pixels)");
            }
            try {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            SouzaTools.LOGGER.warn("Could not save HUD position", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException exception) {
                    SouzaTools.LOGGER.warn("Could not remove temporary HUD config", exception);
                }
            }
        }
    }
}
