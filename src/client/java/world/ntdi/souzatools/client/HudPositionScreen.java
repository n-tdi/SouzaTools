package world.ntdi.souzatools.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

final class HudPositionScreen extends Screen {
    private final CoordinateHud hud;
    private boolean dragging;
    private double offsetX;
    private double offsetY;

    HudPositionScreen(CoordinateHud hud) {
        super(Component.literal("Position coordinate HUD"));
        this.hud = hud;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(tipsLabel(), button -> {
            hud.position.tipsEnabled = !hud.position.tipsEnabled;
            hud.position.save();
            button.setMessage(tipsLabel());
        }).bounds((width - 100) / 2, height - 26, 100, 20).build());
    }

    private Component tipsLabel() {
        return Component.literal(hud.position.tipsEnabled ? "Tips: On" : "Tips: Off");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        hud.render(graphics, true);
        graphics.centeredText(font, "Drag HUD to move • Right-click to reset • Esc to save", width / 2, height - 40, 0xFFFFFFFF);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Keep the world visible without menu dimming or blur.
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            hud.position.x = 4;
            hud.position.y = 4;
            hud.position.save();
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) return true;
        var bounds = hud.bounds(width, height, true);
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && bounds.contains(event.x(), event.y())
                && !minecraft.getDebugOverlay().showDebugScreen() && !minecraft.gui.hud.isHidden()) {
            dragging = true;
            offsetX = event.x() - bounds.x();
            offsetY = event.y() - bounds.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (!dragging || event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;
        var bounds = hud.bounds(width, height, true);
        hud.position.x = Math.clamp((int) Math.round(event.x() - offsetX), 0, Math.max(0, width - bounds.width()));
        hud.position.y = Math.clamp((int) Math.round(event.y() - offsetY), 0, Math.max(0, height - bounds.height()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = false;
            hud.position.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        hud.position.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
