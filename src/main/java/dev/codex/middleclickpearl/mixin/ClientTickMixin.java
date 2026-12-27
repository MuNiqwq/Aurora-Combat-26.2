package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.config.InputRouter;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class ClientTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void aurora$resetInput(CallbackInfo ci) {
        AuroraClient.itemTick=false;
    }

    @Inject(method="startUseItem",at=@At("HEAD"))
    private void aurora$using(CallbackInfo ci) {
        AuroraClient.itemTick=true;
    }

    @Inject(method="startAttack",at=@At("HEAD"))
    private void aurora$attacking(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        AuroraClient.itemTick=true;
    }

    @Inject(method = "setWindowActive", at = @At("HEAD"))
    private void aurora$stopHoldForFocus(boolean focused, CallbackInfo ci) {
        if (!focused) { InputRouter.cancel((Minecraft) (Object) this); }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void aurora$tick(CallbackInfo ci) { AuroraClient.tick((Minecraft) (Object) this); }
}
