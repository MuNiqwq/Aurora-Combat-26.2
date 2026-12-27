package dev.codex.middleclickpearl;

import dev.codex.middleclickpearl.config.CombatConfig;
import dev.codex.middleclickpearl.effect.EffectEngine;
import dev.codex.middleclickpearl.effect.KillTracker;
import dev.codex.middleclickpearl.announcement.AnnouncementManager;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AuroraClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("aurora-combat");
    public static CombatConfig config = new CombatConfig();
    public static final EffectEngine EFFECTS = new EffectEngine();
    public static final KillTracker KILLS = new KillTracker();
    public static final AnnouncementManager ANNOUNCEMENTS = new AnnouncementManager();
    public static final BedEffects BEDS = new BedEffects();
    public static final FreeBar BAR = new FreeBar();
    public static final dev.codex.middleclickpearl.remaster.RemasterEngine REMASTERS = new dev.codex.middleclickpearl.remaster.RemasterEngine();

    @Override
    public void onInitializeClient() {
        config = CombatConfig.load();
        dev.codex.middleclickpearl.gui.GlassScreen.initialize();
        dev.codex.middleclickpearl.remaster.RemasterRenderer.initialize();
        LOGGER.info("Aurora Combat 1.0.0 ready");
    }

    public static boolean itemTick;
    public static void tick(Minecraft client) {
        REMASTERS.tick(client);
        dev.codex.middleclickpearl.remaster.HitEffects.tick(client);
        BEDS.tick(client);
        if (!itemTick && (BAR.busy() || BAR.closing())) BAR.tick(client);
        KILLS.tick(client);
        EFFECTS.tick(client);
        ANNOUNCEMENTS.tick(client);
    }
}
