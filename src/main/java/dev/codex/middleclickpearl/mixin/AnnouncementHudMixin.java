package dev.codex.middleclickpearl.mixin;

import dev.codex.middleclickpearl.AuroraClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class AnnouncementHudMixin {
    @org.spongepowered.asm.mixin.injection.Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;getItem(I)Lnet/minecraft/world/item/ItemStack;"))
    private net.minecraft.world.item.ItemStack aurora$original(net.minecraft.world.entity.player.Inventory inv, int slot) {
        return AuroraClient.BAR.original(inv, slot);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void aurora$announcement(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        if (client.gui.screen() == null && !client.gui.hud.isHidden() && AuroraClient.config.freeBar.enabled)
            dev.codex.middleclickpearl.gui.FreeBarLayout.draw(client, context, null);
        AuroraClient.ANNOUNCEMENTS.render(Minecraft.getInstance(), context, tickCounter.getGameTimeDeltaPartialTick(false));
    }
}
