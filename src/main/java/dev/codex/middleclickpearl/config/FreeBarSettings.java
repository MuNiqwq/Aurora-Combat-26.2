package dev.codex.middleclickpearl.config;

import java.util.ArrayList;
import java.util.List;
import dev.codex.middleclickpearl.inventory.ItemGroup;

public final class FreeBarSettings {
    public boolean enabled, showInventory = true;
    public boolean pauseMovement;
    public int delay = 200;
    public List<Cell> cells = new ArrayList<>();

    public static final class Cell {
        public String item = "";
        public int key = -1, size = 24;
        public boolean mouse;
        public double x, y;

        public String name() {
            return key < 0 ? "未绑定" : mouse ? "M" + (key + 1) : InputRouter.name(key, false).getString();
        }
        public int left(int width) { return (int)Math.round(x * (width - size)); }
        public int top(int height) { return 12 + (int)Math.round(y * (height - size - 12)); }
    }

    public int delayMax;

    public void sanitize() {
        delay = Math.clamp(delay, 50, 2000);
        if (cells == null) cells = new ArrayList<>();
        cells.removeIf(s -> s == null || !ItemGroup.validSelector(s.item));
        if (cells.size() > 27) cells.subList(27, cells.size()).clear();
        for (var s : cells) {
            s.size = Math.clamp(s.size, 16, 64);
            s.x = Math.clamp(s.x, 0, 1);
            s.y = Math.clamp(s.y, 0, 1);
            if (!CombatConfig.validBinding(s.key, s.mouse)) s.key = -1;
        }
        delayMax=Math.clamp(delayMax,delay,2000);
    }
}
