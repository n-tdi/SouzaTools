package world.ntdi.souzatools.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

final class CoordinateHud {
    private static final String[] HEADINGS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private static final int PADDING = 2;
    private static final int GAP = 1;
    final HudPosition position;

    CoordinateHud(HudPosition position) {
        this.position = position;
    }

    static String heading(float yaw) {
        return HEADINGS[Math.floorMod((int) Math.floor((yaw % 360 + 22.5) / 45), 8)];
    }

    private String coordinates() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "0, 64, 0 (N)";
        var block = player.blockPosition();
        return block.getX() + ", " + block.getY() + ", " + block.getZ()
                + " (" + heading(player.getYRot()) + ")";
    }

    private String tip(boolean editing) {
        if (!position.tipsEnabled) return "";
        var client = Minecraft.getInstance();
        if (client.player != null && client.level != null) {
            var player = client.player;
            var biome = client.level.getBiome(player.blockPosition()).unwrapKey()
                    .map(key -> key.identifier().toString()).orElse("");
            String tip = ContextualTips.select(new ContextualTips.Context(
                    client.level.dimension().identifier().toString(), biome, player.blockPosition().getY(),
                    player.isInPowderSnow, player.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS),
                    player.getMainHandItem().is(ItemTags.BEDS) || player.getOffhandItem().is(ItemTags.BEDS)));
            if (!tip.isEmpty()) return tip;
        }
        return editing ? "Contextual tips appear here" : "";
    }

    record Bounds(int x, int y, int width, int height) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    Bounds bounds(int screenWidth, int screenHeight, boolean editing) {
        var font = Minecraft.getInstance().font;
        int width = Math.min(screenWidth, Math.max(font.width(coordinates()), font.width(tip(editing))) + PADDING * 2);
        int height = (font.lineHeight + PADDING * 2) * (tip(editing).isEmpty() ? 1 : 2)
                + (tip(editing).isEmpty() ? 0 : GAP);
        return new Bounds(Math.clamp(position.x, 0, Math.max(0, screenWidth - width)),
                Math.clamp(position.y, 0, Math.max(0, screenHeight - height)), width, height);
    }

    void render(GuiGraphicsExtractor graphics, boolean editing) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.getDebugOverlay().showDebugScreen()
                || client.gui.hud.isHidden()) return;
        if (!editing && client.gui.screen() instanceof HudPositionScreen) return;
        Bounds bounds = bounds(graphics.guiWidth(), graphics.guiHeight(), editing);
        int rowHeight = client.font.lineHeight + PADDING * 2;
        drawBar(graphics, coordinates(), bounds.x(), bounds.y(), rowHeight, 0xFFFFFFFF);
        String tip = tip(editing);
        if (!tip.isEmpty()) {
            drawBar(graphics, tip, bounds.x(), bounds.y() + rowHeight + GAP, rowHeight, 0xFFFFD479);
        }
    }

    private void drawBar(GuiGraphicsExtractor graphics, String text, int x, int y, int height, int color) {
        var font = Minecraft.getInstance().font;
        String fitted = font.plainSubstrByWidth(text, Math.max(0, graphics.guiWidth() - x - PADDING * 2));
        graphics.fill(x, y, Math.min(graphics.guiWidth(), x + font.width(fitted) + PADDING * 2), y + height, 0x80000000);
        graphics.text(font, fitted, x + PADDING, y + PADDING, color, false);
    }
}
