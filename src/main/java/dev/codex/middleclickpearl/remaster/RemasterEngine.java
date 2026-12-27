package dev.codex.middleclickpearl.remaster;

import dev.codex.middleclickpearl.AuroraClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Pure render data: no particles, vanilla models, cosmetic entities or world changes. */
public final class RemasterEngine {
    public static final class Finish {
        public final RemasterStyle style;
        public final Vec3 origin;
        public final float yaw, height, width, scale, duration;
        public final boolean preview, announcementAudio;
        public int age;
        net.minecraft.resources.Identifier texture;
        boolean slim;
        public void skin(net.minecraft.world.entity.player.PlayerSkin skin){
            texture=skin.body().texturePath();
            slim=skin.model()==net.minecraft.world.entity.player.PlayerModelType.SLIM;
        }
        Finish(RemasterStyle style, Vec3 origin, float width, float height, float yaw, boolean preview, boolean announcementAudio) {
            this.style = style; this.origin = origin; this.width = width; this.height = height; this.yaw = yaw;
            this.preview = preview; this.announcementAudio = announcementAudio;
            scale = (float)AuroraClient.config.remasterScale; duration = preview ? (float)AuroraClient.config.remasterDuration : dev.codex.middleclickpearl.config.RandomIntervals.sample((int)Math.round(AuroraClient.config.remasterDuration*100),AuroraClient.config.remasterDurationMaxPercent)/100f;
        }
        public float progress(float delta) { return Math.clamp((age + delta) / (duration * style.ticks), 0, 1); }
    }
    private final List<Finish> active = new ArrayList<>();
    private final Map<UUID, Integer> hidden = new HashMap<>();
    private ClientLevel world;
    private int ticks;
    private RemasterStyle previous;
    private long played;
    public List<Finish> active() { return List.copyOf(active); }
    public int activeCount() { return active.size(); }
    public long playedCount() { return played; }
    public boolean isHidden(UUID id) { return hidden.containsKey(id); }
    public void clear() { active.clear(); hidden.clear(); }
    private void world(ClientLevel value) { if (world != value) { clear(); world = value; previous = null; } }
    public void tick(Minecraft client) {
        world(client.level);
        if (world == null || client.isPaused()) { return; }
        ticks++;
        while (active.size() > AuroraClient.config.remasterMaxActive) { active.removeFirst(); }
        for(var finish:active)finish.age++;
        active.removeIf(f -> f.age > f.duration * f.style.ticks);
        hidden.entrySet().removeIf(e -> ticks >= e.getValue());
    }
    public void preview(Minecraft client) {
        if (client.player == null || client.level == null) { return; }
        var forward = client.player.getViewVector(1); var at = client.player.position().add(forward.x * 5, 0, forward.z * 5);
        play(client, AuroraClient.config.remasterStyle(), at, .65f, 1.8f, null, client.player, true, false);
    }
    public void kill(Minecraft c, Vec3 at, float width, float height, UUID corpse, LivingEntity source, boolean announcementAudio) {
        RemasterStyle style = AuroraClient.config.remasterStyle();
        if (AuroraClient.config.remasterRandom) {
            var pool = AuroraClient.config.selectedRemasters(); if (pool.isEmpty()) { return; }
            var choices = pool.size() > 1 ? pool.stream().filter(s -> s != previous).toList() : pool;
            style = choices.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(choices.size())); previous = style;
        }
        play(c, style, at, width, height, corpse, source, false, announcementAudio);
    }
    public void play(Minecraft c, RemasterStyle style, Vec3 at, float width, float height, UUID corpse, LivingEntity source, boolean preview, boolean announcementAudio) {
        world(c.level);
        if (RemasterRenderer.failure() != null || world == null || c.player == null || c.player.distanceToSqr(at) > Math.pow(AuroraClient.config.remasterRange, 2)) { return; }
        while (active.size() >= AuroraClient.config.remasterMaxActive) { active.removeFirst(); }
        active.add(new Finish(style, at, Math.clamp(width, .4f, 1.2f), Math.clamp(height, 1.2f, 2.5f), source == null ? 0 : source.getYRot(), preview, announcementAudio));
        if(style.actor()){
            var f=active.getLast();
            if(source instanceof net.minecraft.client.player.AbstractClientPlayer player)f.skin(player.getSkin());
            else f.texture=net.minecraft.client.resources.DefaultPlayerSkin.getDefaultTexture();
        }
        played++;
        if (corpse != null && AuroraClient.config.hideCorpse) { hidden.put(corpse, ticks + Math.round(style.ticks * active.getLast().duration) + 4); }
    }
}
