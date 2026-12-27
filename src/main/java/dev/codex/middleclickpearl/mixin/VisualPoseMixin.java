package dev.codex.middleclickpearl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.effect.VisualPose;
import net.minecraft.client.rendererer.entity.LivingEntityRenderer;
import net.minecraft.client.rendererer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import dev.codex.middleclickpearl.effect.PoseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class VisualPoseMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void aurora$visualPose(LivingEntity entity, LivingEntityRenderState state, float delta, CallbackInfo ci) {

        VisualPose pose = AuroraClient.EFFECTS.pose(entity.getUUID());
        ((PoseState) state).aurora$tilt(pose == null ? 0 : pose.pitch());
        if (pose != null) {
            state.scale *= pose.scale();
            state.bodyRot = pose.yaw();
            state.yRot = 0;
            state.xRot = 0;
            state.deathTime = 0;
            state.hasRedOverlay = false;
            state.walkAnimationSpeed = 0;
            state.nameTag = null;
            state.nameTagAttachment = null;
        }
    }

    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void aurora$bodyTilt(LivingEntityRenderState state, PoseStack matrices, float bodyYaw, float baseScale, CallbackInfo ci) {
        float tilt = ((PoseState) state).aurora$tilt();
        if (tilt != 0) {
            matrices.translate(0, .65, 0); matrices.mulPose(Axis.ZP.rotationDegrees(tilt)); matrices.translate(0, -.65, 0);
        }
    }
}
