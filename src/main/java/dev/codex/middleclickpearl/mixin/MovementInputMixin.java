package dev.codex.middleclickpearl.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.codex.middleclickpearl.AuroraClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyboardInput.class)
public abstract class MovementInputMixin {
    @ModifyExpressionValue(method="tick",at=@At(value="NEW",target="net/minecraft/world/entity/player/Input"))
    private Input aurora$movement(Input input) {
        var client=Minecraft.getInstance();
        if (AuroraClient.BAR.pauseMovement(client))
            input=new Input(false,false,false,false,false,false,false);
        // Vanilla derives the movement vector immediately after constructing PlayerInput.
        return input;
    }
}
