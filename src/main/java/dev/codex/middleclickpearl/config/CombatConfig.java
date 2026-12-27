package dev.codex.middleclickpearl.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.effect.EffectStyle;
import dev.codex.middleclickpearl.announcement.AnnouncementStyle;
import dev.codex.middleclickpearl.announcement.AnnouncementSounds;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;


public final class CombatConfig {
    public boolean bladeEnabled, bladeIdle=true, bladeUninterrupted=true, inspectMouse;
    public int inspectKey=GLFW.GLFW_KEY_H;
    public int cycleKey=GLFW.GLFW_KEY_K;
    public boolean cycleMouse;
    public List<Integer> bladePool=new ArrayList<>();
    public boolean impactEnabled=true, impactPlayersOnly;
    public int impactStyle, impactColor;
    public double impactSize=1, impactDuration=.32;
    public int bladeModel=16, bladeAction;
    public double bladeVolume=.7, bladeSize=1, bladeX, bladeY;
    private final boolean millisecondTiming=true;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public boolean effectsEnabled = true;
    public boolean soundEnabled = true;
    public boolean playersOnly = false;
    public boolean strictAttribution = false;
    public boolean serverKillMessages = true;
    public boolean arenaCompatibility = true;
    public double killWindow = 15;
    public boolean arenaSpectatorKills = true, arenaInvisibleKills = true, arenaTeleportKills = true, arenaVanishKills = true;
    public double arenaSignalWindow = 3, arenaTeleportDistance = 16;
    public int arenaSignalDelay = 300;
    public boolean hideCorpse = true;
    public double volume = 0.65;
    public double intensity = .45;
    public double duration = 1.0;
    public String effect = "LAVA";
    public List<String> effectPool = new ArrayList<>(EffectStyle.OPTIONS.stream().map(Enum::name).toList());
    public String finishChoice;
    public List<String> finishPool;
    public boolean finishRandom;
    public boolean announcementRandomStyle = false;
    public String announcementCallsign = "极光猎手";
    public int menuKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
    public boolean menuMouse = false;
    public String effectSource = "ORIGINAL";
    public String remaster = "BLACK_HOLE";
    public boolean remasterRandom = false, remasterSound = true;
    public List<String> remasterPool = new ArrayList<>(java.util.Arrays.stream(dev.codex.middleclickpearl.remaster.RemasterStyle.values()).map(Enum::name).toList());
    public double remasterScale = 1, remasterDuration = 1, remasterBrightness = .75, remasterRange = 48;
    public int remasterMaxActive = 2;
    public static final class Trail {
        public boolean shaderTrail;
        public boolean trailEnabled=true, trailSpin=true;
        public int ribbon,trailLife=500, trailLifeMax, trailItem;
        public double trailSize=.32, trailSpacing=.46;

        public Trail() {}
        Trail(int item) { trailItem=item; }

        void sanitize() {
            trailLife=Math.clamp(trailLife,200,1250);
            trailLifeMax=Math.clamp(trailLifeMax,trailLife,1250);
            ribbon=Math.clamp(ribbon,0,dev.codex.middleclickpearl.effect.LightTrail.STYLES.length-1);
            trailItem=Math.clamp(trailItem,0,dev.codex.middleclickpearl.effect.RodTrail.ITEMS.length-1);
            trailSize=finiteClamp(trailSize,.12,.65,.32);
            trailSpacing=finiteClamp(trailSpacing,.2,1.2,.46);
        }
    }
    public Trail rodTrail=new Trail(), snowTrail=new Trail(6), eggTrail=new Trail(1);
    public boolean bedEnabled=true;
    public List<Integer> bedPool=new ArrayList<>();
    public boolean bedSequential;
    public int bedStyle=0, bedSound=2;
    public double bedVolume=.65;
    public FreeBarSettings freeBar = new FreeBarSettings();
    public boolean announcementEnabled = true;
    public boolean announcementSoundEnabled = true;
    public boolean announcementPlayersOnly = false;
    public String announcementStyle = "CYBER";
    public String announcementSound = "default";
    public List<String> announcementSoundPool = new ArrayList<>(AnnouncementSounds.all().stream().map(AnnouncementSounds.Clip::id).toList());
    public double announcementVolume = .35;
    public double announcementX = .5;
    public double announcementY = .30;
    public double announcementScale = 1;
    public double announcementDuration = 1.35;

    public AnnouncementStyle announcementStyle() {
        try { return AnnouncementStyle.valueOf(announcementStyle); }
        catch (RuntimeException e) { return AnnouncementStyle.CYBER; }
    }
    public dev.codex.middleclickpearl.effect.FinishChoice currentFinish() {
        var choice = dev.codex.middleclickpearl.effect.FinishChoice.parse(finishChoice);
        if (choice != null) { return choice; }
        return dev.codex.middleclickpearl.effect.FinishChoice.ALL.getFirst();
    }
    public List<dev.codex.middleclickpearl.effect.FinishChoice> selectedFinishes() {
        if (finishPool == null) {
            var all = new ArrayList<dev.codex.middleclickpearl.effect.FinishChoice>();
            selectedEffects().forEach(s -> all.add(new dev.codex.middleclickpearl.effect.FinishChoice(s,null)));
            selectedRemasters().forEach(s -> all.add(new dev.codex.middleclickpearl.effect.FinishChoice(null,s)));
            return List.copyOf(all);
        }
        return finishPool.stream().filter(java.util.Objects::nonNull).distinct().map(dev.codex.middleclickpearl.effect.FinishChoice::parse)
                .filter(java.util.Objects::nonNull).toList();
    }
    public dev.codex.middleclickpearl.remaster.RemasterStyle remasterStyle() {
        try { return dev.codex.middleclickpearl.remaster.RemasterStyle.valueOf(remaster); }
        catch (RuntimeException e) { return dev.codex.middleclickpearl.remaster.RemasterStyle.BLACK_HOLE; }
    }
    public List<dev.codex.middleclickpearl.remaster.RemasterStyle> selectedRemasters() {
        if (remasterPool == null) { return List.of(dev.codex.middleclickpearl.remaster.RemasterStyle.values()); }
        return remasterPool.stream().filter(java.util.Objects::nonNull).distinct().map(name -> {
            try { return dev.codex.middleclickpearl.remaster.RemasterStyle.valueOf(name); } catch (IllegalArgumentException e) { return null; }
        }).filter(java.util.Objects::nonNull).toList();
    }

    public EffectStyle style() {
        try { return EffectStyle.valueOf(effect); }
        catch (RuntimeException e) { return EffectStyle.LAVA; }
    }

    public List<EffectStyle> selectedEffects() {
        if (effectPool == null) { return EffectStyle.OPTIONS; }
        List<EffectStyle> selected = effectPool.stream().filter(java.util.Objects::nonNull).distinct().map(name -> {
            try { return EffectStyle.valueOf(name); } catch (IllegalArgumentException e) { return null; }
        }).filter(style -> style != null && style != EffectStyle.RANDOM).toList();
        return selected;
    }

    public List<AnnouncementSounds.Clip> selectedAnnouncementSounds() {
        if (announcementSoundPool == null) { return AnnouncementSounds.all(); }
        return announcementSoundPool.stream().filter(java.util.Objects::nonNull).distinct()
                .flatMap(id -> AnnouncementSounds.all().stream().filter(clip -> clip.id().equals(id))).toList();
    }

    public int durationMaxPercent, remasterDurationMaxPercent;
    public int arenaSignalDelayMax, announcementDurationMax, killWindowMax, arenaSignalWindowMax;

    public void sanitize() {
        if(bladeModel<5 || bladeModel>26)bladeModel=16;
        impactStyle=Math.clamp(impactStyle,0,8);
        impactColor=Math.clamp(impactColor,0,3);
        impactSize=finiteClamp(impactSize,.5,1.6,1);
        impactDuration=finiteClamp(impactDuration,.15,.8,.32);
        bladeAction=Math.clamp(bladeAction,0,3);
        bladeVolume=finiteClamp(bladeVolume,0,1,.7);
        bladeSize=finiteClamp(bladeSize,.65,1.35,1);
        bladeX=finiteClamp(bladeX,-.16,.16,0);
        bladeY=finiteClamp(bladeY,-.15,.15,0);
        volume = finiteClamp(volume, 0, 1, 0.65);
        intensity = finiteClamp(intensity, 0, 1.6, .45);
        duration = finiteClamp(duration, 0.6, 1.8, 1);
        killWindow = finiteClamp(killWindow, 6, 60, 15);
        arenaSignalWindow = finiteClamp(arenaSignalWindow, 1, 6, 3);
        arenaTeleportDistance = finiteClamp(arenaTeleportDistance, 8, 64, 16);
        arenaSignalDelay = Math.clamp(arenaSignalDelay, 100, 1000);
        if (!"REMASTER".equals(effectSource)) { effectSource = "ORIGINAL"; }
        remaster = remasterStyle().name();
        remasterPool = new ArrayList<>(selectedRemasters().stream().map(Enum::name).toList());
        remasterScale = finiteClamp(remasterScale, .6, 1.4, 1); remasterDuration = finiteClamp(remasterDuration, .6, 1.6, 1);
        remasterBrightness = finiteClamp(remasterBrightness, .25, 1, .75); remasterRange = finiteClamp(remasterRange, 16, 64, 48);
        remasterMaxActive = Math.clamp(remasterMaxActive, 1, 3);
        rodTrail.sanitize(); snowTrail.sanitize(); eggTrail.sanitize();
        bedSound=Math.clamp(bedSound,0,3);
        bedPool=new ArrayList<>(bedPool.stream().filter(i->i!=null && i>=0 && i<dev.codex.middleclickpearl.BedEffects.STYLES.length).distinct().toList());
        bedStyle=Math.clamp(bedStyle,-1,dev.codex.middleclickpearl.BedEffects.STYLES.length-1);
        bedVolume=finiteClamp(bedVolume,0,1,.65);
        if (freeBar == null) freeBar = new FreeBarSettings();
        freeBar.sanitize();

        effect = style().name();
        effectPool = new ArrayList<>(selectedEffects().stream().map(Enum::name).toList());
        if (finishChoice == null) { finishRandom = "REMASTER".equals(effectSource) ? remasterRandom : style() == EffectStyle.RANDOM; }
        if(finishPool!=null && !finishPool.isEmpty() && selectedFinishes().isEmpty())finishPool=null;
        finishChoice = currentFinish().id();
        finishPool = new ArrayList<>(selectedFinishes().stream().map(dev.codex.middleclickpearl.effect.FinishChoice::id).toList());
        announcementStyle = announcementStyle().name();
        if (announcementCallsign == null || announcementCallsign.isBlank()) { announcementCallsign = "极光猎手"; }
        announcementCallsign = announcementCallsign.replaceAll("[\\p{Cntrl}§]", "");
        if (announcementCallsign.length() > 16) { announcementCallsign = announcementCallsign.substring(0, 16); }
        if (!AnnouncementSounds.valid(announcementSound)) { announcementSound = "default"; }
        announcementSoundPool = new ArrayList<>(selectedAnnouncementSounds().stream().map(AnnouncementSounds.Clip::id).toList());
        announcementVolume = finiteClamp(announcementVolume, 0, 1, .55);
        announcementX = finiteClamp(announcementX, 0, 1, .5);
        announcementY = finiteClamp(announcementY, 0, 1, .3);
        announcementScale = finiteClamp(announcementScale, .55, 2, 1);
        announcementDuration = finiteClamp(announcementDuration, .65, 2.5, 1.35);
        bladePool=bladePool==null?new ArrayList<>():new ArrayList<>(bladePool.stream().filter(i->i!=null && i>=5 && i<=26).distinct().toList());
        int savedCycle=cycleKey;
        cycleKey=-1;
        int savedInspect=inspectKey;
        inspectKey=-1;
        if (!validBinding(menuKey, menuMouse)) { menuKey = GLFW.GLFW_KEY_RIGHT_SHIFT; menuMouse = false; }
        if(validBinding(savedInspect,inspectMouse) && !conflicts(9,savedInspect,inspectMouse)
                && freeBar.cells.stream().noneMatch(cell->cell.key==savedInspect && cell.mouse==inspectMouse))inspectKey=savedInspect;
        if(validBinding(savedCycle,cycleMouse) && !conflicts(-2,savedCycle,cycleMouse)
                && freeBar.cells.stream().noneMatch(cell->cell.key==savedCycle && cell.mouse==cycleMouse))cycleKey=savedCycle;
        durationMaxPercent=Math.clamp(durationMaxPercent,(int)Math.round(duration*100),180);
        remasterDurationMaxPercent=Math.clamp(remasterDurationMaxPercent,(int)Math.round(remasterDuration*100),160);
        arenaSignalDelayMax=Math.clamp(arenaSignalDelayMax,arenaSignalDelay,1000);
        announcementDurationMax=Math.clamp(announcementDurationMax,(int)Math.round(announcementDuration*1000),2500);
        killWindowMax=Math.clamp(killWindowMax,(int)Math.round(killWindow*1000),60000);
        arenaSignalWindowMax=Math.clamp(arenaSignalWindowMax,(int)Math.round(arenaSignalWindow*1000),6000);
    }

    public boolean conflicts(int target, int code, boolean mouse) {
        return (target != 1 && code == menuKey && mouse == menuMouse)
                || (target != 9 && code == inspectKey && mouse == inspectMouse) || (target != -2 && code == cycleKey && mouse == cycleMouse);
    }

    static boolean validBinding(int code, boolean mouse) {
        return mouse ? code >= 0 && code <= GLFW.GLFW_MOUSE_BUTTON_LAST
                : code >= GLFW.GLFW_KEY_SPACE && code <= GLFW.GLFW_KEY_LAST;
    }

    private static double finiteClamp(double n, double min, double max, double fallback) {
        return Double.isFinite(n) ? Math.max(min, Math.min(max, n)) : fallback;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("aurora-combat-release.json");
    }

    private static void migrateTicks(com.google.gson.JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key)) obj.addProperty(key,obj.get(key).getAsLong()*50);
        }
    }

    public static CombatConfig decode(String text) {
        var json=com.google.gson.JsonParser.parseString(text).getAsJsonObject();
        if (!json.has("millisecondTiming")) {
            migrateTicks(json,"trailLife","trailLifeMax","arenaSignalDelay",
                    "arenaSignalDelayMax","announcementDurationMax","killWindowMax","arenaSignalWindowMax");
            for (String section : List.of("freeBar")) {
                if (json.get(section) instanceof com.google.gson.JsonObject obj) migrateTicks(obj,"delay","delayMax");
            }
        }
        if (!json.has("rodTrail")) {
            var old=new com.google.gson.JsonObject();
            for (String key : List.of("trailEnabled","trailSpin","trailLife","trailLifeMax","trailItem","trailSize","trailSpacing"))
                if (json.has(key)) old.add(key,json.remove(key));
            json.add("rodTrail",old);
        }
        var result=GSON.fromJson(json,CombatConfig.class);
        result.sanitize();
        return result;
    }

    public static CombatConfig load() {
        if (Files.isRegularFile(path())) {
            try {
                return decode(Files.readString(path()));
            } catch (Exception e) { AuroraClient.LOGGER.warn("Cannot read Aurora config; using defaults", e); }
        }
        var defaults=new CombatConfig();
        defaults.sanitize();
        return defaults;
    }

    public boolean save() {
        sanitize();
        try {
            Files.createDirectories(path().getParent());
            Path temp = path().resolveSibling("aurora-combat-release.json.tmp");
            Files.writeString(temp, GSON.toJson(this), StandardCharsets.UTF_8);
            try { Files.move(temp, path(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, path(), StandardCopyOption.REPLACE_EXISTING); }
            return true;
        } catch (Exception e) {
            AuroraClient.LOGGER.error("Cannot save Aurora config", e);
            return false;
        }
    }
}
