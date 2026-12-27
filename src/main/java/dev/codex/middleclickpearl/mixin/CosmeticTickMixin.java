package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.AuroraClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.squid.Squid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cosmetic actors never run native AI, sounds or ambient particle emitters. */
@Mixin(ClientLevel.class)
public abstract class CosmeticTickMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void aurora$cosmeticTick(Entity entity, CallbackInfo ci) {
        if (!(entity instanceof LivingEntity living) || !AuroraClient.EFFECTS.isCosmetic(entity.getUUID())) { return; }
        living.xOld = living.xo = living.getX(); living.yOld = living.yo = living.getY();
        living.zOld = living.zo = living.getZ(); living.yRotO = living.getYRot(); living.xRotO = living.getXRot();
        living.yBodyRotO = living.yBodyRot; living.yHeadRotO = living.yHeadRot; living.tickCount++;
        if (living instanceof Squid squid) {
            squid.oldTentacleAngle = squid.tentacleAngle;
            squid.tentacleAngle = .45f + (float) Math.sin(squid.tickCount * .1) * .15f;
            squid.xBodyRotO = squid.xBodyRot; squid.xBodyRot = 8 + (float) Math.sin(squid.tickCount * .035) * 3;
            squid.zBodyRotO = squid.zBodyRot; squid.zBodyRot = (float) Math.sin(squid.tickCount * .04) * 3;
        }
        ci.cancel();
    }
}
