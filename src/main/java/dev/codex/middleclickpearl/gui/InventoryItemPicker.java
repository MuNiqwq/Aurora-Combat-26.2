package dev.codex.middleclickpearl.gui;

import dev.codex.middleclickpearl.inventory.ItemGroup;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class InventoryItemPicker extends GlassScreen {
    private record Choice(String id, String title) { }
    private final Screen parent;
    private final Consumer<String> selected;
    private final boolean none;
    private String query = "";
    private int page, x, y, w, h, pages;
    private List<Choice> choices = List.of();
    public InventoryItemPicker(Screen parent, boolean none, Consumer<String> selected) {
        super(Component.literal("选择物品或分类")); this.parent = parent; this.none = none; this.selected = selected;
    }
    @Override protected void init() { w = Math.min(width - 24, 650); h = Math.min(height - 24, 420); x = (width - w) / 2; y = (height - h) / 2; rebuild(); }
    private void rebuild() {
        clearWidgets(); List<Choice> all = new ArrayList<>(); if (none) { all.add(new Choice("", "不指定 / 清除")); }
        for (var group : ItemGroup.values()) { all.add(new Choice(group.key(), "分类 · " + group.title)); }
        BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR).forEach(item -> all.add(new Choice(BuiltInRegistries.ITEM.getKey(item).toString(), item.getName(new net.minecraft.world.item.ItemStack(item)).getString())));
        String q = query.toLowerCase(java.util.Locale.ROOT).trim();
        choices = all.stream().filter(c -> (c.title + " " + c.id).toLowerCase(java.util.Locale.ROOT).contains(q)).toList();
        int rows = Math.clamp((h - 124) / 42, 1, 6);
        pages = Math.max(1, (choices.size() + rows - 1) / rows); page = Math.clamp(page, 0, pages - 1);
        var search = new EditBox(font, x + 16, y + 42, w - 32, 24, Component.literal("搜索名称 / minecraft:物品ID"));
        search.setMaxLength(100); search.setValue(query); search.setResponder(v -> { query = v; page = 0; rebuild(); }); addRenderableWidget(search); setInitialFocus(search);
        for (int i = 0; i < rows && page * rows + i < choices.size(); i++) {
            Choice c = choices.get(page * rows + i);
            addRenderableWidget(new StudioButton(x + 16, y + 78 + i * 42, w - 32, 36, c.title + "  /  " + c.id, () -> { selected.accept(c.id); minecraft.gui.setScreen(parent); }));
        }
        addRenderableWidget(new StudioButton(x + 16, y + h - 36, 70, 25, "← 上页", () -> { page = (page + pages - 1) % pages; rebuild(); }));
        addRenderableWidget(new StudioButton(x + 94, y + h - 36, 70, 25, "下页 →", () -> { page = (page + 1) % pages; rebuild(); }));
        addRenderableWidget(new StudioButton(x + w - 86, y + h - 36, 70, 25, "取消", this::onClose));
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) { page = Math.clamp(page - (int)Math.signum(vertical), 0, pages - 1); rebuild(); return true; }
    @Override public void extractRenderState(GuiGraphicsExtractor c, int mx, int my, float delta) {
        pane(c, x, y, w, h);
        c.text(font, "物品库 · 搜索中文名称或英文 ID", x + 16, y + 16, 0xFF8CFFEB);
        c.centeredText(font, (page + 1) + " / " + pages + " · " + choices.size() + " 项", x + w / 2, y + h - 28, 0xFFD2E0F3);
        super.extractRenderState(c, mx, my, delta);
    }
}
