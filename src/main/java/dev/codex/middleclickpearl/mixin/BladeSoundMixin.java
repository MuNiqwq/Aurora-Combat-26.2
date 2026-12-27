package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.BladeAudio;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.soundss.AudioStream;
import net.minecraft.client.resources.soundss.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundBufferLibrary.class)
public abstract class BladeSoundMixin {
    @Inject(method="getStream",at=@At("HEAD"),cancellable=true)
    private void aurora$stream(Identifier id,boolean repeat,CallbackInfoReturnable<CompletableFuture<AudioStream>> ci) {
        if(id.getNamespace().equals("aurora_blade"))ci.setReturnValue(BladeAudio.open(id));
    }
}
