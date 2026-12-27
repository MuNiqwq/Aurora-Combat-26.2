\
package dev.codex.middleclickpearl.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.codex.middleclickpearl.remaster.RemasterRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class RemasterRenderMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void aurora$remaster(GraphicsResourceAllocator allocator, DeltaTracker ticks, boolean outline,
                                 CameraRenderState camera, Matrix4fc view, GpuBufferSlice fog,
                                 Vector4f color, boolean sky, CallbackInfo ci) {
        RemasterRenderer.render(camera.pos, view, ticks);
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void aurora$closeRemaster(CallbackInfo ci) {
        RemasterRenderer.close();
    }
}
