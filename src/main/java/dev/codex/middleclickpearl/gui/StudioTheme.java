package dev.codex.middleclickpearl.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class StudioTheme {
    static final int TEXT = 0xFFF1F6FF, MUTED = 0xFFD2E0F3, CYAN = 0xFF8CFFEB;
    static final int BASE = 0x700E1724, NAV = 0xA608142B, LINE = 0x3FBFDEF3;
    static final int TILE = 0x630C1730, HOVER = 0x96677992, SELECT = 0x9A11616B;
    private static final int[][] ICONS = {
        {0x1ef,0x129,0x129,0x1ef,0,0x1ef,0x129,0x129,0x1ef},
        {0x010,0x054,0x010,0x038,0x1ff,0x038,0x010,0x054,0x010},
        {0x038,0x0c6,0x082,0x121,0x141,0x101,0x082,0x0c6,0x038},
        {0,0x1ff,0x101,0x155,0x101,0x17d,0x101,0x1ff,0},
        {0x1ff,0x101,0x17d,0x101,0x171,0x101,0x1f9,0x005,0x003},
        {0x010,0x07c,0x092,0x082,0x1d7,0x082,0x092,0x07c,0x010},
        {0,0x1ff,0x101,0x101,0x1ff,0x111,0x101,0x1ff,0},
        {0x040,0x1ff,0x040,0x004,0x1ff,0x004,0x020,0x1ff,0x020},
        {0x00c,0x00c,0,0x038,0x044,0x002,0x1f0,0x010,0x010},
        {0,0x082,0x044,0x028,0x010,0x028,0x044,0x082,0},
        {0,0,0x001,0x002,0x104,0x088,0x050,0x020,0},
        {0x010,0x038,0x038,0x06c,0x06c,0x0c6,0x0fe,0x183,0x183},
        {0x07c,0x082,0x1ff,0x101,0x0fe,0x082,0x082,0x044,0x07c},
        {0,0x101,0x155,0x1ff,0x101,0x1ff,0x101,0x101,0},
        {0x003,0x005,0x009,0x011,0x021,0x041,0x085,0x105,0x002}
    };

    static void icon(GuiGraphicsExtractor c, int id, int x, int y, int color) {
        int scale = id == 11 ? 2 : 1;
        for (int row = 0; row < 9; row++) {
            int bits = ICONS[id][row];
            for (int col = 0; col < 9; col++) {
                if ((bits & (256 >> col)) == 0) continue;
                int left = x + col * scale, top = y + row * scale;
                c.fill(left, top, left + scale, top + scale, color);
            }
        }
    }

    static void surface(GuiGraphicsExtractor c, int x, int y, int w, int h, int color) {
        GlassScreen.drawGlass(c, x, y, w, h, (color >>> 24) == 255 ? (color & 0xFFFFFF) | 0xF9000000 : color);
    }

    static void text(GuiGraphicsExtractor c, Font font, String value, int x, int y, int color, float scale) {
        var m = c.pose();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        c.drawString(font, value, 0, 0, color, false);
        m.popMatrix();
    }

    static String fit(Font font, String title, int max) {
        return font.width(title) <= max ? title : font.plainSubstrByWidth(title, max - font.width("…")) + "…";
    }

    static void toggleTrack(GuiGraphicsExtractor c, int x, int y, boolean on) {
        surface(c, x, y, 21, 11, on ? CYAN : 0xFF53677E);
        int knob = x + (on ? 12 : 2);
        surface(c, knob, y + 2, 7, 7, on ? 0xFF14394B : TEXT);
    }
}
