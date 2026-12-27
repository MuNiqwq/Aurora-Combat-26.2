package dev.codex.middleclickpearl.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.codex.middleclickpearl.config.InputRouter;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowFocusMixin {
    @Inject(method = "onFocus", at = @At("HEAD"))
    private void aurora$stopHoldForFocus(long window, boolean focused, CallbackInfo ci) {
        if (!focused) {
            InputRouter.cancel(Minecraft.getInstance());
        }
    }
}
