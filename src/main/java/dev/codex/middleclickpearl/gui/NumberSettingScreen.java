package dev.codex.middleclickpearl.gui;

import dev.codex.middleclickpearl.AuroraClient;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class NumberSettingScreen extends GlassScreen {
    private final Screen parent;
    private final double min, max;
    private final boolean integer;
    private final DoubleConsumer setter;
    private String draft, error = "";
    private StudioButton save;
    public NumberSettingScreen(Screen parent, String title, double value, double min, double max, boolean integer, DoubleConsumer setter) {
        super(Component.literal(title)); this.parent = parent; this.min = min; this.max = max; this.integer = integer; this.setter = setter;
        draft = Integer.toString((int)value);
    }
    @Override protected void init() {
        int w = Math.min(width - 32, 370), x = (width - w) / 2, y = height / 2;
        var field = new EditBox(font, x, y - 12, w, 26, title); field.setMaxLength(Double.isInfinite(max)?320:16); field.setValue(draft);
        field.setResponder(v -> { draft = v; validate(); }); addRenderableWidget(field); setInitialFocus(field);
        save = addRenderableWidget(new StudioButton(x, y + 34, (w - 8) / 2, 27, "保存", this::commit));
        addRenderableWidget(new StudioButton(x + (w + 8) / 2, y + 34, (w - 8) / 2, 27, "取消", this::onClose)); validate();
    }
    private Double value() {
        try { double n = Double.parseDouble(draft.trim()); return Double.isFinite(n) && n >= min && n <= max && (!integer || n == Math.rint(n)) ? n : null; }
        catch (NumberFormatException e) { return null; }
    }
    private void validate() { if (save != null) { save.active = value() != null; } error = value() == null ? "请输入范围内的" + (integer ? "整数" : "数值") : ""; }
    private void commit() { Double n = value(); if (n == null) { validate(); return; } setter.accept(n); if (AuroraClient.config.save()) { onClose(); } else { error = "保存失败"; } }
    @Override public boolean keyPressed(KeyEvent key) { if (key.key() == GLFW.GLFW_KEY_ENTER || key.key() == GLFW.GLFW_KEY_KP_ENTER) { commit(); return true; } return super.keyPressed(key); }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void render(GuiGraphics c, int mx, int my, float delta) {
        int glassWidth = Math.min(width - 8, 452); pane(c, (width - glassWidth) / 2, height / 2 - 104, glassWidth, 216);
        c.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFF8CFFEB);
        c.drawCenteredString(font, Double.isInfinite(max) ? "输入正整数 · 不设上限 · Esc 取消" : "范围 " + Integer.toString((int)min) + " – " + Integer.toString((int)max) + " · Esc 取消", width / 2, height / 2 - 34, 0xFFD2E0F3);
        c.drawCenteredString(font, error, width / 2, height / 2 + 19, 0xFFFF8D94);
        super.render(c, mx, my, delta);
    }
}
