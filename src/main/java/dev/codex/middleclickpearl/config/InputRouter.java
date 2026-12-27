package dev.codex.middleclickpearl.config;

import com.mojang.blaze3d.platform.InputConstants;
import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.gui.CombatScreen;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class InputRouter {
    private InputRouter() { }
    private static final Set<Long> captured = new HashSet<>();

    public static void cancel(Minecraft client) {
        captured.clear();

    }

    public static boolean handle(Minecraft client, int code, boolean mouse, int action) {
        long id = ((long) code << 1) | (mouse ? 1 : 0);
        if (action == GLFW.GLFW_RELEASE) { return captured.remove(id); }
        if (action == GLFW.GLFW_REPEAT || captured.contains(id)) { return captured.contains(id); }
        if (action == GLFW.GLFW_PRESS && press(client, code, mouse)) {
            captured.add(id);
            return true;
        }
        return false;
    }

    public static boolean press(Minecraft client, int code, boolean mouse) {
        CombatConfig config = AuroraClient.config;
        if (client.getOverlay() != null || client.screen instanceof CombatScreen) { return false; }
        boolean menuContext = client.screen == null || client.screen instanceof PauseScreen
                || client.screen instanceof TitleScreen;
        if (menuContext && code == config.menuKey && mouse == config.menuMouse) {
            client.setScreen(new CombatScreen(client.screen));
            return true;
        }
        if (config.bladeEnabled && code==config.cycleKey && mouse==config.cycleMouse && client.screen==null && quickContext(client)) {
            dev.codex.middleclickpearl.LrBlade.cycle(client);
            return true;
        }
        if (config.bladeEnabled && code==config.inspectKey && mouse==config.inspectMouse && client.screen==null
                && quickContext(client) && client.player.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS)
                && dev.codex.middleclickpearl.LrBlade.available(config.bladeModel)) {
            dev.codex.middleclickpearl.LrBlade.inspect();
            return true;
        }
        if (client.screen == null && quickContext(client) && AuroraClient.BAR.press(client, code, mouse)) return true;
        return false;
    }

    private static boolean quickContext(Minecraft client) {
        return client.player != null && client.level != null && client.mouseHandler.isMouseGrabbed();
    }

    public static Component name(int code, boolean mouse) {
        return (mouse ? InputConstants.Type.MOUSE : InputConstants.Type.KEYSYM).getOrCreate(code).getDisplayName();
    }
}
