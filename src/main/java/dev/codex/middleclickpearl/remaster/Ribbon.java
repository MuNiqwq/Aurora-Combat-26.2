package dev.codex.middleclickpearl.remaster;

import dev.codex.middleclickpearl.config.CombatConfig.Trail;
import dev.codex.middleclickpearl.effect.LightTrail;
import org.joml.Vector3f;

final class Ribbon {
    private final RemasterRenderer.Mesh m;
    private final Trail cfg;
    private final Vector3f a=new Vector3f(),b=new Vector3f();
    private float u,alpha;
    private boolean start=true;
    private final float style;

    Ribbon(RemasterRenderer.Mesh m,Trail cfg,float ticks){
        this(m,cfg,ticks,cfg.ribbon);
    }
    Ribbon(RemasterRenderer.Mesh m,Trail cfg,float ticks,int trailId){
        this.m=m;this.cfg=cfg;
        style=trailId/255f;
        m.progress=cfg.trailSpin?(ticks%40)/40:0;
    }

    void draw(LightTrail trail,float delta){
        for(var flight:trail.flights){
            if(flight.path.size()<2)continue;
            start=true;
            var last=flight.path.getLast();
            LightTrail.Knot prev=null;
            for(var k:flight.path){
                var pos=k.pos();
                float d=k.distance();
                if(k==last && k.born()==trail.time){
                    pos=prev.pos().lerp(pos,delta);
                    d=prev.distance()+delta*(d-prev.distance());
                }
                float life=1-Math.max(0,trail.time-1+delta-k.born())/flight.lifetime;
                if(k!=last && flight.offset!=net.minecraft.world.phys.Vec3.ZERO){
                    double shift=Math.clamp((9-pos.distanceTo(m.camera))/7,0,1);
                    pos=pos.add(flight.offset.scale(shift*Math.min(1,(last.distance()-d)*.5)));
                }
                var v=m.view(pos.x,pos.y,pos.z);
                if(v.z>-.25f)start=true;
                else point(v,d,life*(float)Math.clamp((-v.z-.3)*1.3,0,1));
                prev=k;
            }
        }
    }

    void preview(float seconds){
        float head=seconds*.64f;
        float length=cfg.trailLife*.00112f;
        for(int i=0;i<=72;i++){
            float t=i/72f;
            if(t>head || t<head-length)continue;
            point(new Vector3f((t-.5f)*10, 1.15f-(t-.5f)*(t-.5f)*10f,-1),t*10,1-(head-t)/length);
        }
    }

    private void point(Vector3f v,float d,float fade){
        float s=(float)(d/cfg.trailSpacing);
        float radius=(float)cfg.trailSize*(m.sx==1?1f:1.55f)*(.35f+.65f*Math.max(0,fade));
        float nx=0,ny=radius;
        if(!start){
            float dx=v.x*(a.z/v.z)-.5f*(a.x+b.x),dy=v.y*(a.z/v.z)-.5f*(a.y+b.y);
            float len=(float)Math.hypot(dx,dy);
            if(len>.0001f){nx=-dy/len*radius;ny=dx/len*radius;}
            if((a.x-b.x)*nx+(a.y-b.y)*ny<0){nx=-nx;ny=-ny;}
        }
        var c=new Vector3f(v.x+nx,v.y+ny,v.z);
        var e=new Vector3f(v.x-nx,v.y-ny,v.z);
        if(!start){
            m.opacity=alpha;
            m.vertex(a,u,1,style,0);m.vertex(b,u,-1,style,0);
            m.opacity=fade;
            m.vertex(c,s,1,style,0);m.vertex(c,s,1,style,0);m.vertex(e,s,-1,style,0);
            m.opacity=alpha;m.vertex(b,u,-1,style,0);
        }
        start=false;
        a.set(c);b.set(e);u=s;alpha=fade;
    }
}
