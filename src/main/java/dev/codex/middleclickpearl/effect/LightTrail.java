package dev.codex.middleclickpearl.effect;

import static dev.codex.middleclickpearl.config.RandomIntervals.sample;
import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.config.CombatConfig.Trail;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayDeque;

public final class LightTrail {
    public static final String[] STYLES={"极光丝带","霜星彗尾","熔金流火","樱花飘带","雷电裂弧","虹彩流光","幽冥双生","脉冲光轨"};
    public record Knot(Vec3 pos,int born,float distance) {}
    public static final class Flight {
        public final Projectile entity;
        public final float lifetime;
        public final ArrayDeque<Knot> path=new ArrayDeque<>();
        public Vec3 offset=Vec3.ZERO;
        private boolean done;
        Flight(Projectile entity,Trail cfg) {
            this.entity=entity;
            var client=Minecraft.getInstance();
            var player=client.player;
            if(client.options.getCameraType().isFirstPerson()){
                boolean right=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT;
                var stack=player.getMainHandItem();
                if(!stack.is(entity instanceof FishingHook?Items.FISHING_ROD:entity.getType()==net.minecraft.world.entity.EntityTypes.EGG?Items.EGG:Items.SNOWBALL))right=!right;
                offset=Vec3.directionFromRotation(0,player.getYRot()+(right?90:-90)).scale(.56).add(0,-.32,0);
            }
            lifetime=sample(cfg.trailLife,cfg.trailLifeMax)/50f;
        }
    }
    public final ArrayList<Flight> flights=new ArrayList<>();
    public int time;
    private FishingHook hook;
    void clear(){flights.clear();hook=null;}
    public boolean visible(){return !flights.isEmpty();}
    void track(Projectile entity,Trail cfg) {
        if(cfg.shaderTrail && cfg.trailEnabled)flights.add(new Flight(entity,cfg));
    }
    void tick(Minecraft client,Trail cfg) {
        var player=client.player;
        if(!cfg.shaderTrail || !cfg.trailEnabled || player==null){clear();return;}
        if(cfg==AuroraClient.config.rodTrail && player.fishing!=hook) {
            hook=player.fishing;
            if(hook!=null && !hook.isRemoved()){
                flights.add(new Flight(hook,cfg));
            }
        }
        time++;
        for(var it=flights.iterator();it.hasNext();) {
            var f=it.next();
            var path=f.path;
            while(!path.isEmpty() && time-path.getFirst().born()>f.lifetime+1)path.removeFirst();
            if(f.entity.isRemoved() || f.entity instanceof FishingHook b &&
                    (b!=hook || b.getHookedIn()!=null || b.isInWater() || b.onGround()))f.done=true;
            if(f.done){if(path.size()<2)it.remove();continue;}
            Vec3 pos=f.entity.position();
            double d=pos.distanceTo(player.getEyePosition());
            if(d<.9)continue;

            Knot last=path.peekLast();
            float step=last==null?0:(float)last.pos.distanceTo(pos);
            if(last!=null && step<.015)continue;
            if(step>4){path.clear();last=null;}
            path.addLast(new Knot(pos,time,last==null?0:last.distance+step));
        }
    }
}
