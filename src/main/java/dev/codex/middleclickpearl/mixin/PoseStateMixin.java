package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.effect.PoseState;
import net.minecraft.client.rendererer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class PoseStateMixin implements PoseState {
    @Unique private float aurora$tilt;
    public float aurora$tilt() { return aurora$tilt; }
    public void aurora$tilt(float value) { aurora$tilt = value; }
}
