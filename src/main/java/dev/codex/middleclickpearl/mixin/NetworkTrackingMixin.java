package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.AuroraClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class NetworkTrackingMixin {
    @Inject(method="handleBlockUpdate",at=@At("TAIL"))
    private void aurora$bed(net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        AuroraClient.BEDS.update(packet.getPos(),packet.getBlockState());
    }

    @Inject(method="handleChunkBlocksUpdate",at=@At("TAIL"))
    private void aurora$beds(net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
        if (AuroraClient.BEDS.watching()) packet.runUpdates(AuroraClient.BEDS::update);
    }

    @Inject(method="handleAddEntity",at=@At("TAIL"))
    private void aurora$trail(net.minecraft.network.protocol.game.ClientboundAddEntityPacket packet,CallbackInfo ci) {
        var type=packet.getType();
        if (type!=net.minecraft.world.entity.EntityTypes.EGG && type!=net.minecraft.world.entity.net.minecraft.world.entity.EntityTypes.SNOWBALL) return;
        var c=Minecraft.getInstance();
        if (c.level.getEntity(packet.getId()) instanceof net.minecraft.world.entity.projectile.Projectile projectile
                && projectile.getOwner()==c.player) AuroraClient.EFFECTS.projectileSpawned(projectile);
    }

    // TAIL runs only after vanilla's forceMainThread guard has passed.
    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void aurora$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        AuroraClient.KILLS.damage(Minecraft.getInstance(), packet);
    }

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void aurora$death(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (packet.getEventId() == 3 && client.level != null) {
            AuroraClient.KILLS.death(client, packet.getEntity(client.level));
        }
    }

    @Inject(method = "handleSystemChat", at = @At("TAIL"))
    private void aurora$gameResult(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        AuroraClient.KILLS.serverMessage(Minecraft.getInstance(), packet.content(), packet.overlay());
    }
    @Inject(method = "setTitleText", at = @At("TAIL"))
    private void aurora$titleResult(ClientboundSetTitleTextPacket packet, CallbackInfo ci) {
        AuroraClient.KILLS.serverMessage(Minecraft.getInstance(), packet.text(), true);
    }
    @Inject(method = "setSubtitleText", at = @At("TAIL"))
    private void aurora$subtitleResult(ClientboundSetSubtitleTextPacket packet, CallbackInfo ci) {
        AuroraClient.KILLS.serverMessage(Minecraft.getInstance(), packet.text(), true);
    }
    @Inject(method = "setActionBarText", at = @At("TAIL"))
    private void aurora$overlayResult(ClientboundSetActionBarTextPacket packet, CallbackInfo ci) {
        AuroraClient.KILLS.serverMessage(Minecraft.getInstance(), packet.text(), true);
    }
}
