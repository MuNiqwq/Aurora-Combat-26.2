package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.config.InputRouter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void middleclickpearl$onMouseButton(long window, MouseButtonInfo input,
                                               int action, CallbackInfo ci) {
        if (window != minecraft.getWindow().handle()) {
            return;
        }

        if (InputRouter.handle(minecraft, input.button(), true, action)) {
            ci.cancel();
        }
    }
}
