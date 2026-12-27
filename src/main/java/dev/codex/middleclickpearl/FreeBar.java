package dev.codex.middleclickpearl;

import static dev.codex.middleclickpearl.config.RandomIntervals.sample;
import dev.codex.middleclickpearl.config.FreeBarSettings.Cell;
import dev.codex.middleclickpearl.inventory.ItemGroup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

public final class FreeBar {
    private LocalPlayer owner;
    private Cell active, next;
    private int bag = -1, hot, previous;
    private long exchangeAt;
    private ItemStack displaced = ItemStack.EMPTY;
    private boolean returning, selectPrevious, closeWindow;
    boolean closing() { return closeWindow || window!=null; }
    private InventoryScreen window;

    public boolean busy() { return active != null || next != null || returning; }
    public boolean exchanging() { return bag >= 0 || next != null || returning; }
    public boolean pauseMovement(Minecraft c) {
        var cfg = AuroraClient.config.freeBar;
        if (!cfg.pauseMovement || cfg.showInventory || c.screen != null || owner == null || owner != c.player) return false;
        if (returning && bag >= 9) return true;
        return next != null && (exchangeAt > 0 || find(owner.getInventory(), next) >= 9);
    }

    public boolean selected(Cell cell) { return active == cell; }

    public ItemStack original(Inventory inv, int index) {
        return bag >= 0 && index == hot && owner != null && owner.getInventory() == inv
                ? inv.getItem(bag) : inv.getItem(index);
    }

    public int find(Inventory inv, Cell cell) {
        if (active == cell) return hot;
        for (int i = 0; i < 36; i++) {
            if (ItemGroup.matches(cell.item, inv.getItem(i))) return i;
        }
        return -1;
    }

    public static boolean vanillaKey(Minecraft c, int key, boolean mouse) {
        for (var k : c.options.keyHotbarSlots) {
            if (mouse ? k.matchesMouse(new net.minecraft.client.input.MouseButtonEvent(0, 0, new MouseButtonInfo(key, 0))) : k.matches(new KeyEvent(key, 0, 0))) return true;
        }
        return false;
    }

    public boolean press(Minecraft c, int key, boolean mouse) {
        var cfg = AuroraClient.config.freeBar;
        if (!cfg.enabled) return false;
        if (vanillaKey(c,key,mouse)) {
            if (busy()) { next = null; returning = active != null; }
            return false;
        }
        for (var cell : cfg.cells) {
            if (cell.key != key || cell.mouse != mouse || cell.item.isEmpty()) continue;
            owner = c.player;
            if (active == null) previous = owner.getInventory().getSelectedSlot();
            else {
                returning = true;
                selectPrevious=true;
            }
            next = cell == active || cell == next ? null : cell;
            exchangeAt = 0;
            return true;
        }
        return false;
    }

    private void clearActive() {
        active = null;
        returning = selectPrevious = false;
        bag = -1;
        displaced = ItemStack.EMPTY;
    }

    private void finishWait(Minecraft c) {
        exchangeAt = 0;
        if (window != null && c.screen == window) window.onClose();
        window = null;
    }

    public void tick(Minecraft c) {
        if (closeWindow) { closeWindow=false; finishWait(c); return; }
        if (!busy()) { finishWait(c); owner = null; return; }
        if (owner != c.player || !owner.isAlive()) {
            next = null;
            clearActive();
            finishWait(c);
            owner = null;
            return;
        }
        var cfg = AuroraClient.config.freeBar;
        var inv = owner.getInventory();
        if (selectPrevious) {
            selectPrevious=false;
            if (inv.getSelectedSlot()!=previous) { select(owner,c.gameMode,previous); return; }
        }
        if (active != null && (inv.getSelectedSlot() != hot || !cfg.enabled || !cfg.cells.contains(active))) returning = true;
        if (!cfg.enabled) next = null;
        if (window != null && c.screen != window) {
            next = null;
            finishWait(c);
            if (returning) {
                select(owner,c.gameMode,hot);
                returning = false;
            }
            return;
        }
        if (c.screen != window || owner.containerMenu != owner.inventoryMenu
                || !owner.inventoryMenu.getCarried().isEmpty()) return;
        if (bag >= 0 && !ItemStack.matches(inv.getItem(bag), displaced)) {
            owner.displayClientMessage(Component.literal("原物品位置已变化，已停止自动放回"), true);
            clearActive();
            next = null;
            finishWait(c);
            return;
        }
        if (!returning && next == null) return;
        int from = returning ? bag : find(inv, next);
        if (from >= 9) {
            if (owner.isCreative() && cfg.showInventory && !returning) {
                owner.displayClientMessage(Component.literal("创造模式请关闭「显示背包界面」后再交换"), true);
                next = null;
                finishWait(c);
                return;
            }
            if (exchangeAt == 0) {
                exchangeAt = System.nanoTime()/1_000_000 + sample(cfg.delay,cfg.delayMax);
                if (cfg.showInventory && !owner.isCreative()) {
                    window = new InventoryScreen(owner);
                    c.setScreen(window);
                }
                return;
            }
            if (System.nanoTime()/1_000_000 < exchangeAt) return;
            if (!returning) {
                hot = inv.getSelectedSlot();
                displaced = inv.getItem(hot).copy();
            }
            c.gameMode.handleInventoryMouseClick(owner.inventoryMenu.containerId, from, hot, ClickType.SWAP, owner);
        }
        if (returning) {
            clearActive();
        } else {
            if (from < 0) owner.displayClientMessage(Component.literal("背包里没有 " + ItemGroup.title(next.item)), true);
            else {
                if (from < 9) {
                    hot = from;
                    select(owner,c.gameMode,hot);
                } else bag = from;
                active = next;
            }
            next = null;
        }
        if (window!=null) closeWindow=true;
        else finishWait(c);
    }
    private static void select(net.minecraft.client.player.LocalPlayer player, net.minecraft.client.multiplayer.MultiPlayerGameMode manager, int slot) {
        player.getInventory().setSelectedSlot(slot);
        ((dev.codex.middleclickpearl.mixin.ClientPlayerInteractionManagerInvoker)manager).middleclickpearl$syncSelectedSlot();
    }
}
