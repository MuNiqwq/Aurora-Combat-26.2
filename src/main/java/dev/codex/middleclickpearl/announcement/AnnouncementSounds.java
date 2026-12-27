package dev.codex.middleclickpearl.announcement;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

public final class AnnouncementSounds {
    public record Clip(String id, String title, String group, double duration, String source) { }
    private record Catalog(int version, List<Clip> sounds) { }
    private static final List<Clip> ALL = load();

    private static List<Clip> load() {
        try (var stream = AnnouncementSounds.class.getResourceAsStream("/assets/middleclickpearl/announcements.json")) {
            if (stream == null) { return List.of(); }
            Catalog catalog = new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), Catalog.class);
            return catalog == null || catalog.sounds == null ? List.of() : List.copyOf(catalog.sounds);
        } catch (Exception ignored) { return List.of(); }
    }

    public static List<Clip> all() { return ALL; }
    public static Clip defaultClip() {
        return ALL.stream().filter(clip -> clip.source.contains("三角洲行动") && clip.source.toLowerCase(Locale.ROOT).contains("normal"))
                .findFirst().orElse(ALL.isEmpty() ? null : ALL.getFirst());
    }
    public static Clip resolve(String id) {
        return ALL.stream().filter(clip -> clip.id.equals(id)).findFirst().orElseGet(AnnouncementSounds::defaultClip);
    }
    public static boolean valid(String id) {
        return "default".equals(id) || "random".equals(id) || "pool".equals(id) || ALL.stream().anyMatch(clip -> clip.id.equals(id));
    }
    public static String selectedTitle(String id) {
        if ("random".equals(id)) { return "随机轮换（全部 " + ALL.size() + " 个）"; }
        if ("pool".equals(id)) { return "多选随机"; }
        Clip clip = resolve(id);
        return clip == null ? "没有可用音效" : clip.title;
    }
    public static String selectedTitle(String id, int poolSize) {
        return "pool".equals(id) ? "多选随机（已选 " + poolSize + " 个）" : selectedTitle(id);
    }
    private AnnouncementSounds() { }
}
