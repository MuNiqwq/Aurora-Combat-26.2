package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.gui.CombatScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TitleScreen.class, PauseScreen.class})
public abstract class MenuEntryMixin extends Screen {
    protected MenuEntryMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void aurora$menu(CallbackInfo ci) {
        addRenderableWidget(Button.builder(Component.literal("极光工坊"),
                button -> minecraft.gui.setScreen(new CombatScreen(this)))
                .bounds(width - 106, 8, 98, 20).build());
    }
}
