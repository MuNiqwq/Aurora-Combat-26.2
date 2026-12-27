package dev.codex.middleclickpearl.gui;

import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.announcement.AnnouncementPainter;
import dev.codex.middleclickpearl.announcement.AnnouncementStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class AnnouncementLayoutScreen extends GlassScreen {
    private final Screen parent;
    private boolean dragging;
    private double offsetX, offsetY;

    public AnnouncementLayoutScreen(Screen parent) { super(Component.literal("播报位置编辑")); this.parent = parent; }
    private AnnouncementPainter.Bounds bounds() {
        var config = AuroraClient.config;
        return AnnouncementPainter.bounds(width, height, config.announcementX, config.announcementY, config.announcementScale);
    }

    @Override protected void init() {
        int w = Math.min(132, (width - 32) / 3), x = (width - w * 3 - 12) / 2;
        addRenderableWidget(new StudioButton(x, height - 38, w, 25, "居中 / 默认大小", () -> {
            AuroraClient.config.announcementX = .5; AuroraClient.config.announcementY = .3;
            AuroraClient.config.announcementScale = 1; AuroraClient.config.save();
        }));
        addRenderableWidget(new StudioButton(x + w + 6, height - 38, w, 25, "切换框体风格", () -> {
            var styles = AnnouncementStyle.values();
            AuroraClient.config.announcementStyle = styles[(AuroraClient.config.announcementStyle().ordinal() + 1) % styles.length].name();
            AuroraClient.config.save();
        }));
        addRenderableWidget(new StudioButton(x + 2 * (w + 6), height - 38, w, 25, "保存并返回", this::onClose));
    }

    @Override public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) { return true; }
        var b = bounds();
        if (click.button() == 0 && b.contains(click.x(), click.y())) {
            dragging = true; offsetX = click.x() - b.centerX(); offsetY = click.y() - b.centerY(); return true;
        }
        return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (dragging && click.button() == 0) {
            var config = AuroraClient.config;
            var b = AnnouncementPainter.bounds(width, height, (click.x() - offsetX) / width,
                    (click.y() - offsetY) / height, config.announcementScale);
            config.announcementX = b.centerX() / width; config.announcementY = b.centerY() / height;
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }
    @Override public boolean mouseReleased(MouseButtonEvent click) {
        if (dragging && click.button() == 0) { dragging = false; AuroraClient.config.save(); return true; }
        return super.mouseReleased(click);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        var config = AuroraClient.config;
        config.announcementScale = Math.max(.55, Math.min(2, config.announcementScale + vertical * .05));
        config.save(); return true;
    }
    @Override public void removed() { super.removed(); dragging = false; AuroraClient.config.save(); }
    @Override public void onClose() { dragging = false; AuroraClient.config.save(); minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractRenderState(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, minecraft.level == null ? 0xFB0B1220 : 0x78070E16);
        for (int x = 0; x < width; x += 24) { c.fill(x, 0, x + 1, height, 0x0E9AB3CE); }
        for (int y = 0; y < height; y += 24) { c.fill(0, y, width, y + 1, 0x0E9AB3CE); }
        c.fill(width / 2, 42, width / 2 + 1, height - 46, 0x446CE0E3);
        c.centeredText(font, "拖动播报框调整位置 · 滚轮调整大小 · Esc 保存返回", width / 2, 15, 0xFFE7ECFA);
        var b = bounds(); var config = AuroraClient.config;
        c.renderOutline((int) b.left() - 3, (int) b.top() - 3,
                (int) (AnnouncementPainter.WIDTH * b.scale()) + 6, (int) (AnnouncementPainter.HEIGHT * b.scale()) + 6,
                dragging || b.contains(mouseX, mouseY) ? 0xFFB5FFF5 : 0x8884C7D7);
        AnnouncementPainter.draw(c, font, config.announcementStyle(), b.centerX(), b.centerY(), b.scale(),
                "训练目标", 2, 8, 30, false);
        c.centeredText(font, config.announcementStyle().title + "  ·  大小 "
                + Math.round(config.announcementScale * 100) + "%  ·  X " + Math.round(config.announcementX * 100)
                + "%  Y " + Math.round(config.announcementY * 100) + "%", width / 2, height - 56, 0xFFA2B8CF);
        super.extractRenderState(c, mouseX, mouseY, delta);
    }
}
