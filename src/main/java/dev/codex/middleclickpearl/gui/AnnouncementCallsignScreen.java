package dev.codex.middleclickpearl.gui;

import dev.codex.middleclickpearl.AuroraClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AnnouncementCallsignScreen extends GlassScreen {
    private final Screen parent;
    private EditBox name;
    private String draft;
    public AnnouncementCallsignScreen(Screen parent) { super(Component.literal("动态名号文字")); this.parent = parent; draft = AuroraClient.config.announcementCallsign; }
    @Override protected void init() {
        int w = Math.min(width - 40, 360), x = (width - w) / 2, y = height / 2;
        name = new EditBox(font, x, y - 10, w, 26, Component.literal("名号"));
        name.setMaxLength(16); name.setValue(draft); name.setResponder(value -> draft = value); addRenderableWidget(name); setInitialFocus(name);
        addRenderableWidget(new StudioButton(x, y + 33, w, 27, "保存并返回", this::onClose));
    }
    @Override public void onClose() { AuroraClient.config.announcementCallsign = draft; AuroraClient.config.save(); minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractRenderState(GuiGraphicsExtractor c, int x, int y, float delta) {
        int glassWidth = Math.min(width - 8, 452); pane(c, (width - glassWidth) / 2, height / 2 - 104, glassWidth, 216);
        c.drawCenteredString(font, "自定义动态名号 · 最多 16 字符", width / 2, height / 2 - 48, 0xFFFFD882);
        c.drawCenteredString(font, "用于新增的 8 种动态名号播报框", width / 2, height / 2 - 28, 0xFFD2E0F3);
        super.extractRenderState(c, x, y, delta);
    }
}
