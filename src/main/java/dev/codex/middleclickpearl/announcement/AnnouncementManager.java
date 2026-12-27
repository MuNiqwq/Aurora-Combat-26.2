package dev.codex.middleclickpearl.announcement;

import static dev.codex.middleclickpearl.config.RandomIntervals.sample;
import dev.codex.middleclickpearl.AuroraClient;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

public final class AnnouncementManager {
    private final Random random = new Random();
    private ClientLevel world;
    private SoundInstance currentSound;
    private String victim;
    private String previousClip;
    private float duration;
    private int age, combo, sinceKill = 1000;
    private boolean previewing;
    private AnnouncementStyle activeStyle = AnnouncementStyle.CYBER, previousStyle;
    private long shownCount;

    public long shownCount() { return shownCount; }
    public int combo() { return combo; }
    public boolean visible() { return victim != null; }
    public AnnouncementStyle activeStyle() { return activeStyle; }
    public AnnouncementStyle chooseStyle() {
        AnnouncementStyle chosen = AuroraClient.config.announcementStyle();
        if (AuroraClient.config.announcementRandomStyle) {
            var styles = AnnouncementStyle.values();
            do { chosen = styles[random.nextInt(styles.length)]; } while (styles.length > 1 && chosen == previousStyle);
        }
        previousStyle = chosen; return chosen;
    }

    public void clear(Minecraft client) {
        victim = null; combo = 0; sinceKill = 1000; previewing = false;
        stopSound(client);
    }

    private void stopSound(Minecraft client) {
        if (currentSound != null) { client.getSoundManager().stop(currentSound); currentSound = null; }
    }

    public void tick(Minecraft client) {
        if (world != client.level) { clear(client); world = client.level; }
        if (!AuroraClient.config.announcementEnabled && !previewing && victim != null) { clear(client); }
        if (client.isPaused()) { return; }
        sinceKill++;
        if (victim != null && ++age >= duration) { victim = null; previewing = false; }
        if (!AuroraClient.config.announcementSoundEnabled || AuroraClient.config.announcementVolume <= 0) { stopSound(client); }
    }

    public void kill(Minecraft client, String name) {
        if (!AuroraClient.config.announcementEnabled || client.level == null) { return; }
        if (world != client.level) { clear(client); world = client.level; }
        combo = sinceKill <= 50 ? Math.min(combo + 1, 999) : 1;
        victim = name; duration = sample((int)Math.round(AuroraClient.config.announcementDuration*1000),AuroraClient.config.announcementDurationMax)/50f; age = 0; sinceKill = 0; shownCount++; previewing = false;
        activeStyle = chooseStyle();
        playSelected(client);
    }

    public void preview(Minecraft client) {
        if (client.level != null) {
            // Preview also works when the feature is switched off.
            if (world != client.level) { clear(client); world = client.level; }
            victim = "训练目标"; combo = 1; duration = sample((int)Math.round(AuroraClient.config.announcementDuration*1000),AuroraClient.config.announcementDurationMax)/50f; age = 0; sinceKill = 1000; previewing = true;
            activeStyle = chooseStyle();
        }
        playSelected(client);
    }

    public AnnouncementSounds.Clip chooseClip(String selection) {
        var clips = "pool".equals(selection) ? AuroraClient.config.selectedAnnouncementSounds() : AnnouncementSounds.all();
        if (clips.isEmpty()) { return null; }
        AnnouncementSounds.Clip chosen;
        if ("random".equals(selection) || "pool".equals(selection)) {
            do { chosen = clips.get(random.nextInt(clips.size())); }
            while (clips.size() > 1 && chosen.id().equals(previousClip));
        } else { chosen = AnnouncementSounds.resolve(selection); }
        previousClip = chosen.id();
        return chosen;
    }

    private void playSelected(Minecraft client) {
        playClip(client, chooseClip(AuroraClient.config.announcementSound));
    }

    public void playClip(Minecraft client, AnnouncementSounds.Clip clip) {
        stopSound(client);
        var config = AuroraClient.config;
        if (clip == null || !config.announcementSoundEnabled || config.announcementVolume <= 0) { return; }
        currentSound = new SimpleSoundInstance(Identifier.fromNamespaceAndPath("middleclickpearl", clip.id()), SoundSource.PLAYERS,
                (float) config.announcementVolume, 1, net.minecraft.util.RandomSource.create(), false, 0,
                SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        client.getSoundManager().play(currentSound);
    }

    public void stopPreview(Minecraft client) { stopSound(client); }

    public void render(Minecraft client, GuiGraphicsExtractor context, float delta) {
        if (victim == null || (!AuroraClient.config.announcementEnabled && !previewing) || client.gui.hud.isHidden()
                || client.gui.screen() instanceof dev.codex.middleclickpearl.gui.AnnouncementLayoutScreen) { return; }
        var config = AuroraClient.config;
        AnnouncementPainter.Bounds bounds = AnnouncementPainter.bounds(context.guiWidth(), context.guiHeight(),
                config.announcementX, config.announcementY, config.announcementScale);
        AnnouncementPainter.draw(context, client.font, activeStyle, bounds.centerX(), bounds.centerY(),
                bounds.scale(), victim, combo, age + delta, duration, true);
    }
}
