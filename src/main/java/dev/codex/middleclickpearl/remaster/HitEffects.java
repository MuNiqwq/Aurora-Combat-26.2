package dev.codex.middleclickpearl.remaster;

import dev.codex.middleclickpearl.AuroraClient;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class HitEffects {
    private record Strike(LivingEntity target,long start,long duration,boolean reverse) {}
    private static final ArrayList<Strike> strikes=new ArrayList<>();
    private static boolean reverse;

    public static void hit(LivingEntity target) {
        var cfg=AuroraClient.config;
        if(!cfg.impactEnabled || cfg.impactPlayersOnly && !(target instanceof Player))return;
        reverse=!reverse;
        strikes.add(new Strike(target,System.nanoTime(),(long)(cfg.impactDuration*1e9),reverse));
    }

    public static void tick(Minecraft client) {
        if(strikes.isEmpty())return;
        long now=System.nanoTime();
        strikes.removeIf(s->!AuroraClient.config.impactEnabled || s.target.level()!=client.level || now-s.start>=s.duration);
    }

    static boolean active(){return !strikes.isEmpty();}

    static void draw(RemasterRenderer.Mesh mesh,float delta) {
        long now=System.nanoTime();
        var cfg=AuroraClient.config;
        for(var s:strikes) {
            float t=(float)(now-s.start)/s.duration;
            if(t>=1)continue;
            var target=s.target;
            Vec3 at=target.getPosition(delta).add(0,target.getBbHeight()*.59,0);
            Vec3 dir=mesh.camera.subtract(at);
            double radius=target.getBbWidth()*.72+.08;
            if(dir.length()<=radius)continue;
            at=at.add(dir.normalize().scale(radius));
            var center=mesh.view(at.x,at.y,at.z);
            float size=(float)cfg.impactSize*.77f*Math.clamp(target.getBbHeight()/1.8f,.55f,1.45f);
            mesh.progress=t;
            mesh.opacity=1;
            for(int index:QUAD) {
                float x=(index&1)==0?-1:1,y=(index&2)==0?-1:1;
                mesh.vertex(new org.joml.Vector3f(center.x+x*size,center.y+y*size,center.z),
                        s.reverse?-x:x,y,cfg.impactStyle/255f,cfg.impactColor/255f);
            }
        }
    }
    private static final int[] QUAD={0,1,2,2,1,3};
}
