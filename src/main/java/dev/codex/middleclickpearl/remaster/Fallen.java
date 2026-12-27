package dev.codex.middleclickpearl.remaster;

import org.joml.Matrix4f;
import org.joml.Vector3f;

final class Fallen {
    private final RemasterRenderer.Mesh mesh;
    private final Vector3f point=new Vector3f();
    private final Vector3f[] corners=new Vector3f[8];
    private static final int[][] FACES={{4,5,7,6},{1,0,2,3},{0,4,6,2},{5,1,3,7},{6,7,3,2},{0,1,5,4}};
    private static final int[] TRI={0,1,2,0,2,3};
    private static float ease(float a,float b,float t){float v=Math.clamp((t-a)/(b-a),0,1);return v*v*(3-2*v);}
    private static float sin(float a){return (float)Math.sin(a);}
    private static float arc(float a,float b,float t){return sin((float)Math.PI*Math.clamp((t-a)/(b-a),0,1));}
    private final int style;
    private final float t;
    private final RemasterEngine.Finish f;

    Fallen(RemasterRenderer.Mesh m,RemasterEngine.Finish f,float t){
        this.mesh=m;this.f=f;this.t=t;
        style=f.style.ordinal()-RemasterStyle.JUDGMENT.ordinal();
        for(int i=0;i<8;i++)corners[i]=new Vector3f();
    }
    void body(){
        float wind=arc(0,.28f,t),hit=ease(.26f,.43f,t),fall=hit;
        float lift=0,yaw=0,roll=0,pitch=0,head=0,arm=0,elbow=.12f,leg=0,knee=0,splay=.13f,twist=0,reach=0,scale=1,side=0;
        float tremor=sin(t*54)*arc(.18f,.47f,t)*.045f;
        switch(style){
            case 0,11 -> {
                float time=style==0?t:t<.39f?t*1.48f:t<.62f?.577f-(t-.39f)*1.75f:.175f+(t-.62f)*1.82f;
                float brace=arc(.12f,.51f,time);
                fall=ease(.29f,.48f,time);
                float crush=ease(.21f,.35f,time);
                lift=.14f*arc(.015f,.25f,time)-.28f*crush*(1-fall)+.09f*arc(.48f,.57f,time);
                pitch=-.34f*arc(0,.26f,time)+1.57f*fall;
                head=-.57f*arc(0,.22f,time)+.48f*brace-.07f*fall;
                knee=1.56f*brace;leg=.44f*brace;
                splay+=.79f*brace+.53f*fall;arm=.77f*brace-.074f*fall;elbow+=.48f*brace-.05f*fall;
                head-=.16f*arc(.425f,.555f,time);
                knee+=.37f*arc(.44f,.63f,time);
                yaw=.34f*fall;twist=.24f*brace;
            }
            case 1 -> {fall=0;float u=ease(.18f,.89f,t);lift=u*.9f;pitch=-u*1.4f;roll=u*5;scale=1-.99f*u*u;arm=1.65f*u;leg=.77f*u;knee=.95f*u;splay+=.7f*u;head=-.47f*u;}
            case 2 -> {fall=0;float u=ease(.02f,.31f,t);leg=.35f*u;knee=.68f*u;pitch=.27f*u;head=.35f*u;arm=.88f*u;elbow=1.19f*u;splay=-.41f*u;lift=-.06f*u;twist=.18f*u;}
            case 3 -> {float u=ease(.13f,.65f,t);fall=ease(.55f,.67f,t);lift=1.48f*arc(.1f,.67f,t)+.14f*arc(.67f,.76f,t);pitch=-7.854f*u;arm=-.04f*u;reach=.86f*arc(.12f,.64f,t);knee=1.2f*arc(.18f,.6f,t);leg=knee*.78f;splay+=.82f*u;head=-.35f*wind;}
            case 4 -> {fall=0;float u=ease(.09f,.32f,t);lift=-.34f*u;knee=u*1.56f;leg=.79f*u;pitch=.41f*u;head=-.64f*u;arm=.98f*u;reach=1.17f*u;elbow=.55f*u;twist=.28f*u;}
            case 5 -> {float u=ease(.04f,.29f,t)*(1-ease(.46f,.68f,t));fall=ease(.52f,.69f,t);lift=.82f*u;head=.49f*u;arm=2.5f*u;elbow=.32f*u;pitch=.24f*u+1.57f*fall;splay+=.64f*u+.9f*fall;knee=.51f*u;roll=.16f*sin(13*t)*u;}
            case 6 -> {fall=0;float u=ease(.05f,.94f,t);lift=u*1.66f;roll=u*7.4f;yaw=u*13;arm=.28f;reach=.83f*u;splay+=1.22f*u;knee=.84f*u;leg=.78f*u;scale=1-ease(.63f,.95f,t);}
            case 7 -> {fall=ease(.31f,.57f,t);float u=arc(.08f,.53f,t);pitch=-1.57f*fall-.39f*u;twist=.48f*u;head=.38f*u;leg=.75f*u;knee=1.37f*u;lift=-.24f*u+.05f*arc(.57f,.64f,t);splay+=.7f*fall;arm=1.25f*u;elbow=1.12f*u;}
            case 8 -> {fall=0;float u=ease(.05f,.33f,t);yaw=.36f*u;head=.54f*u;splay+=1.37f*u;arm=.38f*u;lift=.26f*u;leg=.32f*u;knee=.58f*u;}
            case 9 -> {fall=0;float u=ease(.17f,.91f,t);lift=.37f*wind-2.35f*u;arm=2.44f*u+.4f;reach=.83f*sin(t*18);leg=.67f*u;knee=.95f*u;head=-.47f;roll=.19f*sin(t*9);splay=.3f;}
            case 10 -> {fall=ease(.31f,.65f,t);float u=arc(.14f,.64f,t);roll=1.57f*fall;side=-.43f*fall;twist=-.88f*u;arm=1.2f*u;elbow=1.1f*u;head=.51f*u;knee=.85f*u;leg=.67f*u;splay=-.18f*u;}
        }
        float y=.753f-.587f*fall+lift;
        if(style==10)y+=.104f*fall;
        if(style==5 || style==0 || style==11)head-=.06f*fall;
        if(style==7 || style==3)head+=.12f*fall;
        var base=mesh.model(f.origin).rotateY((float)Math.toRadians(-f.yaw)).scale(f.scale)
                .translate(side,y,0).rotateZ(roll).rotateX(pitch);
        int w=f.slim?3:4;
        if(style!=9 && style!=1 && style!=6){
            float low=Float.POSITIVE_INFINITY;
            for(int s=-1;s<=1;s+=2){
                var foot=new Matrix4f(base).translate(s*.125f,0,0).rotateZ(s*(.047f+.11f*fall)).rotateX(-leg+s*(1-fall)*.09f)
                        .translate(0,-.375f,0).rotateX(knee).translate(0,-.375f,0);
                low=Math.min(low,foot.m31()-.125f*(Math.abs(foot.m01())+Math.abs(foot.m21())));
            }
            float correction=(float)(f.origin.y-mesh.camera.y)-low;
            if(correction>0)base.m31(base.m31()+correction);
        }
        var chest=new Matrix4f(base).rotateX(-.11f*fall*Math.signum(pitch)).rotateY(twist).rotateZ(tremor);
        part(chest,8,12,4,0,16,16,16,32);
        var skull=new Matrix4f(chest).translate(0,.75f,0).rotateX(head).rotateY(-twist*.48f+.49f*fall);
        part(skull,8,8,8,0,0,0,32,0);
        for(int s=-1;s<=1;s+=2){
            float bend=arm+reach*s;
            if(style==0 || style==11)bend+=s*.11f*sin(fall*3.14159f);
            var upper=new Matrix4f(chest).translate(s*(4+w*.5f)/16,.75f,0).rotateZ(s*splay).rotateX(-bend);
            limb(upper,w,s<0?40:32,s<0?16:48,s<0?40:48,s<0?32:48,-elbow);
            var thigh=new Matrix4f(base).translate(s*.125f,0,0).rotateZ(s*(.047f+.11f*fall)).rotateX(-leg+s*(1-fall)*.09f);
            limb(thigh,4,s<0?0:16,s<0?16:48,0,s<0?32:48,knee);
        }
    }
    private void limb(Matrix4f joint,int w,int u,int v,int outerU,int outerV,float bend){
        joint.translate(0,-.375f,0);
        part(joint,w,6,4,0,u,v,outerU,outerV);
        joint.rotateX(bend).translate(0,-.375f,0);
        part(joint,w,6,4,6,u,v,outerU,outerV);
    }
    private void part(Matrix4f mat,int w,int h,int d,int offset,int u,int v,int ou,int ov){
        box(mat,w,h,d,offset,u,v,0);
        box(mat,w,h,d,offset,ou,ov,h==8?.024f:.009f);
    }
    private void box(Matrix4f mat,int w,int h,int d,int offset,int u,int v,float pad){
        float x=w/32f+pad,z=d/32f+pad;
        for(int i=0;i<8;i++){
            Vector3f pt=corners[i].set((i&1)==0?-x:x,(i&2)==0?-pad:h/16f+pad,(i&4)==0?-z:z);
            mat.transformPosition(pt);
        }
        for(int face=0;face<6;face++){
            int start=u+switch(face){case 0,4->d;case 1->2*d+w;case 2->0;default->d+w;};
            int top=v+(face<4?d+offset:0);
            int width=face==2||face==3?d:w;
            for(int idx:TRI){
                point.set(corners[FACES[face][idx]]);
                float height=(point.y+(float)(mesh.camera.y-f.origin.y))/f.scale;
                mesh.view.transformPosition(point);
                mesh.opacity=face==4?1:face==0?.94f:face==5?.56f:.77f;
                mesh.vertex(point,(start+(idx==1||idx==2?width:0))/64f,(top+(idx<2?(face<4?h:d):0))/64f,
                        Math.clamp(height/2,0,1),style/255f);
            }
        }
    }
}
