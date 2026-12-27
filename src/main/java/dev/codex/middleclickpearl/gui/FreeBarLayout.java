package dev.codex.middleclickpearl.gui;

import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.config.FreeBarSettings.Cell;
import dev.codex.middleclickpearl.inventory.ItemGroup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class FreeBarLayout extends Screen {
    private final CombatScreen parent;
    private Cell dragging;
    private double dx, dy;

    FreeBarLayout(CombatScreen parent) {
        super(Component.literal("自由快捷栏布局"));
        this.parent = parent;
    }

    public static void draw(Minecraft c, GuiGraphicsExtractor g, Cell hover) {
        var font = c.font;
        var inv = c.player == null ? null : c.player.getInventory();
        int w = g.guiWidth(), h = g.guiHeight();
        int index = 0;
        for (var cell : AuroraClient.config.freeBar.cells) {
            index++;
            int x = cell.left(w), y = cell.top(h), n = cell.size, mid = x + n / 2;
            int slot = inv == null ? -1 : AuroraClient.BAR.find(inv, cell);
            boolean selected = AuroraClient.BAR.selected(cell);
            int color = selected ? 0xFF79FFE2 : hover == cell ? 0xFF96CCFF : 0xA38BAAC9;
            g.fill(x+1,y,x+n-1,y+n,color);
            g.fill(x,y+1,x+n,y+n-1,color);
            g.fill(x+1,y+1,x+n-1,y+n-1,selected ? 0xFF17404D : 0xEE101B2B);
            String key = StudioTheme.fit(font,cell.name(), Math.max(30,n+6));
            g.drawCenteredString(font,key,mid,y-11,selected ? color : 0xFFEAF6FF);
            ItemStack stack = slot < 0 ? ItemStack.EMPTY : inv.getItem(slot);
            if (slot < 0 && !cell.item.isEmpty() && !cell.item.startsWith("@"))
                stack = BuiltInRegistries.ITEM.getValue(Identifier.parse(cell.item)).getDefaultInstance();
            if (!stack.isEmpty()) {
                var m = g.pose();
                m.pushMatrix();
                m.translate(x+2f,y+2f);
                m.scale((n-4)/16f,(n-4)/16f);
                g.renderItem(stack,0,0);
                if (slot >= 0) g.renderItemDecorations(font,stack,0,0);
                m.popMatrix();
            } else {
                String name = cell.item.isEmpty() ? ""+index : ItemGroup.title(cell.item);
                g.drawCenteredString(font, font.plainSubstrByWidth(name,n-3),mid,y+n/2-4,0xFFBDD5ED);
            }
            if (slot < 0) g.fill(x+1,y+1,x+n-1,y+n-1,0x60101B2B);
            if (selected) g.fill(x+3,y+n-2,x+n-3,y+n,color);
        }
    }

    private Cell hit(double x, double y) {
        for (var s : AuroraClient.config.freeBar.cells.reversed()) {
            int u = s.left(width), v = s.top(height);
            if (x >= u && x < u+s.size && y >= v && y < v+s.size) return s;
        }
        return null;
    }

    @Override public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        var s = hit(click.x(), click.y());
        if (s == null) return false;
        if (click.button() == 1) {
            onClose();
            parent.focusCell(s);
        } else if (click.button() == 0) {
            dragging = s;
            dx = click.x()-s.left(width);
            dy = click.y()-s.top(height);
        }
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent click, double a, double b) {
        if (dragging == null) return false;
        dragging.x = Math.clamp((click.x()-dx)/(width-dragging.size),0,1);
        dragging.y = Math.clamp((click.y()-dy-12)/(height-dragging.size-12),0,1);
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent click) {
        dragging = null;
        return true;
    }

    @Override public boolean mouseScrolled(double x,double y,double a,double b) {
        var s = hit(x,y);
        if (s == null) return false;
        int cx = s.left(width)+s.size/2, cy = s.top(height)+s.size/2;
        s.size = Math.clamp(s.size+(int)Math.signum(b)*2,16,64);
        s.x = Math.clamp((cx-s.size*.5)/(width-s.size),0,1);
        s.y = Math.clamp((cy-s.size*.5-12)/(height-s.size-12),0,1);
        return true;
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0,0,width,height,0x550A1423);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int y = my < 42 ? height-23 : 12;
        g.drawCenteredString(font,"左键拖动   ·   滚轮缩放   ·   右键配置   ·   Esc 保存",width/2,y,0xFFE9F7FF);
        draw(minecraft,g,dragging == null ? hit(mx,my) : dragging);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { AuroraClient.config.save(); minecraft.gui.setScreen(parent); }
}
