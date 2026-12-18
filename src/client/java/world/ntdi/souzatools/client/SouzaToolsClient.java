package world.ntdi.souzatools.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import world.ntdi.souzatools.SouzaTools;

public class SouzaToolsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		OreHighlights.register();
		AfkSleep.register();
		CoordinateHud hud = new CoordinateHud(HudPosition.load());
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
				SouzaTools.id("coordinates"), (graphics, delta) -> hud.render(graphics, false));
		KeyMapping reposition = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.souzatools.reposition", GLFW.GLFW_KEY_K,
				KeyMapping.Category.register(SouzaTools.id("controls"))));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (reposition.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.gui.setScreen(new HudPositionScreen(hud));
				}
			}
		});
	}
}
