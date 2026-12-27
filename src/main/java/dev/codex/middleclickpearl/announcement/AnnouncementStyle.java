package dev.codex.middleclickpearl.announcement;

public enum AnnouncementStyle {
    PIXEL("像素街机", 0xB8FF75),
    VANILLA("原版成就", 0xFFE495),
    CYBER("赛博霓虹", 0x6EEFFF),
    HOLO("全息战术", 0x7AF5CA),
    EMBER("赤金审判", 0xFFBC67),
    NEON("霓虹脉冲", 0xEDA0FF),
    CALLSIGN("动态战术名号", 0xFFC86B),
    GRAFFITI("涂鸦狂潮", 0xD6FF50),
    INFERNO("烈焰战旗", 0xFF9B4E),
    SHATTER("棱镜破屏", 0xA1DEFF),
    ONI("鬼面狂刃", 0xFF6C91),
    LEGEND("传说勋章", 0xFFE99C),
    COMIC("漫画暴击", 0xFFEE67),
    GLITCH("骇入风暴", 0x73FFC3);

    public final String title;
    public final int accent;
    AnnouncementStyle(String title, int accent) { this.title = title; this.accent = accent; }
}
