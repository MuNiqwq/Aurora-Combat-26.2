package dev.codex.middleclickpearl.effect;

import com.mojang.math.Transformation;
import dev.codex.middleclickpearl.AuroraClient;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Cosmetic objects exist only in ClientWorld. No entity or block packets are sent. */
public final class EffectEngine {
    private final Random random = new Random();
    public final LightTrail rodLight=new LightTrail(), snowLight=new LightTrail(), eggLight=new LightTrail();
    public boolean visible(){return rodLight.visible() || snowLight.visible() || eggLight.visible();}
    private final RodTrail trail=new RodTrail(this), snowTrail=new RodTrail(this), eggTrail=new RodTrail(this);

    public void projectileSpawned(net.minecraft.world.entity.projectile.Projectile entity) {
        setWorld((ClientLevel)entity.level());
        if(entity.getType()==net.minecraft.world.entity.EntityTypes.SNOWBALL)snowLight.track(entity,AuroraClient.config.snowTrail);
        else if(entity.getType()==net.minecraft.world.entity.EntityTypes.EGG)eggLight.track(entity,AuroraClient.config.eggTrail);
        if (entity.getType()==net.minecraft.world.entity.EntityTypes.SNOWBALL) snowTrail.track(entity,AuroraClient.config.snowTrail);
        else if (entity.getType()==net.minecraft.world.entity.EntityTypes.EGG) eggTrail.track(entity,AuroraClient.config.eggTrail);
    }
    private final List<Animation> active = new ArrayList<>();
    private final Map<UUID, Long> hidden = new HashMap<>();
    private final Set<UUID> cosmetics = new HashSet<>();
    private final Map<UUID, VisualPose> poses = new HashMap<>();
    private ClientLevel world;
    private int nextId = -2_000_000;
    private long ticks;
    private int particleBudget = 300;
    private long spawnedParticles;
    public long spawnedParticles() { return spawnedParticles; }
    public EffectStyle lastPlayedStyle() { return lastPlayedStyle; }
    private EffectStyle lastPlayedStyle;
    private EffectStyle previousRandom;

    public int activeCount() { return active.size(); }
    public boolean isHidden(UUID uuid) { return hidden.containsKey(uuid); }
    public boolean isCosmetic(UUID uuid) { return cosmetics.contains(uuid); }
    public VisualPose pose(UUID uuid) { return poses.get(uuid); }
    void pose(Entity entity, VisualPose pose) { poses.put(entity.getUUID(), pose); }
    ClientLevel world() { return world; }

    void remove(Entity entity) {
        poses.remove(entity.getUUID());
        cosmetics.remove(entity.getUUID());
        if (!entity.isRemoved()) { entity.discard(); }
    }

    private void setWorld(ClientLevel newWorld) {
        if (world != newWorld) { clear(); world = newWorld; }
    }

    public void clear() {
        for (Animation animation : active) { animation.dispose(); }
        active.clear();
        rodLight.clear();snowLight.clear();eggLight.clear();
        trail.clear();
        snowTrail.clear();
        eggTrail.clear();
        hidden.clear();
        cosmetics.clear();
        poses.clear();
    }

    private Animation menu;
    public void menuPreview(Minecraft client,EffectStyle style){
        stopMenu();
        var camera=client.gameRenderer.mainCamera();
        var dir=Vec3.directionFromRotation(camera.xRot(),camera.yRot());
        var at=camera.position().add(dir.scale(6)).add(0,-1.55,0);
        play(client,style,at,.65f,1.8f,null,client.player);
        menu=active.getLast();
        menu.preview=true;
    }
    public void stopMenu(){
        if(menu!=null && active.remove(menu))menu.dispose();
        menu=null;
    }
    public boolean menuActive(){return menu!=null && active.contains(menu);}
    public void markLatestPreview() { if (!active.isEmpty()) { active.getLast().preview = true; } }
    public void preview(Minecraft client) {
        if (client.level == null || client.player == null) { return; }
        Vec3 forward = client.player.getViewVector(1).scale(3.4);
        Vec3 position = client.player.position().add(forward.x, 0, forward.z);
        Animation previous = active.isEmpty() ? null : active.getLast();
        play(client, AuroraClient.config.style(), position, 0.65f, 1.8f, null, client.player);
        if (!active.isEmpty() && active.getLast() != previous) { active.getLast().preview = true; }
    }

    public void play(Minecraft client, EffectStyle style, Vec3 position,
                     float width, float height, UUID corpse) {
        play(client, style, position, width, height, corpse, null);
    }

    public void play(Minecraft client, EffectStyle style, Vec3 position,
                     float width, float height, UUID corpse, LivingEntity source) {
        play(client, style, position, width, height, corpse, source, false);
    }

    public void play(Minecraft client, EffectStyle style, Vec3 position,
                     float width, float height, UUID corpse, LivingEntity source, boolean announcementAudio) {
        setWorld(client.level);
        if (world == null || client.player == null || client.player.distanceToSqr(position) > 6400) { return; }
        if (style == EffectStyle.RANDOM) {
            var pool = AuroraClient.config.selectedEffects();
            if (pool.isEmpty()) { return; }
            EffectStyle selected;
            do { selected = pool.get(random.nextInt(pool.size())); } while (pool.size() > 1 && selected == previousRandom);
            style = selected;
            previousRandom = selected;
        }
        lastPlayedStyle = style;
        if (active.size() >= 6) { active.removeFirst().dispose(); }
        Animation animation = new Animation(style, position, Math.max(0.5, Math.min(width, 1.8)),
                Math.max(1.2, Math.min(height, 2.8)), source);
        active.add(animation);
        animation.announcementAudio = announcementAudio;
        animation.start();
        if (corpse != null && AuroraClient.config.hideCorpse) { hidden.put(corpse, ticks + 100); }
    }

    public void tick(Minecraft client) {
        setWorld(client.level);
        if (world == null || client.isPaused()) { return; }
        ticks++;
        rodLight.tick(client,AuroraClient.config.rodTrail);
        snowLight.tick(client,AuroraClient.config.snowTrail);
        eggLight.tick(client,AuroraClient.config.eggTrail);
        trail.tick(client,AuroraClient.config.rodTrail);
        snowTrail.tick(client,AuroraClient.config.snowTrail);
        eggTrail.tick(client,AuroraClient.config.eggTrail);
        particleBudget = 300;
        for (int i = active.size() - 1; i >= 0; i--) {
            Animation animation = active.get(i);
            animation.update();
            if (animation.finished()) { animation.dispose(); active.remove(i); }
        }
        hidden.entrySet().removeIf(entry -> ticks >= entry.getValue());
    }

    <T extends Entity> T add(T entity, Vec3 position) {
        while (world.getEntity(nextId) != null) { nextId--; }
        entity.setId(nextId--);
        entity.setPos(position);
        entity.setOldPosAndRot();
        entity.setSilent(true);
        entity.setNoGravity(true);
        entity.setInvulnerable(true);
        entity.noPhysics = true;
        world.addEntity(entity);
        cosmetics.add(entity.getUUID());
        return entity;
    }

    void particle(ParticleOptions type, Vec3 position, Vec3 velocity) {
        if (AuroraClient.config.intensity <= 0 || type.getType() == ParticleTypes.FLASH || particleBudget-- <= 0) { return; }
        spawnedParticles++;
        world.addParticle(type, true, true, position.x, position.y, position.z,
                velocity.x, velocity.y, velocity.z);
    }

    int count(int amount) { return Math.max(0, (int) Math.round(amount * AuroraClient.config.intensity)); }
    double rand(double range) { return (random.nextDouble() * 2 - 1) * range; }
    Vec3 randomVec(double range) { return new Vec3(rand(range), rand(range), rand(range)); }

    void burst(ParticleOptions type, Vec3 position, int amount, double spread, double speed) {
        for (int i = 0; i < count(amount); i++) {
            particle(type, position.add(randomVec(spread)), randomVec(speed));
        }
    }

    private final class Animation {
        final EffectStyle style;
        final Vec3 origin;
        final double width, height;
        final LivingEntity source;
        final double duration = dev.codex.middleclickpearl.config.RandomIntervals.sample((int)Math.round(AuroraClient.config.duration*100),AuroraClient.config.durationMaxPercent)/100.0;
        final List<Entity> entities = new ArrayList<>();
        final List<Part> parts = new ArrayList<>();
        int age;
        double oldTime = -1;
        boolean shattered;
        ImpactAnimation impact;
        boolean preview;
        boolean announcementAudio;

        Animation(EffectStyle style, Vec3 origin, double width, double height, LivingEntity source) {
            this.style = style;
            this.origin = origin;
            this.width = width;
            this.height = height;
            this.source = source;
        }

        double time() { return age / duration; }
        boolean crosses(double point) { return oldTime < point && time() >= point; }
        boolean finished() { return time() > style.ticks; }
        void dispose() {
            if (impact != null) { impact.dispose(); }
            for (Entity entity : entities) { remove(entity); }
        }

        void start() {
            if (style.isImpactStyle()) {
                impact = new ImpactAnimation(EffectEngine.this, style, origin, width, height, source);
                impact.start();
                return;
            }
            switch (style) {
                case LAVA -> {
                    statue(Blocks.MAGMA_BLOCK.defaultBlockState());

                    burst(ParticleTypes.FLAME, origin.add(0, 0.8, 0), 42, 0.6, 0.08);
                }
                case ICE -> {
                    statue(Blocks.BLUE_ICE.defaultBlockState());
                    block(Blocks.ICE.defaultBlockState(), new Vec3(0, height / 2, 0),
                            new Vector3f((float) (width * 1.65), (float) (height * 1.08), (float) (width * 1.15)), Vec3.ZERO);

                }
                default -> { }
            }
        }

        Part block(BlockState state, Vec3 offset, Vector3f scale, Vec3 velocity) {
            VisualBlock display = add(new VisualBlock(world, state), origin.add(offset));
            Part part = new Part(display, offset, new Vector3f(scale), velocity, random.nextDouble() * Math.PI * 2);
            part.transform(1, 0);
            entities.add(display);
            parts.add(part);
            return part;
        }

        void statue(BlockState state) {
            double w = width * 1.35, h = height;
            block(state, new Vec3(0, h * .88, 0), size(w * .62, h * .24, w * .62), randomVec(.15));
            block(state, new Vec3(0, h * .59, 0), size(w * .78, h * .38, w * .42), randomVec(.2));
            for (int side : new int[]{-1, 1}) {
                block(state, new Vec3(side * w * .55, h * .57, 0), size(w * .27, h * .43, w * .4),
                        new Vec3(side * .55, .35, rand(.3)));
                block(state, new Vec3(side * w * .22, h * .20, 0), size(w * .34, h * .4, w * .43),
                        new Vec3(side * .4, .22, rand(.3)));
            }
        }

        Vector3f size(double x, double y, double z) { return new Vector3f((float) x, (float) y, (float) z); }

        void update() {
            double t = time();
            if (impact != null) { impact.update(t); oldTime = t; age++; return; }
            switch (style) {
                case LAVA -> lava(t);
                case ICE -> ice(t);
                default -> { }
            }
            oldTime = t;
            age++;
        }

        void lava(double t) {
            double d = Math.max(0, t - 10);
            for (Part part : parts) {
                Vec3 at = origin.add(part.offset).add(part.velocity.x * d * .06,
                        Math.max(-part.offset.y + .08, part.velocity.y * d * .08 - d * d * .007),
                        part.velocity.z * d * .07);
                part.entity.setPos(at);
                double shrink = t < 34 ? 1 : Math.max(.01, 1 - (t - 34) / 26);
                part.transform(shrink, (float) (d * .045));
                if (age % 3 == 0 && t < 48) {
                    particle(ParticleTypes.DRIPPING_LAVA, at, Vec3.ZERO);
                    particle(ParticleTypes.FLAME, at.add(randomVec(.2)), new Vec3(0, .03, 0));
                }
            }
            if (crosses(27)) {

                burst(ParticleTypes.LAVA, origin.add(0, .12, 0), 35, .7, .1);
                burst(ParticleTypes.SMOKE, origin.add(0, .2, 0), 28, .7, .05);
            }

        }

        void ice(double t) {

            if (crosses(22)) {
                shattered = true;
                for (Part part : parts) { part.entity.discard(); }
                parts.clear();
                for (int i = 0; i < 22; i++) {
                    Vec3 offset = new Vec3(rand(width * .65), .2 + random.nextDouble() * height, rand(width * .55));
                    double s = .12 + random.nextDouble() * .19;
                    Vec3 velocity = new Vec3(offset.x * .16 + rand(.025), .09 + random.nextDouble() * .11,
                            offset.z * .16 + rand(.025));
                    block(Blocks.BLUE_ICE.defaultBlockState(), offset, size(s, s, s), velocity);
                }

                burst(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                        origin.add(0, height / 2, 0), 110, .65, .25);
                burst(ParticleTypes.SNOWFLAKE, origin.add(0, 1, 0), 60, .6, .18);
            }
            if (shattered) {
                double d = t - 22;
                for (Part part : parts) {
                    part.entity.setPos(origin.add(part.offset).add(part.velocity.scale(d)).add(0, -.006 * d * d, 0));
                    part.transform(t < 48 ? 1 : Math.max(.01, 1 - (t - 48) / 22), (float) (d * .15));
                }
            }
        }

    }

    private record Part(VisualBlock entity, Vec3 offset, Vector3f scale, Vec3 velocity, double phase) {
        void transform(double factor, float spin) {
            Vector3f scaled = new Vector3f(scale).mul((float) factor);
            Quaternionf rotation = new Quaternionf().rotateXYZ(spin, spin * .73f, spin * .45f);
            Vector3f translation = rotation.transform(new Vector3f(scaled).mul(-.5f));
            entity.setTransformation(new Transformation(translation, rotation, scaled, new Quaternionf()));
        }
    }

    private static final class VisualBlock extends Display.BlockDisplay {
        VisualBlock(ClientLevel world, BlockState state) {
            super(net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY, world);
            setBlockState(state);
            setBrightnessOverride(new Brightness(15, 15));
            setViewRange(1.5f);
            setPosRotInterpolationDuration(1);
        }
        @Override public boolean isPickable() { return false; }
        @Override public boolean isAttackable() { return false; }
    }

    /** Tick without vanilla lightning logic: no fires, global flashes or uncontrolled thunder. */
    public void bedLightning(ClientLevel current,Vec3 at) {
        setWorld(current);
        var bolt=add(new VisualBolt(current),at);
        cosmetics.remove(bolt.getUUID());
    }

    private static final class VisualBolt extends LightningBolt {
        VisualBolt(ClientLevel world) { super(net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT, world); setVisualOnly(true); }
        @Override public void tick() { if (++tickCount > 5) { discard(); } }
        @Override public boolean isPickable() { return false; }
    }

}
