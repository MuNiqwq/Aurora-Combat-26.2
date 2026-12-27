package dev.codex.middleclickpearl.inventory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;

public enum ItemGroup {
    SWORD("sword", "剑", 1), PICKAXE("pickaxe", "镐子", 1), AXE("axe", "斧头", 1),
    HELMET("helmet", "头盔", 1), CHESTPLATE("chestplate", "胸甲", 1), LEGGINGS("leggings", "护腿", 1), BOOTS("boots", "靴子", 1),
    BLOCKS("blocks", "搭路方块", 192), GOLDEN_APPLE("golden_apple", "普通金苹果", 8), ENCHANTED_APPLE("enchanted_apple", "附魔金苹果", 2),
    FOOD("food", "其他食物", 16), PEARL("pearl", "末影珍珠", 16), WATER("water", "水桶", 1), LAVA("lava", "岩浆桶", 1),
    BUCKET("bucket", "空桶", 1), BOW("bow", "弓", 1), CROSSBOW("crossbow", "弩", 1), ARROW("arrow", "箭矢", 64),
    SHIELD("shield", "盾牌", 1), TOTEM("totem", "不死图腾", 1), ROD("rod", "烈焰棒", 1), THROWABLE("throwable", "雪球 / 鸡蛋", 32),
    POTION("potion", "药水", 3), COBWEB("cobweb", "蜘蛛网", 8), TNT("tnt", "TNT", 4),
    FLINT("flint", "打火石", 1), EXP("exp", "经验瓶", 16), TRIDENT("trident", "三叉戟", 0), MACE("mace", "重锤", 0),
    SPEAR("spear", "矛", 0), FISHING("fishing", "钓鱼竿", 1), SHOVEL("shovel", "铲子", 0), HOE("hoe", "锄头", 0);

    public final String id, title;
    public final int defaultKeep;
    ItemGroup(String id, String title, int keep) { this.id = id; this.title = title; this.defaultKeep = keep; }
    public String key() { return "@" + id; }
    public static ItemGroup byKey(String key) { for (var g : values()) { if (g.key().equals(key)) { return g; } } return null; }
    public static boolean matches(String selector, ItemStack stack) {
        if (stack.isEmpty() || selector == null || selector.isEmpty()) { return false; }
        ItemGroup group = byKey(selector);
        return group != null ? of(stack) == group : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(selector);
    }
    public static String title(String selector) {
        if (selector == null || selector.isEmpty()) { return "不指定"; }
        var group = byKey(selector); if (group != null) { return group.title; }
        var id = net.minecraft.resources.Identifier.tryParse(selector);
        return id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.getValue(id).getName().getString() : selector;
    }
    public boolean ranked() { return this == SWORD || this == PICKAXE || this == AXE || armorSlot() != null; }
    public EquipmentSlot armorSlot() {
        return switch (this) { case HELMET -> EquipmentSlot.HEAD; case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS; case BOOTS -> EquipmentSlot.FEET; default -> null; };
    }
    public static boolean throwable(ItemStack stack) {
        return stack.is(Items.SNOWBALL) || stack.is(Items.EGG) || stack.is(Items.BLUE_EGG) || stack.is(Items.BROWN_EGG);
    }
    public static ItemGroup of(ItemStack s) {
        if (s.isEmpty()) { return null; }
        if (s.is(ItemTags.SWORDS)) { return SWORD; }
        if (s.is(ItemTags.PICKAXES)) { return PICKAXE; }
        if (s.is(ItemTags.AXES)) { return AXE; }
        if (s.is(ItemTags.SHOVELS)) { return SHOVEL; }
        if (s.is(ItemTags.HOES)) { return HOE; }
        var eq = s.get(DataComponents.EQUIPPABLE);
        if (eq != null && s.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY).compute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, 0, eq.slot()) > 0) {
            var g = switch (eq.slot()) { case HEAD -> HELMET; case CHEST -> CHESTPLATE; case LEGS -> LEGGINGS; case FEET -> BOOTS; default -> null; };
            if (g != null) { return g; }
        }
        if (s.is(Items.GOLDEN_APPLE)) { return GOLDEN_APPLE; }
        if (s.is(Items.ENCHANTED_GOLDEN_APPLE)) { return ENCHANTED_APPLE; }
        if (s.is(Items.ENDER_PEARL)) { return PEARL; }
        if (s.is(Items.WATER_BUCKET)) { return WATER; }
        if (s.is(Items.LAVA_BUCKET)) { return LAVA; }
        if (s.is(Items.BUCKET)) { return BUCKET; }
        if (s.is(Items.BOW)) { return BOW; } if (s.is(Items.CROSSBOW)) { return CROSSBOW; }
        if (s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW)) { return ARROW; }
        if (s.is(Items.SHIELD)) { return SHIELD; } if (s.is(Items.TOTEM_OF_UNDYING)) { return TOTEM; }
        if (s.is(Items.BLAZE_ROD)) { return ROD; }
        if (throwable(s)) { return THROWABLE; }
        if (s.is(Items.COBWEB)) { return COBWEB; }
        if (s.is(Items.TNT)) { return TNT; } if (s.is(Items.FLINT_AND_STEEL)) { return FLINT; }
        if (s.is(Items.EXPERIENCE_BOTTLE)) { return EXP; } if (s.is(Items.TRIDENT)) { return TRIDENT; }
        if (s.is(Items.MACE)) { return MACE; } if (s.is(Items.FISHING_ROD)) { return FISHING; }
        if (s.is(ItemTags.SPEARS)) { return SPEAR; }
        if (s.has(DataComponents.POTION_CONTENTS)) { return POTION; }
        if (s.has(DataComponents.FOOD)) { return FOOD; }
        if (s.getItem() instanceof BlockItem item) {
            var b = item.getBlock();
            if (!(b instanceof EntityBlock) && !(b instanceof FallingBlock) && b != Blocks.CRAFTING_TABLE
                    && b.defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) { return BLOCKS; }
        }
        return null;
    }
    public static boolean validSelector(String id){
        return id!=null && (id.isEmpty() || byKey(id)!=null || (!id.startsWith("@") && net.minecraft.resources.Identifier.tryParse(id)!=null));
    }
}
