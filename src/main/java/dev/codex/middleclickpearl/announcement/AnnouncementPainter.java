package dev.codex.middleclickpearl.announcement;

import dev.codex.middleclickpearl.AuroraClient;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AnnouncementPainter {
    public static final int WIDTH = 252, HEIGHT = 64;
    public record Bounds(float centerX, float centerY, float scale) {
        public float left() { return centerX - WIDTH * scale / 2; }
        public float top() { return centerY - HEIGHT * scale / 2; }
        public boolean contains(double x, double y) {
            return x >= left() && x <= left() + WIDTH * scale && y >= top() && y <= top() + HEIGHT * scale;
        }
    }

    public static Bounds bounds(int width, int height, double x, double y, double scale) {
        float s = (float) Math.max(.1, Math.min(scale, Math.min((width - 20.0) / WIDTH, (height - 20.0) / HEIGHT)));
        float halfW = WIDTH * s / 2, halfH = HEIGHT * s / 2;
        return new Bounds((float) Math.max(halfW + 8, Math.min(width - halfW - 8, x * width)),
                (float) Math.max(halfH + 8, Math.min(height - halfH - 8, y * height)), s);
    }

    private static int color(int rgb, double alpha) { return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF); }
    private static double clamp(double value) { return Math.max(0, Math.min(1, value)); }
    private static double outCubic(double t) { return 1 - Math.pow(1 - t, 3); }
    private static double outBack(double t) { return 1 + 2.3 * Math.pow(t - 1, 3) + 1.3 * Math.pow(t - 1, 2); }

    public static void draw(GuiGraphicsExtractor c, Font font, AnnouncementStyle style, float centerX, float centerY,
                            float scale, String victim, int combo, float age, float lifetime, boolean animated) {
        double enter = animated ? clamp(age / 4) : 1;
        double fade = animated ? clamp((lifetime - age) / 5) : 1;
        double alpha = fade * (animated ? .3 + .7 * enter : 1);
        float pop = (float) (animated ? .76 + .24 * outBack(enter) : 1);
        float slide = (float) (animated ? 12 * (1 - outCubic(enter)) - 9 * (1 - fade) : 0);
        float jitter = style == AnnouncementStyle.CYBER && enter < 1 ? (float) Math.sin(age * 11) * 2 * (1 - (float) enter) : 0;
        var matrix = c.pose();
        matrix.pushMatrix();
        matrix.translate(centerX + jitter, centerY + slide);
        matrix.scale(scale * pop, scale * pop);
        matrix.translate(-WIDTH / 2f, -HEIGHT / 2f);
        double progress = clamp(1 - age / lifetime);
        int accent = style.accent;
        switch (style) {
            case PIXEL -> pixel(c, alpha, progress);
            case VANILLA -> vanilla(c, alpha, progress);
            case CYBER -> cyber(c, alpha, age, progress);
            case HOLO -> holo(c, alpha, age, progress);
            case EMBER -> ember(c, alpha, progress);
            case NEON -> neon(c, alpha, age, progress);
            case CALLSIGN -> callsign(c, alpha, age, progress);
            case GRAFFITI -> graffiti(c, alpha, age, progress);
            case INFERNO -> inferno(c, alpha, age, progress);
            case SHATTER -> shatter(c, alpha, age, progress);
            case ONI -> oni(c, alpha, age, progress);
            case LEGEND -> legend(c, alpha, age, progress);
            case COMIC -> comic(c, alpha, age, progress);
            case GLITCH -> glitch(c, alpha, age, progress);
        }
        String title = combo > 1 ? switch (combo) {
            case 2 -> "双杀  /  DOUBLE KILL";
            case 3 -> "三杀  /  TRIPLE KILL";
            default -> combo + " 连杀  /  STREAK";
        } : switch (style) {
            case PIXEL -> "K.O.  击杀确认";
            case VANILLA -> "目标已击杀";
            case CYBER -> "KILL CONFIRMED";
            case HOLO -> "TARGET DOWN";
            case EMBER -> "终  结";
            case NEON -> "ELIMINATED";
            case CALLSIGN -> "TARGET ELIMINATED";
            case GRAFFITI -> "终结涂鸦 / TAGGED";
            case INFERNO -> "烈焰终结 / INFERNO";
            case SHATTER -> "破屏击杀 / SHATTER";
            case ONI -> "鬼刃处决 / ONI";
            case LEGEND -> "传奇一击 / LEGEND";
            case COMIC -> "暴击! / CRITICAL";
            case GLITCH -> "目标已抹除 / ERASED";
        };
        boolean nameplate = style.ordinal() >= AnnouncementStyle.CALLSIGN.ordinal();
        if (nameplate) { c.drawString(font, font.plainSubstrByWidth(AuroraClient.config.announcementCallsign + "  //  AURORA", 150), 59, 5, color(accent, alpha * .8)); }
        c.drawString(font, font.plainSubstrByWidth(title, 172), 59, nameplate ? 20 : 15, color(accent, alpha));
        c.drawString(font, font.plainSubstrByWidth("已击杀 · " + victim, 174), 59, nameplate ? 36 : 34, color(0xF2F5FF, alpha));
        if (combo > 1) {
            c.fill(216, 4, 245, 13, color(accent, alpha * .24));
            c.drawCenteredString(font, "×" + combo, 230, 5, color(accent, alpha));
        }
        matrix.popMatrix();
    }

    private static void frame(GuiGraphicsExtractor c, int x, int y, int w, int h, int rgb, double alpha) {
        c.renderOutline(x, y, w, h, color(rgb, alpha));
    }

    private static void stroke(GuiGraphicsExtractor c, int x0, int y0, int x1, int y1, int rgb, double alpha, int thickness) {
        int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1, error = dx + dy;
        while (true) {
            c.fill(x0, y0, x0 + thickness, y0 + thickness, color(rgb, alpha));
            if (x0 == x1 && y0 == y1) { break; }
            int twice = 2 * error;
            if (twice >= dy) { error += dy; x0 += sx; }
            if (twice <= dx) { error += dx; y0 += sy; }
        }
    }

    private static void swords(GuiGraphicsExtractor c, int rgb, double alpha) {
        stroke(c, 20, 20, 39, 39, rgb, alpha, 3);
        stroke(c, 38, 20, 19, 39, rgb, alpha, 3);
        stroke(c, 17, 33, 26, 42, 0xE2BB6E, alpha, 2);
        stroke(c, 34, 42, 43, 33, 0xE2BB6E, alpha, 2);
    }

    private static void pixel(GuiGraphicsExtractor c, double a, double progress) {
        c.fill(3, 5, 255, 68, color(0x000000, a * .55));
        c.fill(0, 4, 252, 60, color(0x10190E, a * .96));
        c.fill(4, 0, 248, 64, color(0x10190E, a * .96));
        c.fill(4, 0, 248, 3, color(0xB8FF75, a)); c.fill(4, 61, 248, 64, color(0x70BA45, a));
        c.fill(0, 4, 3, 60, color(0xB8FF75, a)); c.fill(249, 4, 252, 60, color(0x70BA45, a));
        frame(c, 7, 7, 238, 50, 0x405C31, a);
        c.fill(11, 12, 50, 51, color(0x263E20, a)); swords(c, 0xDBFFB5, a);
        for (int i = 0; i < 22; i++) { c.fill(60 + i * 8, 52, 65 + i * 8, 55, color(i < 22 * progress ? 0xB8FF75 : 0x30452B, a)); }
    }

    private static void vanilla(GuiGraphicsExtractor c, double a, double progress) {
        c.fill(0, 0, 252, 64, color(0x090909, a * .96));
        c.fill(2, 2, 250, 62, color(0x484848, a));
        c.fill(4, 4, 248, 60, color(0x242424, a * .98));
        c.fill(4, 4, 248, 5, color(0x787878, a)); c.fill(4, 59, 248, 60, color(0x111111, a));
        frame(c, 10, 12, 40, 40, 0x101010, a);
        if (a > .35) {
            c.pose().pushMatrix(); c.pose().translate(14, 16); c.pose().scale(2, 2);
            c.renderItem(new ItemStack(Items.DIAMOND_SWORD), 0, 0); c.pose().popMatrix();
        }
        c.fill(60, 52, 235, 54, color(0x141414, a)); c.fill(60, 52, 60 + (int) (175 * progress), 54, color(0x79BB49, a));
    }

    private static void cyber(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(5, -2, 247, 66, color(0x36B8F0, a * .12));
        c.fill(0, 8, 252, 56, color(0x0A1027, a * .94));
        c.fill(8, 0, 244, 64, color(0x0A1027, a * .94));
        stroke(c, 0, 8, 8, 0, 0x6EEFFF, a, 1); stroke(c, 244, 64, 252, 56, 0xFF75D4, a, 1);
        c.fill(8, 0, 212, 2, color(0x6EEFFF, a)); c.fill(40, 62, 244, 64, color(0xFF75D4, a));
        c.fill(0, 10, 3, 50, color(0x6EEFFF, a)); c.fill(249, 18, 252, 54, color(0xFF75D4, a));
        c.fill(11, 11, 50, 53, color(0x13354A, a * .8)); swords(c, 0x9BF5FF, a);
        int scan = 7 + ((int) (age * 2) % 48);
        c.fill(55, scan, 241, scan + 1, color(0x63E2F1, a * .13));
        for (int i = 0; i < 9; i++) { c.fill(239, 9 + i * 5, 243, 12 + i * 5, color(i % 3 == 0 ? 0xF576CE : 0x66D9EA, a * .5)); }
        c.fill(59, 53, 59 + (int) (173 * progress), 55, color(0x6EEFFF, a));
    }

    private static void holo(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(0, 0, 252, 64, color(0x08201C, a * .72));
        for (int x = 7; x < 249; x += 12) { c.fill(x, 3, x + 1, 61, color(0x8CE7C9, a * .08)); }
        for (int y = 8; y < 61; y += 12) { c.fill(3, y, 249, y + 1, color(0x8CE7C9, a * .08)); }
        for (int x : new int[]{0, 234}) for (int y : new int[]{0, 53}) {
            c.fill(x, y, x + 18, y + 2, color(0x7AF5CA, a));
            c.fill(x == 0 ? x : x + 16, y, x == 0 ? x + 2 : x + 18, y + 11, color(0x7AF5CA, a));
        }
        frame(c, 17, 18, 26, 26, 0x7AF5CA, a);
        c.fill(29, 13, 31, 49, color(0x7AF5CA, a * .8)); c.fill(12, 30, 48, 32, color(0x7AF5CA, a * .8));
        c.fill(25, 26, 36, 37, color(0xBDFEE9, a * (.35 + .2 * Math.sin(age * .4))));
        c.fill(59, 53, 59 + (int) (172 * progress), 54, color(0x7AF5CA, a));
    }

    private static void ember(GuiGraphicsExtractor c, double a, double progress) {
        c.fill(0, 0, 252, 64, color(0x160E0C, a * .96));
        c.fillGradient(4, 4, 248, 60, color(0x411812, a * .9), color(0x160E0C, a * .95));
        frame(c, 0, 0, 252, 64, 0xDD9F51, a); frame(c, 4, 4, 244, 56, 0x6E4C2A, a);
        for (int x : new int[]{0, 244}) for (int y : new int[]{0, 56}) { c.fill(x, y, x + 8, y + 8, color(0xFFD796, a)); }
        c.fill(12, 12, 49, 52, color(0x351E18, a)); swords(c, 0xFFE0A1, a);
        c.fill(59, 53, 235, 55, color(0x4A221C, a)); c.fill(59, 53, 59 + (int) (176 * progress), 55, color(0xEE9952, a));
    }

    private static void neon(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(3, -3, 249, 67, color(0xDF64F0, a * .16));
        c.fill(0, 5, 252, 59, color(0x211435, a * .96));
        c.fill(5, 0, 247, 64, color(0x211435, a * .96));
        c.fillGradient(5, 0, 247, 3, color(0x7E9AFF, a), color(0xFF95DB, a));
        c.fill(5, 61, 247, 64, color(0xB66AEB, a));
        c.fill(11, 11, 50, 53, color(0x654085, a * .7));
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + age * .018;
            stroke(c, 30, 31, 30 + (int) (Math.cos(angle) * 14), 31 + (int) (Math.sin(angle) * 14), 0xFFCBF1, a, 2);
        }
        c.fill(26, 27, 36, 37, color(0xFFF1FD, a));
        c.fill(59, 53, 59 + (int) (174 * progress), 55, color(0xEC9BFF, a));
    }

    private static void triangle(GuiGraphicsExtractor c, int x0, int y0, int x1, int y1, int x2, int y2, int rgb, double a) {
        int low = Math.max(0, Math.min(y0, Math.min(y1, y2))), high = Math.min(64, Math.max(y0, Math.max(y1, y2)));
        int[] xs = {x0, x1, x2}, ys = {y0, y1, y2};
        for (int y = low; y < high; y++) {
            double left = 10000, right = -10000;
            for (int edge = 0; edge < 3; edge++) {
                int next = (edge + 1) % 3;
                if (ys[edge] == ys[next] || y < Math.min(ys[edge], ys[next]) || y >= Math.max(ys[edge], ys[next])) { continue; }
                double at = xs[edge] + (double) (y - ys[edge]) * (xs[next] - xs[edge]) / (ys[next] - ys[edge]);
                left = Math.min(left, at); right = Math.max(right, at);
            }
            if (left <= right) { c.fill(Math.max(0, (int) left), y, Math.min(252, (int) right + 1), y + 1, color(rgb, a)); }
        }
    }
    private static void skull(GuiGraphicsExtractor c, int rgb, double a, boolean horns) {
        c.fill(19, 18, 43, 39, color(rgb, a)); c.fill(24, 36, 39, 47, color(rgb, a));
        c.fill(22, 25, 28, 31, color(0x10131C, a)); c.fill(34, 25, 40, 31, color(0x10131C, a));
        triangle(c, 31, 32, 27, 37, 34, 37, 0x10131C, a);
        for (int x = 26; x < 38; x += 4) { c.fill(x, 41, x + 2, 47, color(0x18141C, a)); }
        if (horns) { triangle(c, 17, 23, 12, 9, 26, 19, rgb, a); triangle(c, 39, 19, 50, 9, 45, 24, rgb, a); }
    }
    private static void timer(GuiGraphicsExtractor c, int rgb, double a, double progress) {
        c.fill(59, 54, 235, 56, color(rgb, a * .18)); c.fill(59, 54, 59 + (int) (176 * progress), 56, color(rgb, a));
    }
    private static void sweep(GuiGraphicsExtractor c, float age, int rgb, double a) {
        int x = (int) (age * 10) % 300 - 35;
        triangle(c, x - 13, 0, x + 13, 0, x - 34, 64, rgb, a * .12);
    }
    private static void callsign(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(0, 0, 252, 64, color(0x151B1C, a * .97));
        c.fill(0, 0, 54, 64, color(0x354039, a));
        triangle(c, 0, 0, 68, 0, 0, 64, 0x65704B, a * .6);
        triangle(c, 252, 0, 226, 0, 252, 32, 0xFFC86B, a);
        c.fill(0, 0, 222, 2, color(0xFFC86B, a)); c.fill(31, 62, 252, 64, color(0xFFC86B, a));
        for (int i = 0; i < 6; i++) { int x = 9 + i * 8; stroke(c, x, 57, x + 4, 62, 0xD9A958, a, 2); }
        skull(c, 0xE6E2CA, a, false); sweep(c, age, 0xFFD991, a);
        for (int i = 0; i < 4; i++) { double t = (age + i * 4) % 20 / 20.0; int x = 233 + (int) (Math.sin(t * Math.PI) * 12), y = 10 + (int) (t * 42); c.fill(x, y, x + 3, y + 6, color(0xE5B65E, a * (1 - t))); }
        timer(c, 0xFFC86B, a, progress);
    }
    private static void graffiti(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(2, 4, 250, 61, color(0x251137, a * .97));
        for (int i = 0; i < 10; i++) { int x = i * 27 - 8; triangle(c, x, 64, x + 17, 48, x + 30, 64, i % 2 == 0 ? 0xD6FF50 : 0xE357D9, a * .9); }
        stroke(c, 3, 8, 242, 1, 0xE85AE9, a, 3); stroke(c, 9, 61, 249, 54, 0xD6FF50, a, 3);
        for (int i = 0; i < 9; i++) { int x = (i * 31 + 12) % 245, y = (i * 17 + 8) % 58; c.fill(x, y, x + 2 + i % 3, y + 2, color(0xBB53D6, a * .3)); }
        triangle(c, 8, 45, 17, 12, 50, 48, 0xD6FF50, a); triangle(c, 14, 44, 25, 15, 45, 44, 0x35133F, a);
        stroke(c, 22, 27, 37, 42, 0xFC9DF2, a, 4); stroke(c, 39, 24, 21, 43, 0xFC9DF2, a, 4);
        sweep(c, age, 0xE5FF8C, a); timer(c, 0xD6FF50, a, progress);
    }
    private static void inferno(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fillGradient(0, 0, 252, 64, color(0x481711, a), color(0x1D0D12, a * .97));
        for (int i = 0; i < 15; i++) { int x = i * 18 - 7, h = 8 + (int) (8 * (.5 + .5 * Math.sin(age * .25 + i * 1.7)));
            triangle(c, x, 64, x + 9, 64 - h, x + 18, 64, i % 2 == 0 ? 0xE75424 : 0xFFB23F, a * .7);
        }
        c.fill(0, 0, 252, 2, color(0xFFB15C, a)); c.fill(0, 2, 3, 59, color(0xFF7A3E, a));
        skull(c, 0xFFD49A, a, true);
        for (int i = 0; i < 7; i++) { double p = (age * .045 + i * .147) % 1; int x = 8 + (i * 41) % 239, y = 62 - (int) (p * 54); c.fill(x, y, x + 2, y + 4, color(0xFFD284, a * (1 - p) * .6)); }
        timer(c, 0xFFAD6A, a, progress);
    }
    private static void shatter(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(5, 2, 247, 62, color(0x101F34, a * .95));
        for (int i = 0; i < 8; i++) { int x = i < 4 ? i * 8 : 227 + (i - 4) * 7; int dy = (int) (Math.sin(age * .2 + i) * 5);
            triangle(c, x, 9 + dy, x + 16, 1 + dy, x + 12, 27 + dy, i % 2 == 0 ? 0xA1DEFF : 0x6B83C9, a * .8);
        }
        stroke(c, 7, 1, 239, 1, 0xBCEBFF, a, 2); stroke(c, 8, 62, 244, 62, 0x738EDC, a, 2);
        triangle(c, 13, 18, 43, 12, 37, 46, 0xA1DEFF, a); triangle(c, 14, 19, 27, 31, 37, 46, 0x527DBA, a);
        stroke(c, 28, 16, 25, 34, 0xF0FCFF, a, 1); stroke(c, 25, 34, 40, 39, 0xE1F6FF, a, 1);
        sweep(c, age, 0xCDEEFF, a); timer(c, 0xA1DEFF, a, progress);
    }
    private static void oni(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(0, 3, 252, 61, color(0x220D20, a * .97));
        triangle(c, 0, 3, 57, 3, 0, 60, 0x7C203D, a); triangle(c, 252, 61, 204, 61, 252, 9, 0x641A3B, a);
        stroke(c, 2, 2, 250, 2, 0xFF6C91, a, 2); stroke(c, 2, 61, 250, 61, 0xFF6C91, a, 2);
        skull(c, 0xF7D4D6, a, true); c.fill(22, 25, 28, 29, color(0xFF3F6A, a)); c.fill(34, 25, 40, 29, color(0xFF3F6A, a));
        int x = (int) (age * 13) % 310 - 30; stroke(c, x, 61, x + 32, 3, 0xFF87AC, a * .17, 3);
        timer(c, 0xFF6C91, a, progress);
    }
    private static void legend(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fillGradient(0, 0, 252, 64, color(0x1C2947, a * .98), color(0x19152C, a * .98));
        frame(c, 0, 0, 252, 64, 0xE1BC65, a); frame(c, 4, 4, 244, 56, 0x6D5E3F, a);
        double open = clamp(age / 5);
        for (int side : new int[]{-1, 1}) for (int i = 0; i < 3; i++) {
            int x = 31 + side * (int) ((12 + i * 4) * open), y = 24 + i * 7;
            stroke(c, x, y, x + side * 8, y - 6, 0xFFE99C, a, 3);
        }
        triangle(c, 31, 13, 43, 31, 31, 49, 0xFFE99C, a); triangle(c, 31, 13, 19, 31, 31, 49, 0xB58B45, a);
        c.fill(28, 26, 35, 35, color(0x324061, a));
        for (int i = 0; i < 5; i++) { double phase = age * .12 + i * 2; int x = 11 + i * 55, y = i % 2 == 0 ? 4 : 58; double glint = Math.max(0, Math.sin(phase)); stroke(c, x - 2, y, x + 2, y, 0xFFF1BD, a * glint, 1); stroke(c, x, y - 2, x, y + 2, 0xFFF1BD, a * glint, 1); }
        sweep(c, age, 0xFFE5A1, a); timer(c, 0xFFE99C, a, progress);
    }
    private static void comic(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(2, 4, 250, 61, color(0x16152C, a * .98));
        for (int x = 62; x < 246; x += 9) for (int y = 9; y < 55; y += 9) { c.fill(x, y, x + 2, y + 2, color(0xFFE667, a * .1)); }
        for (int i = 0; i < 10; i++) { double angle = i * Math.PI / 5; int x = 31 + (int) (Math.cos(angle) * 26), y = 32 + (int) (Math.sin(angle) * 27);
            triangle(c, 31, 32, x, y, 31 + (int) (Math.cos(angle + .4) * 17), 32 + (int) (Math.sin(angle + .4) * 17), 0xFFEE67, a);
        }
        c.fill(20, 23, 42, 42, color(0xE85C60, a)); stroke(c, 21, 24, 39, 41, 0x101326, a, 3); stroke(c, 39, 24, 21, 41, 0x101326, a, 3);
        stroke(c, 3, 3, 250, 0, 0xFFEE67, a, 3); stroke(c, 3, 63, 250, 59, 0xFFEE67, a, 3);
        int p = (int) (Math.sin(age * .24) * 3); stroke(c, 238, 18 + p, 246, 11 + p, 0xFF9C80, a, 2);
        timer(c, 0xFFEE67, a, progress);
    }
    private static void glitch(GuiGraphicsExtractor c, double a, float age, double progress) {
        c.fill(0, 0, 252, 64, color(0x091C1D, a * .96));
        for (int i = 0; i < 15; i++) { int x = (i * 19 + (int) age * 3) % 245, y = (i * 13) % 60; c.fill(x, y, Math.min(249, x + 5 + i % 9), y + 1, color(i % 3 == 0 ? 0x9FA0FF : 0x73FFC3, a * .16)); }
        c.fill(0, 0, 252, 2, color(0x73FFC3, a)); c.fill(0, 62, 252, 64, color(0x9E94FF, a));
        frame(c, 12, 12, 39, 41, 0x73FFC3, a); skull(c, 0x8BF5CC, a * .9, false);
        int scan = (int) (age * 4) % 60; c.fill(3, scan, 249, scan + 2, color(0xA4FFE1, a * .12));
        for (int i = 0; i < 4; i++) { int offset = (int) (Math.sin(age * .4 + i) * 4); c.fill(241 - i * 2 + offset, 8 + i * 8, 248 + offset, 11 + i * 8, color(0x73FFC3, a * .7)); }
        timer(c, 0x73FFC3, a, progress);
    }

    private AnnouncementPainter() { }
}
