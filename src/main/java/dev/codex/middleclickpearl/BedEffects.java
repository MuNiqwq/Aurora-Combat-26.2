package dev.codex.middleclickpearl;

import static net.minecraft.sounds.SoundEvents.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.math.*;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import java.util.concurrent.ThreadLocalRandom;

public final class BedEffects {
    public enum Style {
        BOLT("闪电","一道原版闪电劈在床中央",0,LIGHTNING_BOLT_IMPACT,null,null),
        ECLIPSE("黑日降临","暗星升起，星环收束后坍缩",94,TRIAL_SPAWNER_OMINOUS_ACTIVATE,END_GATEWAY_SPAWN,WARDEN_SONIC_BOOM),
        SERAPH("鎏金圣翼","金色双翼展开，光刃贯穿日轮",86,BELL_RESONATE,ENDER_DRAGON_FLAP,TOTEM_USE),
        GLACIER("极光冰冠","极光升起，冰晶破土后碎裂",82,AMETHYST_BLOCK_RESONATE,DEEPSLATE_BREAK,AMETHYST_BLOCK_BREAK),
        SHRINE("赤月千门","朱红鸟居依次升起，枫叶飞过赤月",100,VAULT_OPEN_SHUTTER,BELL_RESONATE,BREEZE_WIND_CHARGE_BURST.value());
        public final String title,detail;
        public final int ticks;
        final SoundEvent intro,open,release;
        Style(String title,String detail,int ticks,SoundEvent intro,SoundEvent open,SoundEvent release) {
            this.title=title;this.detail=detail;this.ticks=ticks;
            this.intro=intro;this.open=open;this.release=release;
        }
    }
    public record Scene(Style style,Vec3 origin,int start,double facing) {}
    public Scene scene;
    private int clock;
    public float progress(float delta) { return (clock-scene.start+delta)/scene.style.ticks; }

    public static final Style[] STYLES=Style.values();
    private ClientLevel world;
    private BlockPos foot, head;
    private int pending;
    private boolean removed;
    private Style last;
    private int cursor;
    public void resetOrder(){cursor=0;}
    private Style next(){
        var cfg=AuroraClient.config;
        if(cfg.bedSequential){
            if(cfg.bedPool.isEmpty())return null;
            cursor%=cfg.bedPool.size();
            return STYLES[cfg.bedPool.get(cursor++)];
        }
        if(cfg.bedStyle>=0)return STYLES[cfg.bedStyle];
        int i=ThreadLocalRandom.current().nextInt(STYLES.length-(last==null?0:1));
        return STYLES[last!=null && i>=last.ordinal()?i+1:i];
    }
    private final java.util.List<SimpleSoundInstance> sounds=new java.util.ArrayList<>();
    public int played;

    public void watch(BlockPos pos) {
        var c=Minecraft.getInstance();
        if (!AuroraClient.config.bedEnabled || c.level==null) return;
        var state=c.level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) return;
        var facing=state.getValue(BedBlock.FACING);
        foot=state.getValue(BedBlock.PART)==BedPart.FOOT ? pos.immutable() : pos.relative(facing.getOpposite());
        head=foot.relative(facing);
        pending=16;
        removed=false;
    }

    public boolean watching() { return pending>0; }

    public void update(BlockPos pos,BlockState state) {
        if (pending>0 && (pos.equals(foot) || pos.equals(head)) && !(state.getBlock() instanceof BedBlock)) removed=true;
    }

    public void tick(Minecraft c) {
        if (world!=c.level) {
            world=c.level;
            pending=0;
            last=null;
            clear(c);
        }
        if (world==null || c.isPaused()) return;
        clock++;
        if(scene!=null) {
            int age=clock-scene.start;
            Style style=scene.style;
            if(age>=style.ticks)scene=null;
            else if(AuroraClient.config.bedSound==2) {
                if(age==style.ticks/5) cue(c,style.open,scene.origin,.86f);
                if(age==style.ticks*3/4)cue(c,style.release,scene.origin,.68f);
            }
        }
        if (pending==0) return;
        pending--;
        if (!removed || !AuroraClient.config.bedEnabled || c.player==null) return;
        if (world.getBlockState(foot).getBlock() instanceof BedBlock || world.getBlockState(head).getBlock() instanceof BedBlock) return;
        pending=0;
        play(c,Vec3.atCenterOf(foot).lerp(Vec3.atCenterOf(head),.5).add(0,-.22,0),null);
        played++;
    }

    public void preview(Minecraft c,Style choice) {
        var dir=Vec3.directionFromRotation(0,c.player.getYRot());
        play(c,c.player.position().add(dir.scale(choice==Style.BOLT?3:8)).add(0,.45,0),choice);
    }

    private void play(Minecraft c,Vec3 at,Style choice) {
        var cfg=AuroraClient.config;
        world=c.level;
        if(choice==null){
            choice=next();
            if(choice==null)return;
            last=choice;
        }
        clear(c);
        if(cfg.bedSound!=3)cue(c,switch(cfg.bedSound){
            case 0 -> ENDER_DRAGON_GROWL;
            case 1 -> WITHER_DEATH;
            default -> choice.intro;
        },at,1);
        if(choice==Style.BOLT)AuroraClient.EFFECTS.bedLightning(world,at);
        else {
            var eye=c.gameRenderer.getMainCamera().position();
            scene=new Scene(choice,at,clock,Math.atan2(eye.x-at.x,eye.z-at.z));
        }
    }

    private void clear(Minecraft c) {
        for(var s:sounds)c.getSoundManager().stop(s);
        sounds.clear();
        scene=null;
    }

    private void cue(Minecraft c,SoundEvent event,Vec3 at,float gain) {
        if(AuroraClient.config.bedVolume==0)return;
        var sound=new SimpleSoundInstance(event,SoundSource.PLAYERS,(float)AuroraClient.config.bedVolume*gain,1,
                RandomSource.create(),at.x,at.y,at.z);
        sounds.add(sound);
        c.getSoundManager().play(sound);
    }
}