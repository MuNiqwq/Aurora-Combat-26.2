package dev.codex.middleclickpearl.effect;

import com.mojang.authlib.GameProfile;
import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Short, staged impacts. Every object is a temporary, non-interactive client-side visual. */
final class ImpactAnimation {
    private final EffectEngine fx;
    private final EffectStyle style;
    private final Vec3 origin;
    private final double width, height;
    private final LivingEntity source;
    private final List<Entity> entities = new ArrayList<>();
    private final List<Display> displays = new ArrayList<>();
    private final List<VisualGuardian> guardians = new ArrayList<>();
    private final List<Shard> shards = new ArrayList<>();
    private LivingEntity echo;
    private double last = -1;
    private float viewYaw;

    private record Shard(Display entity, Vec3 start, Vec3 velocity, double size) { }

    ImpactAnimation(EffectEngine fx, EffectStyle style, Vec3 origin, double width, double height, LivingEntity source) {
        this.fx = fx; this.style = style; this.origin = origin;
        this.width = width; this.height = height; this.source = source;
        var player = Minecraft.getInstance().player;
        viewYaw = player == null ? 0 : player.getYRot();
    }

    private Vec3 center() { return origin.add(0, height * .52, 0); }
    private double clamp(double n) { return Math.max(0, Math.min(1, n)); }
    private boolean at(double t, double point) { return last < point && t >= point; }
    private float f(double value) { return (float) value; }
    private Vector3f size(double x, double y, double z) { return new Vector3f(f(x), f(y), f(z)); }

    private <T extends Entity> T spawn(T entity, Vec3 position) {
        fx.add(entity, position); entities.add(entity); return entity;
    }

    private Display.BlockDisplay block(BlockState state, Vec3 position, Vector3f dimensions) {
        var display = new Display.BlockDisplay(net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY, fx.world());
        display.setBlockState(state); setup(display); spawn(display, position);
        transform(display, dimensions, new Quaternionf()); displays.add(display); return display;
    }

    private void setup(Display display) {
        display.setBrightnessOverride(new Brightness(15, 15)); display.setViewRange(1.5f); display.setPosRotInterpolationDuration(1);
    }

    private void transform(Display display, Vector3f scale, Quaternionf rotation) {
        Vector3f translation = display instanceof Display.ItemDisplay ? new Vector3f()
                : rotation.transform(new Vector3f(scale).mul(-.5f));
        display.setTransformation(new Transformation(translation, rotation, scale, new Quaternionf()));
    }

    private Display.ItemDisplay sword(Vec3 position) {
        var sword = new Display.ItemDisplay(net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY, fx.world());
        sword.setItemStack(new ItemStack(Items.NETHERITE_SWORD)); sword.setItemTransform(ItemDisplayContext.NONE);
        setup(sword); spawn(sword, position); displays.add(sword); return sword;
    }

    private Vec3 plane(double x, double y, double forward) {
        double angle = Math.toRadians(viewYaw);
        return center().add(Math.cos(angle) * x - Math.sin(angle) * forward, y,
                Math.sin(angle) * x + Math.cos(angle) * forward);
    }

    private void beam(Display display, Vec3 a, Vec3 b, double thickness) {
        Vec3 d = b.subtract(a);
        display.setPos(a.lerp(b, .5));
        Quaternionf rotation = new Quaternionf().rotationTo(new Vector3f(0, 1, 0),
                new Vector3f(f(d.x), f(d.y), f(d.z)).normalize());
        transform(display, size(thickness, Math.max(.001, d.length()), thickness), rotation);
    }

    private void cloneEnemy() {
        if (source == null) { return; }
        Entity copy;
        if (source instanceof AbstractClientPlayer player) { copy = new VisualPlayer(fx.world(), player.getSkin()); }
        else { copy = source.getType().create(fx.world(), EntitySpawnReason.COMMAND); }
        if (!(copy instanceof LivingEntity living)) { return; }
        echo = living;
        if (living instanceof Mob mob) { mob.setNoAi(true); }
        living.setHealth(living.getMaxHealth());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            living.setItemSlot(slot, source.getItemBySlot(slot).copy());
        }
        living.setYRot(source.getYRot()); living.setYBodyRot(source.getVisualRotationYInDegrees());
        spawn(living, origin); fx.pose(living, new VisualPose(1, source.getYRot(), 0));
    }

    private void echo(Vec3 position, double scale, double yaw, double pitch) {
        if (echo == null) { return; }
        echo.setPos(position); echo.setDeltaMovement(Vec3.ZERO);
        fx.pose(echo, new VisualPose(f(Math.max(.001, scale)), f(yaw), f(pitch)));
    }

    void start() {
        switch (style) {
            case GUARDIANS -> {
                var anchor = spawn(new VisualAnchor(fx.world()), origin.add(0, .2, 0));
                anchor.setInvisible(true);
                for (int i = 0; i < 4; i++) {
                    double a = Math.PI * 2 * i / 4;
                    guardians.add(spawn(new VisualGuardian(fx.world(), anchor), origin.add(Math.cos(a) * 1.5, 1.0, Math.sin(a) * 1.5)));
                }

            }
            case METEOR -> {
                block(Blocks.MAGMA_BLOCK.defaultBlockState(), origin.add(-5, 8, 0), size(1.1, 1.1, 1.1));
                block(Blocks.OBSIDIAN.defaultBlockState(), origin.add(-5, 8, 0), size(.8, .8, .8));

            }
            default -> { }
        }
    }

    void update(double t) {
        switch (style) {
            case GUARDIANS -> guardians(t);
            case METEOR -> meteor(t);
            default -> { }
        }
        last = t;
    }

    // Stage implementations below keep their impact within the first second.
    private void guardians(double t) {
        double radius = 1.45 - clamp(t / 27) * .15;
        for (int i = 0; i < guardians.size(); i++) {
            VisualGuardian guardian = guardians.get(i);
            double a = i * Math.PI / 2 + t * .045;
            guardian.setPos(origin.add(Math.cos(a) * radius, .95 + Math.sin(t * .17 + i) * .12, Math.sin(a) * radius));
            guardian.firing = t >= 9 && t < 25;
            Vec3 direction = center().subtract(guardian.position());
            // Minecraft yaw 0 faces +Z, so atan2(-dx, dz) faces the target.
            float yaw = f(Math.toDegrees(Math.atan2(-direction.x, direction.z)));
            guardian.setYRot(yaw); guardian.setYBodyRot(yaw); guardian.setYHeadRot(yaw);
            double modelScale = t < 5 ? .15 + t * .06 : t < 27 ? .45 : Math.max(.001, .45 * (36 - t) / 9);
            fx.pose(guardian, new VisualPose(f(modelScale), yaw, 0));
        }

    }

    private void meteor(double t) {
        double p = clamp(t / 10);
        Vec3 at = origin.add(-5 * (1 - p), .55 + 7.5 * (1 - p * p), .5 * (1 - p));
        for (int i = 0; i < 2; i++) {
            Display body = displays.get(i);
            body.setPos(at.add(i * .25, i * .13, 0));
            double s = (i == 0 ? 1.2 : .8) * (t < 10 ? 1 : Math.max(.001, 1 - (t - 10) / 4));
            transform(body, size(s, s, s), new Quaternionf().rotateXYZ(f(t * .13), f(t * .09), f(t * .1)));
        }
        if (t < 12) { fx.burst(ParticleTypes.FLAME, at, 11, .45, .04); fx.burst(ParticleTypes.SMOKE, at, 5, .4, .05); }
        if (at(t, 10)) {

            fx.burst(ParticleTypes.LAVA, origin.add(0, .2, 0), 38, .8, .12);
            debris(Blocks.BLACKSTONE.defaultBlockState(), 14, .15);
        }
        moveShards(t - 10);
    }

    private void debris(BlockState state, int count, double velocity) {
        for (int i = 0; i < count; i++) {
            double s = .1 + Math.abs(fx.rand(.16));
            Vec3 start = origin.add(fx.rand(.6), .12, fx.rand(.6));
            var piece = block(state, start, size(s, s, s));
            shards.add(new Shard(piece, start, new Vec3(fx.rand(velocity), .12 + Math.abs(fx.rand(.1)), fx.rand(velocity)), s));
        }
    }

    private void moveShards(double t) {
        if (t < 0) { return; }
        for (Shard shard : shards) {
            shard.entity.setPos(shard.start.add(shard.velocity.scale(t)).add(0, -.009 * t * t, 0));
            double s = shard.size * Math.max(.001, 1 - t / 22);
            transform(shard.entity, size(s, s, s), new Quaternionf().rotateXYZ(f(t * .15), f(t * .1), f(t * .12)));
        }
    }

    void dispose() { for (Entity entity : entities) { fx.remove(entity); } }

    private static final class VisualPlayer extends RemotePlayer {
        private final PlayerSkin skin;
        VisualPlayer(ClientLevel world, PlayerSkin skin) { super(world, new GameProfile(UUID.randomUUID(), "AuroraEcho")); this.skin = skin; }
        @Override public PlayerSkin getSkin() { return skin == null ? super.getSkin() : skin; }
        @Override public void tick() { tickCount++; }
    }

    private static final class VisualGuardian extends Guardian {
        final LivingEntity target;
        boolean firing;
        VisualGuardian(ClientLevel world, LivingEntity target) { super(net.minecraft.world.entity.EntityTypes.GUARDIAN, world); this.target = target; }
        @Override public void tick() { tickCount++; }
        @Override public boolean hasActiveAttackTarget() { return firing; }
        @Override public LivingEntity getActiveAttackTarget() { return firing ? target : null; }
        @Override public float getAttackAnimationScale(float delta) { return .95f; }
        @Override public float getClientSideAttackTime() { return tickCount; }
        @Override public boolean isPickable() { return false; }
        @Override public boolean isPushable() { return false; }
    }

    private static final class VisualAnchor extends ArmorStand {
        VisualAnchor(ClientLevel world) { super(net.minecraft.world.entity.EntityTypes.ARMOR_STAND, world); }
        @Override public void tick() { tickCount++; }
        @Override public boolean isPickable() { return false; }
        @Override public boolean isAttackable() { return false; }
        @Override public boolean isPushable() { return false; }
    }
}
