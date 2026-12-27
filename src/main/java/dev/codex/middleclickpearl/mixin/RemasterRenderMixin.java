package dev.codex.middleclickpearl.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.codex.middleclickpearl.remaster.RemasterRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.rendererer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class RemasterRenderMixin {
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void aurora$remaster(GraphicsResourceAllocator allocator, DeltaTracker ticks, boolean outline, Camera camera,
                                 Matrix4f view, Matrix4f basicProjection, Matrix4f projection, GpuBufferSlice fog, Vector4f color, boolean sky, CallbackInfo ci) {
        RemasterRenderer.render(camera, view, ticks);
    }
    @Inject(method = "close", at = @At("TAIL"))
    private void aurora$closeRemaster(CallbackInfo ci) { RemasterRenderer.close(); }
}
