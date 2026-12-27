package dev.codex.middleclickpearl.gui;

import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.announcement.AnnouncementSounds;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AnnouncementSoundScreen extends GlassScreen {
    private final Screen parent;
    private EditBox search;
    private List<AnnouncementSounds.Clip> filtered = List.of();
    private int px, py, pw, ph, page, rows;
    private String query = "", status = "单选固定播放；多选模式点击名称勾选，跨页与搜索保留选择。";

    public AnnouncementSoundScreen(Screen parent) { super(Component.literal("击杀播报音效库")); this.parent = parent; }

    @Override protected void init() {
        pw = Math.min(width - 20, 710); ph = Math.min(height - 20, 420);
        px = (width - pw) / 2; py = (height - ph) / 2;
        rows = Math.max(1, (ph - 204) / 28);
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        filtered = AnnouncementSounds.all().stream().filter(clip ->
                (clip.title() + " " + clip.source()).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
        page = Math.max(0, Math.min(page, pages() - 1));
        int gap = 6, w = (pw - 44) / 3;
        StudioButton single = addRenderableWidget(new StudioButton(px + 16, py + 42, w, 26, "单选固定", () -> {
            if ("pool".equals(AuroraClient.config.announcementSound) || "random".equals(AuroraClient.config.announcementSound)) {
                var selected = AuroraClient.config.selectedAnnouncementSounds();
                select(selected.isEmpty() ? "default" : selected.getFirst().id());
            }
        }));
        single.selected = () -> !poolMode() && !"random".equals(AuroraClient.config.announcementSound);
        StudioButton multiple = addRenderableWidget(new StudioButton(px + 16 + w + gap, py + 42, w, 26,
                "多选随机 · 已选 " + AuroraClient.config.selectedAnnouncementSounds().size(), () -> select("pool")));
        multiple.selected = this::poolMode;
        StudioButton random = addRenderableWidget(new StudioButton(px + 16 + 2 * (w + gap), py + 42, w, 26,
                "随机 · 全部 " + AnnouncementSounds.all().size() + " 个", () -> select("random")));
        random.selected = () -> "random".equals(AuroraClient.config.announcementSound);
        int controlWidth = (pw - 50) / 4;
        addRenderableWidget(new StudioButton(px + 16, py + 76, controlWidth, 24, "全选随机池", () -> {
            AuroraClient.config.announcementSoundPool = new java.util.ArrayList<>(AnnouncementSounds.all().stream().map(AnnouncementSounds.Clip::id).toList());
            select("pool");
        }));
        addRenderableWidget(new StudioButton(px + 16 + controlWidth + gap, py + 76, controlWidth, 24, "清空随机池", () -> {
            AuroraClient.config.announcementSoundPool.clear(); select("pool");
        }));
        addRenderableWidget(new StudioButton(px + 16 + 2 * (controlWidth + gap), py + 76, controlWidth, 24, "试听当前选择", () -> {
            var clip = AuroraClient.ANNOUNCEMENTS.chooseClip(AuroraClient.config.announcementSound);
            audition(clip);
        }));
        addRenderableWidget(new StudioButton(px + 16 + 3 * (controlWidth + gap), py + 76, controlWidth, 24, "停止试听", () -> {
            AuroraClient.ANNOUNCEMENTS.stopPreview(minecraft); status = "已停止试听";
        }));
        search = new EditBox(font, px + 16, py + 110, pw - 32, 23, Component.literal("搜索音效"));
        search.setMaxLength(120); search.setValue(query); search.setHint(Component.literal("搜索游戏、武器或音效名称…"));
        search.setResponder(text -> {
            if (!query.equals(text)) { query = text; page = 0; rebuild(); setFocused(search); search.setFocused(true); }
        });
        addRenderableWidget(search);
        int selectWidth = pw - 109;
        for (int i = 0; i < rows; i++) {
            int at = page * rows + i;
            if (at >= filtered.size()) { break; }
            var clip = filtered.get(at);
            int y = py + 145 + i * 28;
            boolean checked = AuroraClient.config.announcementSoundPool.contains(clip.id());
            String title = (poolMode() ? checked ? "✓ " : "＋ " : "") + clip.title();
            StudioButton choice = addRenderableWidget(new StudioButton(px + 16, y, selectWidth, 24, title, () -> {
                if (poolMode()) {
                    if (AuroraClient.config.announcementSoundPool.contains(clip.id())) { AuroraClient.config.announcementSoundPool.remove(clip.id()); }
                    else { AuroraClient.config.announcementSoundPool.add(clip.id()); }
                    select("pool");
                } else { select(clip.id()); }
            }));
            choice.selected = () -> poolMode() ? AuroraClient.config.announcementSoundPool.contains(clip.id()) : clip.id().equals(AuroraClient.config.announcementSound)
                    || "default".equals(AuroraClient.config.announcementSound) && clip.equals(AnnouncementSounds.defaultClip());
            addRenderableWidget(new StudioButton(px + 22 + selectWidth, y, 71, 24,
                    String.format(Locale.ROOT, "试听 %.1fs", clip.duration()), () -> audition(clip)));
        }
        StudioButton prev = addRenderableWidget(new StudioButton(px + 16, py + ph - 52, 57, 24, "← 上页", () -> { page--; rebuild(); }));
        prev.active = page > 0;
        StudioButton next = addRenderableWidget(new StudioButton(px + 79, py + ph - 52, 57, 24, "下页 →", () -> { page++; rebuild(); }));
        next.active = page + 1 < pages();
        addRenderableWidget(new StudioButton(px + pw - 80, py + ph - 52, 64, 24, "完成", this::onClose));
    }

    private int pages() { return Math.max(1, (filtered.size() + rows - 1) / rows); }
    private boolean poolMode() { return "pool".equals(AuroraClient.config.announcementSound); }
    private void select(String id) {
        AuroraClient.config.announcementSound = id;
        status = AuroraClient.config.save() ? "已选用 · " + AnnouncementSounds.selectedTitle(id, AuroraClient.config.selectedAnnouncementSounds().size())
                + (poolMode() && AuroraClient.config.selectedAnnouncementSounds().isEmpty() ? "；勾选声音后生效，空池保持静音。" : "") : "保存失败，请检查配置目录权限";
        rebuild();
    }
    private void audition(AnnouncementSounds.Clip clip) {
        if (clip == null) { AuroraClient.ANNOUNCEMENTS.stopPreview(minecraft); status = "随机池为空，请先勾选至少一个音效。"; return; }
        if (!AuroraClient.config.announcementSoundEnabled || AuroraClient.config.announcementVolume <= 0) {
            status = "请先在播报设置中开启音效，并调高播报音量。"; return;
        }
        AuroraClient.ANNOUNCEMENTS.playClip(minecraft, clip);
        if (clip != null) { status = "正在试听 · " + clip.title(); }
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical != 0) {
            page = Math.max(0, Math.min(pages() - 1, page + (vertical < 0 ? 1 : -1))); rebuild(); return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public void onClose() { AuroraClient.ANNOUNCEMENTS.stopPreview(minecraft); minecraft.gui.setScreen(parent); }
    @Override public void removed() { super.removed(); AuroraClient.ANNOUNCEMENTS.stopPreview(minecraft); }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractRenderState(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) {
        pane(c, px, py, pw, ph);
        c.drawString(font, "音效库  /  " + AnnouncementSounds.all().size() + " 个已导入音效", px + 16, py + 16, 0xFFE7ECFA);
        if (filtered.isEmpty()) { c.drawString(font, "没有匹配的音效，试试其他关键词。", px + 20, py + 155, 0xFFD2E0F3); }
        c.drawString(font, (page + 1) + " / " + pages() + "  ·  " + filtered.size() + " 个结果",
                px + 150, py + ph - 43, 0xFFD2E0F3);
        c.drawString(font, font.plainSubstrByWidth(status, pw - 32), px + 16, py + ph - 17, 0xFF8AE7DD);
        super.render(c, mouseX, mouseY, delta);
    }
}
