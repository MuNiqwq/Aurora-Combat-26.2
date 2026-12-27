package dev.codex.middleclickpearl.effect;

import static dev.codex.middleclickpearl.config.RandomIntervals.sample;
import dev.codex.middleclickpearl.AuroraClient;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class KillTracker {
    private static final class Hit {
        int retention, signalWindow, signalDelay;
        final UUID uuid;
        final String name;
        final boolean player;
        final float width, height;
        net.minecraft.world.entity.player.PlayerSkin skin;
        LivingEntity source;
        int entityId, fallingSamples;
        long tick, lowAt = -1000, recoveredAt = -1000, teleportedAt = -1000, removedAt = -1;
        boolean confirmed, voidCandidate, wasInvisible, wasSpectator;
        long damageAt = -1000, invisibleAt = -1000, spectatorAt = -1000, teleportCandidateAt = -1000;
        Vec3 origin, position, lowPosition;
        float health;

        Hit(LivingEntity target, long now) {
            uuid = target.getUUID(); name = target.getName().getString(); player = target instanceof Player;
            width = target.getBbWidth(); height = target.getBbHeight(); source = target; entityId = target.getId();
            origin = position = lowPosition = target.position(); health = target.getHealth(); tick = now;
            wasInvisible = target.isInvisible(); wasSpectator = target.isSpectator();
            if (health <= 6) { lowAt = now; }
        }
    }
    private record Played(long tick, int entityId, int retention) { }
    private final Map<UUID, Hit> hits = new HashMap<>();
    private final Map<UUID, Played> played = new HashMap<>();
    private final Map<UUID, Long> pearlAt = new HashMap<>();
    private String lastFinish;
    private final ArrayDeque<String> diagnostics = new ArrayDeque<>();
    private ClientLevel world;
    private long ticks;
    private String lastUnmatched = "";
    private UUID victoryTarget;
    private long victoryAt = -1000, defeatedAt = -1000;

    private boolean ready(Minecraft client) {
        if (world != client.level) {
            world = client.level; hits.clear(); played.clear(); diagnostics.clear(); lastUnmatched = "";
            victoryTarget = null; victoryAt = defeatedAt = -1000;
            pearlAt.clear(); lastFinish = null;
        }
        return world != null && client.player != null;
    }

    private void note(String text) {
        if (diagnostics.size() >= 24) { diagnostics.removeFirst(); }
        diagnostics.addLast("[" + ticks + "] " + text);
    }
    public String diagnostics() {
        return "Aurora Combat · 击杀判定\n归属窗口=" + AuroraClient.config.killWindow + "秒，严格="
                + AuroraClient.config.strictAttribution + "，消息=" + AuroraClient.config.serverKillMessages
                + "，竞技场=" + AuroraClient.config.arenaCompatibility + "\n" + String.join("\n", diagnostics);
    }
    public int pendingCount() { return hits.size(); }

    private void record(LivingEntity target, boolean confirmed) {
        Played previous = played.get(target.getUUID());
        if (previous != null) {
            // Fresh contact with a living respawn starts a new life, even with the same UUID.
            if (!target.isAlive() || (target.getId() == previous.entityId && ticks - previous.tick < 8)) { return; }
            played.remove(target.getUUID());
        }
        Hit hit = hits.get(target.getUUID());
        if (hit == null) {
            if (hits.size() >= 256) { return; }
            hit = new Hit(target, ticks); hits.put(hit.uuid, hit); note("记录攻击：" + hit.name);
        }
        if (confirmed && !hit.confirmed) { note("服务器确认本玩家伤害：" + hit.name); }
        var timing=AuroraClient.config;
        hit.retention=Math.ceilDiv(sample((int)Math.round(timing.killWindow*1000),timing.killWindowMax),50);
        hit.signalWindow=Math.ceilDiv(sample((int)Math.round(timing.arenaSignalWindow*1000),timing.arenaSignalWindowMax),50);
        hit.signalDelay=Math.ceilDiv(sample(timing.arenaSignalDelay,timing.arenaSignalDelayMax),50);
        if(target instanceof net.minecraft.client.player.AbstractClientPlayer p)hit.skin=p.getSkin();
        hit.confirmed |= confirmed; hit.tick = ticks; hit.entityId = target.getId(); hit.source = target; hit.removedAt = -1;
        if (confirmed) { hit.damageAt = ticks; }
        hit.origin = target.position();
    }

    public void attack(Minecraft client, Entity target) {
        if (ready(client) && target instanceof LivingEntity living && target != client.player && living.isAlive()) { record(living, false); }
    }
    public void damage(Minecraft client, ClientboundDamageEventPacket packet) {
        if (!ready(client)) { return; }
        Entity target = world.getEntity(packet.entityId());
        if (!(target instanceof LivingEntity living) || target == client.player) { return; }
        Entity attacker = packet.getSource(world).getEntity();
        if (attacker == client.player) {
            dev.codex.middleclickpearl.remaster.HitEffects.hit(living);
            record(living, true);
        }
        else if (attacker != null && hits.remove(target.getUUID()) != null) { note("其他人补刀，取消归属：" + living.getName().getString()); }
        // Environmental damage (including void damage) preserves the previous attacker.
    }

    private boolean eligible(Hit hit, boolean explicitServerKill) {
        return ticks - hit.tick <= hit.retention && (explicitServerKill || !AuroraClient.config.strictAttribution || hit.confirmed);
    }
    private void finish(Minecraft client, Hit hit, String reason, boolean explicitServerKill, Vec3 at) {
        if (!hits.containsKey(hit.uuid) || !eligible(hit, explicitServerKill)) { return; }
        hits.remove(hit.uuid); played.put(hit.uuid, new Played(ticks, hit.entityId, hit.retention));
        if (hit.uuid.equals(victoryTarget)) { victoryTarget = null; }
        note("击杀触发（" + reason + "）：" + hit.name);
        var config = AuroraClient.config;
        boolean announced = config.announcementEnabled && (!config.announcementPlayersOnly || hit.player);
        if (announced) { AuroraClient.ANNOUNCEMENTS.kill(client, hit.name); }
        if (config.effectsEnabled && (!config.playersOnly || hit.player)) {
            UUID corpse = hit.source.isDeadOrDying() ? hit.uuid : null;
            boolean audio = announced && config.announcementSoundEnabled && config.announcementVolume > 0;
            FinishChoice choice = config.currentFinish();
            if (config.finishRandom) {
                var pool = config.selectedFinishes(); if (pool.isEmpty()) { return; }
                var candidates = pool.size() > 1 ? pool.stream().filter(c -> !c.id().equals(lastFinish)).toList() : pool;
                choice = candidates.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(candidates.size()));
                lastFinish = choice.id();
            }
            long before=AuroraClient.REMASTERS.playedCount();
            choice.play(client, at, hit.width, hit.height, corpse, hit.source, audio);
            if(hit.skin!=null && before!=AuroraClient.REMASTERS.playedCount())AuroraClient.REMASTERS.active().getLast().skin(hit.skin);
        }
    }
    private Vec3 resultPosition(Minecraft client, Hit hit) {
        // Void results often arrive after the victim has fallen beyond render distance.
        return hit.position.y < hit.origin.y - 12 || client.player.distanceToSqr(hit.position) > 6400 ? hit.origin : hit.position;
    }
    public void death(Minecraft client, Entity entity) {
        if (!ready(client) || !(entity instanceof LivingEntity) || entity == client.player) { return; }
        Hit hit = hits.get(entity.getUUID());
        if (hit != null && hit.entityId == entity.getId()) {
            hit.position = entity.position(); finish(client, hit, "死亡事件", false, resultPosition(client, hit));
        }
    }

    public void serverMessage(Minecraft client, Component text, boolean personal) {
        if (!ready(client) || !AuroraClient.config.serverKillMessages || text == null) { return; }
        String self = client.player.getName().getString();
        String sample = KillMessageMatcher.plain(text.getString());
        if (sample.length() > 4096) { return; }
        if (personal && KillMessageMatcher.defeat(text)) {
            defeatedAt = ticks; victoryTarget = null; note("失败 / 平局提示，暂停竞技场推断");
        }
        for (Hit hit : new ArrayList<>(hits.values())) {
            if (ticks - hit.tick > hit.retention) { continue; }
            var result = KillMessageMatcher.match(text, hit.name, self, personal);
            if (result != KillMessageMatcher.Result.NONE) {
                note("服务器结果：" + sample.substring(0, Math.min(200, sample.length())));
            } else if (!sample.equals(lastUnmatched) && KillMessageMatcher.mentions(sample, hit.name)
                    && sample.matches("(?is).*(击杀|击败|死亡|虚空|淘汰|killed|slain|eliminated|void).*")) {
                lastUnmatched = sample; note("待适配结果：" + sample.substring(0, Math.min(200, sample.length())));
            }
            if (result == KillMessageMatcher.Result.OTHER) {
                hits.remove(hit.uuid); if (hit.uuid.equals(victoryTarget)) { victoryTarget = null; }
                note("消息确认其他击杀者：" + hit.name);
            }
            else if (result == KillMessageMatcher.Result.MINE || result == KillMessageMatcher.Result.DEATH) {
                finish(client, hit, "服务器结果消息", result == KillMessageMatcher.Result.MINE, resultPosition(client, hit));
            }
        }
        if (personal && AuroraClient.config.arenaCompatibility && !AuroraClient.config.strictAttribution
                && KillMessageMatcher.victory(text)) {
            var opponents = hits.values().stream().filter(hit -> hit.player && eligible(hit, false)).toList();
            if (opponents.size() == 1) {
                victoryTarget = opponents.getFirst().uuid; victoryAt = ticks;
                note("胜利提示，等待唯一对手回场 / 离场：" + opponents.getFirst().name);
            }
        }
    }

    private LivingEntity find(Hit hit) {
        Entity entity = world.getEntity(hit.entityId);
        if (entity instanceof LivingEntity living && entity.getUUID().equals(hit.uuid)) { return living; }
        if (hit.player) { for (var player : world.players()) { if (player.getUUID().equals(hit.uuid)) { return player; } } }
        return null;
    }
    private boolean spectator(Minecraft c, Hit hit, LivingEntity entity) {
        var network = c.getConnection();
        var entry = network == null ? null : network.getPlayerInfo(hit.uuid);
        return entry != null && entry.getGameMode() == GameType.SPECTATOR || entity != null && entity.isSpectator();
    }
    private boolean stateReset(Minecraft c, Hit hit, LivingEntity entity, boolean victory) {
        var cfg = AuroraClient.config;
        long window = hit.signalWindow;
        boolean recent = ticks - hit.tick <= window;
        boolean evidence = ticks - hit.damageAt <= window || ticks - hit.lowAt <= Math.min(40,window);
        long opponents = hits.values().stream().filter(h -> h.player && ticks - h.tick <= window
                && (ticks - h.damageAt <= window || ticks - h.lowAt <= 40)).count();
        boolean sole = opponents == 1;
        boolean spec = spectator(c,hit,entity);
        if (spec && !hit.wasSpectator) { hit.spectatorAt = ticks; note("对手进入观察者：" + hit.name); }
        if (!spec) { hit.spectatorAt = -1000; }
        hit.wasSpectator = spec;
        if (cfg.arenaSpectatorKills && recent && (evidence || victory) && hit.spectatorAt > -1000
                && ticks-hit.spectatorAt >= 2) {
            finish(c,hit,"交战后进入观察者（竞技场补判）",false,hit.origin); return true;
        }
        if (entity == null) {
            var network = c.getConnection();
            boolean listed = network != null && network.getPlayerInfo(hit.uuid) != null;
            if (cfg.arenaVanishKills && recent && evidence && sole && listed && hit.removedAt >= 0
                    && ticks-hit.removedAt >= Math.max(12,hit.signalDelay)
                    && c.player.distanceToSqr(hit.position) <= 144 && !pearlAt.containsKey(hit.uuid)) {
                finish(c,hit,"确认交战后近距隐藏且仍在列表（竞技场补判）",false,hit.origin); return true;
            }
            return false;
        }
        boolean invisible = entity.isInvisible();
        if (invisible && !hit.wasInvisible) { hit.invisibleAt = ticks; note("对手隐身，等待状态稳定：" + hit.name); }
        if (!invisible) { hit.invisibleAt = -1000; }
        hit.wasInvisible = invisible;
        boolean potion = entity.hasEffect(MobEffects.INVISIBILITY);
        boolean moved = entity.position().distanceToSqr(hit.origin) >= cfg.arenaTeleportDistance*cfg.arenaTeleportDistance;
        boolean legitimateTravel = pearlAt.containsKey(hit.uuid) && ticks-pearlAt.get(hit.uuid) <= 120
                || entity.getMainHandItem().is(Items.CHORUS_FRUIT) || entity.getOffhandItem().is(Items.CHORUS_FRUIT)
                || entity.isPassenger() || entity.isFallFlying();
        if (cfg.arenaInvisibleKills && recent && evidence && sole && !legitimateTravel && !potion
                && hit.invisibleAt > -1000 && ticks-hit.invisibleAt >= hit.signalDelay) {
            finish(c,hit,"确认交战后无药水隐身（竞技场补判）",false,hit.origin); return true;
        }
        if (moved && ticks-hit.teleportedAt <= 20) {
            if (hit.teleportCandidateAt < 0) { hit.teleportCandidateAt = ticks; note("对手远距传送，等待稳定：" + hit.name); }
        } else if (!moved) { hit.teleportCandidateAt = -1000; }
        if (cfg.arenaTeleportKills && recent && evidence && sole && !legitimateTravel && moved
                && hit.teleportCandidateAt > -1000 && ticks-hit.teleportCandidateAt >= hit.signalDelay
                && entity.distanceToSqr(c.player) >= 144) {
            finish(c,hit,"确认交战后远距回场（竞技场补判）",false,hit.origin); return true;
        }
        return false;
    }
    public void tick(Minecraft client) {
        if (!ready(client) || client.isPaused()) { return; }
        ticks++;
        if (!client.player.isAlive() || client.player.isSpectator()) { defeatedAt = ticks; victoryTarget = null; }
        if (!hits.isEmpty()) {
            for (var entity : world.entitiesForRendering()) {
                if (entity instanceof ThrownEnderpearl pearl && pearl.getOwner() != null && hits.containsKey(pearl.getOwner().getUUID())) {
                    pearlAt.put(pearl.getOwner().getUUID(),ticks);
                }
            }
        }
        pearlAt.entrySet().removeIf(e -> ticks-e.getValue() > 120);
        for (Hit hit : new ArrayList<>(hits.values())) {
            if (ticks - hit.tick > hit.retention) { hits.remove(hit.uuid); continue; }
            LivingEntity entity = find(hit);
            boolean arena = AuroraClient.config.arenaCompatibility && !AuroraClient.config.strictAttribution && hit.player
                    && ticks - defeatedAt > 40;
            boolean victory = arena && hit.uuid.equals(victoryTarget) && ticks - victoryAt <= 30;
            if (arena && stateReset(client,hit,entity,victory)) { continue; }
            if (entity == null) {
                if (hit.removedAt < 0) { hit.removedAt = ticks; note("目标离开视野，保留归属：" + hit.name); }
                if (hit.source.isDeadOrDying()) { finish(client, hit, "离开视野后的死亡", false, resultPosition(client, hit)); }
                else if (victory && ticks - hit.removedAt <= 40) { finish(client, hit, "胜利提示与唯一对手离场", false, hit.origin); }
                else if (arena && hit.voidCandidate && ticks - hit.removedAt >= 12) {
                    finish(client, hit, "连续深坠后离场（竞技场补判）", false, hit.origin);
                }
                continue;
            }
            Vec3 position = entity.position();
            float health = entity.getHealth();
            boolean replacement = entity.getId() != hit.entityId;
            // Remote player teleports may interpolate over several ticks; correlate the reset signals.
            if (position.distanceToSqr(hit.position) >= 16 || replacement) { hit.teleportedAt = ticks; }
            boolean recovered = ticks - hit.lowAt <= 40 && health >= entity.getMaxHealth() * .75 && health - hit.health >= 6;
            if (recovered) { hit.recoveredAt = ticks; }
            boolean arenaReset = ticks - hit.recoveredAt <= 20 && ticks - hit.teleportedAt <= 20
                    && ticks - hit.tick <= 40 && (replacement || position.distanceToSqr(hit.lowPosition) >= 144);
            boolean voidReset = hit.fallingSamples >= 3 && hit.position.y <= hit.origin.y - 12 && position.y - hit.position.y >= 4;
            boolean victoryReset = victory && ticks - hit.teleportedAt <= 20
                    && (replacement || position.distanceToSqr(hit.origin) >= 144);
            if (arena && (arenaReset || voidReset || victoryReset)) {
                finish(client, hit, victoryReset ? "胜利提示与唯一对手回场" : voidReset ? "坠落后回场（竞技场补判）" : "低血量后回血并传送（竞技场补判）", false,
                        voidReset || victoryReset ? hit.origin : hit.lowPosition);
                continue;
            }
            double dy = position.y - hit.position.y;
            hit.fallingSamples = dy < -.25 && dy > -12 ? hit.fallingSamples + 1 : 0;
            hit.voidCandidate = hit.fallingSamples >= 3 && (position.y <= hit.origin.y - 32 || position.y < world.getMinY() - 16);
            if (health <= 6 && hit.health > 6) { hit.lowPosition = position; }
            hit.position = position; hit.health = health; hit.source = entity; hit.entityId = entity.getId(); hit.removedAt = -1;
            if (health <= 6) { hit.lowAt = ticks; }
            if (entity.isDeadOrDying()) { finish(client, hit, "生命值死亡", false, resultPosition(client, hit)); }
        }
        played.entrySet().removeIf(entry -> ticks - entry.getValue().tick > entry.getValue().retention);
    }
}
