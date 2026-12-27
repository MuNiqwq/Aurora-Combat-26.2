package dev.codex.middleclickpearl.effect;

import java.util.Arrays;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum EffectStyle {
    LAVA("熔岩崩解", "熔岩人形化成灼热碎块，分块熔化坠落。", 0xFF985E, Items.MAGMA_BLOCK, "实体碎块 · 熔化坠落", 50, 18),
    ICE("冰封碎裂", "冰封立体身形，随后碎成三维冰片。", 0x99E4FF, Items.BLUE_ICE, "冰封人形 · 实体碎裂", 54, 22),
    GUARDIANS("深海审判", "四只守卫者面向目标发射实体激光，取消粒子与闪光。", 0x66F3D8, Items.PRISMARINE_SHARD, "四向实体 · 激光齐射", 36, 10),
    METEOR("陨星重坠", "燃烧陨星斜坠，保留少量火焰与碎岩，无地面旋转粒子。", 0xFFAE6C, Items.FIRE_CHARGE, "斜坠陨星 · 实体碎岩", 34, 10),
    RANDOM("随机池轮换", "只在勾选的特效中随机，每次只播放一套，尽量避免相邻重复。", 0xEAA8F5, Items.NETHER_STAR, "多选随机 · 每次一套", 30, 0);

    public static final List<EffectStyle> OPTIONS = Arrays.stream(values()).filter(style -> style != RANDOM).toList();
    public final String title, description, caption;
    public final int color, ticks, impactTick;
    public final Item icon;
    EffectStyle(String title, String description, int color, Item icon, String caption, int ticks, int impactTick) {
        this.title = title; this.description = description; this.color = color; this.icon = icon;
        this.caption = caption; this.ticks = ticks; this.impactTick = impactTick;
    }
    public boolean isImpactStyle(){return this==GUARDIANS || this==METEOR;}
}
