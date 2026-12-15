package world.ntdi.souzatools.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;

/** Runs in an isolated flat world; screenshots also provide visual regression artifacts. */
public final class OreRenderingTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            var connection = world.getClientLevel();
            server.runCommand("gamemode creative @a");
            server.runCommand("fill -8 0 -8 8 0 8 stone");
            server.runCommand("tp @a 0.5 1 -3 0 0");
            server.runCommand("setblock -3 2 3 diamond_ore");
            server.runCommand("setblock -1 2 3 deepslate_diamond_ore");
            server.runCommand("setblock 1 2 3 ancient_debris");
            server.runCommand("setblock 3 2 3 emerald_ore");
            context.waitTick();
            connection.waitForChunksRender();
            context.waitTicks(20);
            Path exposed = context.takeScreenshot("ore-exposed");
            if (rainbowPixels(exposed) < 15) throw new AssertionError("Exposed ore has no rainbow outline: " + exposed);

            context.waitTicks(30);
            context.takeScreenshot("ore-animated");

            server.runCommand("fill -5 1 1 5 4 1 stone");
            context.waitTick();
            connection.waitForChunksRender();
            context.waitTicks(20);
            Path hidden = context.takeScreenshot("ore-behind-wall");
            if (rainbowPixels(hidden) != 0) throw new AssertionError("Rainbow leaked through the wall: " + hidden);

            server.runCommand("fill -5 1 1 5 4 1 air");
            server.runCommand("fill -5 1 2 5 4 4 stone");
            server.runCommand("setblock 1 2 3 ancient_debris");
            context.waitTick();
            connection.waitForChunksRender();
            context.waitTicks(20);
            Path buried = context.takeScreenshot("ore-fully-buried");
            if (rainbowPixels(buried) != 0) throw new AssertionError("Buried ore was highlighted: " + buried);
        }
    }

    private static int rainbowPixels(Path path) {
        try {
            var image = ImageIO.read(path.toFile());
            int count = 0;
            // The fixture contains no bright pink material. Skip the HUD and hotbar.
            for (int y = image.getHeight() / 5; y < image.getHeight() * 4 / 5; y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int color = image.getRGB(x, y);
                    int r = (color >>> 16) & 255;
                    int g = (color >>> 8) & 255;
                    int b = color & 255;
                    if (r > 200 && b > 150 && g < 140) count++;
                }
            }
            return count;
        } catch (IOException exception) {
            throw new AssertionError("Could not read rendering screenshot", exception);
        }
    }
}
