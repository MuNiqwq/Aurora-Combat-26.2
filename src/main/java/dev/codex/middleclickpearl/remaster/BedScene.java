package dev.codex.middleclickpearl.remaster;

import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.BedEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class BedScene {
    private final RemasterRenderer.Mesh mesh;
    private final Vec3 origin;
    private final float t,style;
    private final double dx,dz;
    private final Vector3f temp=new Vector3f();

    private BedScene(RemasterRenderer.Mesh mesh,BedEffects.Scene scene,float progress) {
        this.mesh=mesh;

        origin=scene.origin();
        style=(scene.style().ordinal()-1)/255f;
        t=mesh.progress=Math.min(1,progress);
        double angle=scene.facing();
        dx=Math.sin(angle);dz=Math.cos(angle);
        mesh.opacity=smooth(t*9)*(1-smooth((t-.78f)/.22f));
    }

    static void draw(RemasterRenderer.Mesh mesh,float delta) {
        draw(mesh,AuroraClient.BEDS.scene,AuroraClient.BEDS.progress(delta));
    }
    static void draw(RemasterRenderer.Mesh mesh,BedEffects.Scene scene,float progress){
        BedScene s=new BedScene(mesh,scene,progress);
        float t=s.t;
        var choice=scene.style();
        float rise=smooth(t*4);
        float r=1+4.6f*smooth(t*2.9f);
        s.ground(r);
        s.panel(0,4.8f,-.4f,2.6f,5.1f,2);
        if(choice==BedEffects.Style.SHRINE) {
            s.panel(0,3.05f,-2.2f,4.75f,3.15f,0);
            for(int i=2;i>=0;i--) {
                float y=smooth((t-.064f*i)*5);
                float scale=1-.16f*i;
                s.panel(0,2.15f*scale*y,-i*.82f,3.5f*scale,2.15f*scale*y,6+i);
            }
        } else {
            float y=choice==BedEffects.Style.ECLIPSE?3.15f:2.85f;
            float w=choice==BedEffects.Style.GLACIER?5.5f:5.05f;
            s.panel(0,y*rise,-.18f,w*(.62f+.38f*rise),3.2f*(.45f+.55f*rise),0);
        }
        if(choice==BedEffects.Style.GLACIER)s.ice();
        s.fragments(choice);
    }

    private static float smooth(float x){x=Math.clamp(x,0,1);return x*x*(3-2*x);}

    // Keep the world basis captured when the bed broke.
    private void point(float x,float y,float z,float u,float v,int kind) {
        temp.set((float)(origin.x-mesh.camera.x+dz*x+dx*z),(float)(origin.y-mesh.camera.y+y),(float)(origin.z-mesh.camera.z-dx*x+dz*z));
        mesh.view.transformPosition(temp);
        mesh.vertex(temp,u,v,style,kind/255f);
    }

    private static final int[] QUAD={0,1,2,2,1,3};
    private void panel(float x,float y,float z,float w,float h,int kind) {
        for(int i:QUAD) {
            int u=(i&1)*2-1,v=(i&2)-1;
            point(x+w*u,y+h*v,z,u,v,kind);
        }
    }
    private void ground(float r) {
        for(int i:QUAD) {
            int u=(i&1)*2-1,v=(i&2)-1;
            point(u*r,-.18f,v*r,u,v,1);
        }
    }

    private void ice() {
        float breakUp=smooth((t-.74f)/.25f);
        for(int i=0;i<13;i++) {
            double a=i*2.39996;
            float x=(float)Math.cos(a),z=(float)Math.sin(a);
            float radius=(float)Math.sqrt(i/12f);
            float grow=smooth((t-.12f*radius)*4.3f);
            float h=grow*(5.3f-radius*2.8f+(float)Math.sin(i*5)*.55f);
            float w=(.78f-.39f*radius)*grow*(1-breakUp);
            float bx=x*radius*2.5f,bz=z*radius*1.55f;
            float drift=radius*(1.4f+2*breakUp);
            float base=breakUp*(1.6f+radius*2)-.24f;
            for(int j=0;j<5;j++){
                double b=j*1.256637+a;
                float x0=bx+w*(float)Math.cos(b),z0=bz+w*(float)Math.sin(b);
                float x1=bx+w*(float)Math.cos(b+1.256637),z1=bz+w*(float)Math.sin(b+1.256637);
                float sx=x*drift*.7f,sz=z*drift*.7f;
                int kind=10+j;
                for(int k:QUAD) {
                    boolean hi=(k&2)!=0;
                    point(((k&1)==0?x0:x1)+(hi?sx:0),base+(hi?h*.72f:0),((k&1)==0?z0:z1)+(hi?sz:0),k&1,hi?.72f:0,kind);
                }
                point(x0+sx,base+h*.72f,z0+sz,0,.72f,kind);
                point(x1+sx,base+h*.72f,z1+sz,1,.72f,kind);
                point(bx+x*drift,base+h,bz+z*drift,.5f,1,kind);
            }
        }
    }

    private void fragments(BedEffects.Style choice) {
        for(int i=0;i<66;i++){
            float seed=(i*.618034f)%1,phase=(t*(1.04f+seed*.72f)+i*.38197f)%1;
            double a=i*2.39996;
            float x=(float)Math.cos(a),z=(float)Math.sin(a);
            float radius=(1+3.6f*seed)*smooth(t*5);
            float y=phase*5.8f;
            float size=(float)Math.sin(phase*Math.PI)*(.044f+.083f*seed);
            int kind=3;
            if(choice==BedEffects.Style.SHRINE) {
                y=6-y;
                x+=.28f*(float)Math.sin(phase*7+i);
                kind=5;
            }else if(choice==BedEffects.Style.ECLIPSE) {
                radius*=1-phase;
                y=3.15f+(y-3)*(1-phase);
            }else if(choice==BedEffects.Style.GLACIER) {
                size*=1.4f;
                kind=4;
            }
            panel(x*radius,y,z*radius*.52f,size,size*1.45f,kind);
        }
    }
}
