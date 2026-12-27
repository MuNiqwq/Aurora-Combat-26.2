package dev.codex.middleclickpearl.gui;

import static dev.codex.middleclickpearl.gui.StudioTheme.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

final class StudioButton extends AbstractWidget {
    private final Runnable action;
    BooleanSupplier selected = () -> false;
    int accent = CYAN;
    BooleanSupplier switchValue;

    StudioButton(int x, int y, int width, int height, String title, Runnable action) {
        super(x, y, width, height, Component.literal(title)); this.action = action;
    }

    @Override public void onClick(MouseButtonEvent click, boolean doubled) { action.run(); }
    @Override public boolean keyPressed(KeyEvent input) {
        if (active && isFocused() && (input.key() == GLFW.GLFW_KEY_ENTER
                || input.key() == GLFW.GLFW_KEY_KP_ENTER || input.key() == GLFW.GLFW_KEY_SPACE)) {
            playDownSound(Minecraft.getInstance().getSoundManager()); action.run(); return true;
        }
        return false;
    }
    @Override protected void updateWidgetNarration(NarrationElementOutput builder) { defaultButtonNarrationText(builder); }
    @Override protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        boolean chosen = selected.getAsBoolean(), hover = isMouseOver(mouseX, mouseY) || isFocused();
        surface(context, getX(), getY(), getWidth(), getHeight(), !active ? BASE : isFocused() || chosen ? SELECT : hover ? HOVER : TILE);
        var font = Minecraft.getInstance().font;
        if (switchValue != null) {
            context.drawString(font, fit(font, getMessage().getString(), getWidth() - 42), getX() + 10,
                    getY() + (getHeight() - 8) / 2, TEXT, false);
            toggleTrack(context, getX() + getWidth() - 30, getY() + getHeight() / 2 - 5, switchValue.getAsBoolean());
            return;
        }
        String title = fit(font, getMessage().getString(), getWidth() - 12);
        int left = getWidth() <= 130 ? (getWidth() - font.width(title)) / 2 : 9;
        context.drawString(font, title, getX() + left, getY() + (getHeight() - 8) / 2, !active ? MUTED : chosen ? accent : TEXT, false);
    }
}
