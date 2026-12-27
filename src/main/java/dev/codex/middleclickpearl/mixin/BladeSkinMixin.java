package dev.codex.middleclickpearl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.codex.middleclickpearl.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.rendererer.ItemInHandRenderer;
import net.minecraft.client.rendererer.SubmitNodeCollector;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class BladeSkinMixin {
    @Inject(method="renderArmWithItem",at=@At("HEAD"),cancellable=true)
    private void aurora$blade(AbstractClientPlayer player,float delta,float pitch,InteractionHand hand,float swing,
                              ItemStack stack,float equip,PoseStack matrices,SubmitNodeCollector queue,int light,CallbackInfo ci) {

        boolean main=hand==InteractionHand.MAIN_HAND;
        int side=(player.getMainArm()==HumanoidArm.RIGHT)==main ? 1 : -1;
        if(LrBlade.previewId>=0){
            if(main)LrBlade.present(LrBlade.previewId-3,player,matrices,queue,light,side,0,player.tickCount+delta);
            ci.cancel();
            return;
        }
        var cfg=AuroraClient.config;
        if(!main)return;
        if(!cfg.bladeEnabled){LrBlade.unequip();return;}
        int id=player.getMainHandItem().is(ItemTags.SWORDS)?cfg.bladeModel-3:-1;
        if(LrBlade.present(id,player,matrices,queue,light,side,swing,player.tickCount+delta))ci.cancel();
    }
}
