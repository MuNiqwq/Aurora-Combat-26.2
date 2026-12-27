package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.AuroraClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class AttackTrackingMixin {
    @Inject(method={"startDestroyBlock","continueDestroyBlock"},at=@At("HEAD"))
    private void aurora$dig(net.minecraft.core.BlockPos pos, net.minecraft.core.Direction side,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        AuroraClient.itemTick=true;
        AuroraClient.BEDS.watch(pos);
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void aurora$attack(Player player, Entity target, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (player == client.player) { AuroraClient.KILLS.attack(client, target); }
    }
}
