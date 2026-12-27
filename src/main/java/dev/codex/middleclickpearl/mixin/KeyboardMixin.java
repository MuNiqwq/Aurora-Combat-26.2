package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.config.InputRouter;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void aurora$key(long window, int action, KeyEvent input, CallbackInfo ci) {
        if (window == minecraft.getWindow().handle()
                && InputRouter.handle(minecraft, input.key(), false, action)) { ci.cancel(); }
    }
}
