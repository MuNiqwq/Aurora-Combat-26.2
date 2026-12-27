package dev.codex.middleclickpearl;

import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.rendererer.SubmitNodeCollector;
import net.minecraft.client.rendererer.rendertype.RenderType;
import net.minecraft.client.rendererer.rendertype.RenderTypes;
import net.minecraft.client.rendererer.texture.DynamicTexture;
import net.minecraft.client.rendererer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Quaternionf;

final class Reshaper {
    private static final String ROOT="assets/delta_reshaper/";
    private record Motion(int frames,float duration,float rate,float[] data) {}
    private final Map<String,Motion> motions=new HashMap<>();
    private final List<Part> parts=new ArrayList<>();
    private final Matrix4f[] pose=new Matrix4f[10];
    private final Vector3f pos=new Vector3f(),tmp=new Vector3f(),scale=new Vector3f();
    private final Quaternionf rotation=new Quaternionf(),next=new Quaternionf();

    private static DataInputStream binary(ZipFile zip,String path) throws IOException {
        return new DataInputStream(new BufferedInputStream(zip.getInputStream(zip.getEntry(ROOT+path+".bin"))));
    }
    private static float[] floats(DataInputStream in,int count) throws IOException {
        float[] result=new float[count];
        for(int i=0;i<count;i++)result[i]=in.readFloat();
        return result;
    }

    Reshaper(ZipFile zip,Path pack,BladeAudio audio) throws IOException {
        Arrays.setAll(pose,i->new Matrix4f());
        var sounds=LrBlade.json(zip,ROOT+"sounds");
        var cues=LrBlade.json(zip,ROOT+"motion/audio");
        for(var entry:cues.entrySet()) {
            String key=entry.getKey();
            for(var value:entry.getValue().getAsJsonArray()) {
                var cue=value.getAsJsonObject();
                audio.add(key,cue.get("time").getAsFloat(),pack,ROOT+"sounds/",sounds.getAsJsonObject(cue.get("event").getAsString()).getAsJsonArray("sounds"));
            }
            try(var in=binary(zip,"motion/"+key)) {
                if(in.readInt()!=0x48534131)throw new IOException("Expected HSA1");
                int frames=in.readInt(),joints=in.readInt();
                float duration=in.readFloat(),rate=in.readFloat();
                motions.put(key,new Motion(frames,duration,rate,floats(in,frames*joints*10)));
            }
        }
        String[] names={"original_blade","original_body","original_screen"};
        try(var in=binary(zip,"mesh/reshaper")) {
            if(in.readInt()!=0x48534d31)throw new IOException("Expected HSM1");
            in.readInt();
            int count=in.readInt();
            for(int i=0;i<count;i++) {
                int mat=in.readInt();
                String name=names[mat];
                var tex=Identifier.fromNamespaceAndPath("middleclickpearl","reshaper/"+name);
                try(var file=zip.getInputStream(zip.getEntry(ROOT+"textures/melee/"+name+".png"))) {
                    Minecraft.getInstance().getTextureManager().register(tex,new DynamicTexture(()->name,NativeImage.read(file)));
                }
                parts.add(new Part(in,RenderTypes.entityCutoutNoCull(tex),mat));
            }
        }
    }

    private static final class Part {
        final RenderType layer;
        final int material;
        final float[] src,dst;
        final int[] bones,indices;
        final Vector3f p=new Vector3f(),n=new Vector3f(),tmp=new Vector3f();

        Part(DataInputStream in,RenderType layer,int mat) throws IOException {
            this.layer=layer;
            material=mat;
            int vertices=in.readInt();
            indices=new int[in.readInt()];
            src=floats(in,vertices*12);
            dst=new float[vertices*6];
            bones=new int[vertices*4];
            for(int i=0;i<bones.length;i++)bones[i]=in.readInt();
            for(int i=0;i<indices.length;i++)indices[i]=in.readInt();
        }

        void draw(PoseStack.Pose entry,VertexConsumer out,Matrix4f[] matrices,int light) {
            for(int i=0,k=0;i<src.length;i+=12,k+=6) {
                p.zero();n.zero();
                for(int j=0;j<4;j++) {
                    float w=src[i+8+j];
                    if(w==0)continue;
                    Matrix4f m=matrices[bones[i/3+j]];
                    p.fma(w,m.transformPosition(tmp.set(src[i],src[i+1],src[i+2])));
                    n.fma(w,m.transformDirection(tmp.set(src[i+3],src[i+4],src[i+5])));
                }
                dst[k]=p.x;dst[k+1]=p.y;dst[k+2]=p.z;
                dst[k+3]=n.x;dst[k+4]=n.y;dst[k+5]=n.z;
            }
            for(int i=0;i<indices.length;i+=3)for(int j=0;j<4;j++) {
                int v=indices[i+Math.min(j,2)],k=v*6;
                out.addVertex(entry,dst[k],dst[k+1],dst[k+2]).setColor(-1).setUv(src[v*12+6],src[v*12+7])
                   .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(entry,dst[k+3],dst[k+4],dst[k+5]);
            }
        }
    }

    float duration(String action) { return motions.get(action).duration; }

    private void sample(Motion clip,float t) {
        float frame=Math.min(clip.frames-1,t*clip.rate);
        int a=(int)frame,b=Math.min(a+1,clip.frames-1);
        float alpha=frame-a;
        float[] f=clip.data;
        for(int i=0;i<pose.length;i++) {
            int k=(a*pose.length+i)*10,l=(b*pose.length+i)*10;
            pos.set(f[k],f[k+1],f[k+2]).lerp(scale.set(f[l],f[l+1],f[l+2]),alpha);
            rotation.set(f[k+3],f[k+4],f[k+5],f[k+6]).slerp(next.set(f[l+3],f[l+4],f[l+5],f[l+6]),alpha);
            scale.set(f[k+7],f[k+8],f[k+9]).lerp(tmp.set(f[l+7],f[l+8],f[l+9]),alpha);
            pose[i].translationRotateScale(pos,rotation,scale);
        }
    }

    private static final int[][] FACES={{2,3,1,0},{3,7,5,1},{7,6,4,5},{6,2,0,4},{6,7,3,2},{0,1,5,4}};
    private static final int[] U={4,0,12,8,4,8}, SLIM_U={4,0,11,7,4,7};
    private static final int[][] NORMAL={{0,0,-1},{1,0,0},{0,0,1},{-1,0,0},{0,1,0},{0,-1,0}};
    static void arm(PoseStack.Pose entry,VertexConsumer out,int light,boolean right,boolean slim) {
        for(int f=0;f<6;f++)for(int j=0;j<4;j++) {
            int b=FACES[f][j];
            int width=slim && f!=1 && f!=3?3:4;
            int u=(right?40:32)+(slim?SLIM_U:U)[f]+(j==1||j==2?width:0);
            int v=(right?16:48)+(f<4?(j>1?16:4):(j>1?4:0));
            int[] n=NORMAL[f];
            out.addVertex(entry,((b&1)==0?-1:1)*(slim?.045f:.055f),(b&2)==0?0:.30f,(b&4)==0?-.055f:.055f)
                .setColor(-1).setUv(u/64f,v/64f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(entry,n[0],n[1],n[2]);
        }
    }

    void render(PoseStack m,SubmitNodeCollector q,RenderType skin,int light,int side,String action,float time,String move,float phase,boolean offhand,boolean slim) {
        var clip=motions.get(action);
        if(time>=clip.duration) {
            clip=motions.get(move);
            time=phase%clip.duration;
        }
        sample(clip,time);
        var cfg=AuroraClient.config;
        m.pushPose();
        m.translate(side*(float)cfg.bladeX,(float)cfg.bladeY,0);
        m.scale(side*(float)cfg.bladeSize,(float)cfg.bladeSize,1);
        for(var part:parts)q.submitCustomGeometry(m,part.layer,(entry,out)->part.draw(entry,out,pose,part.material==2?0xf000f0:light));
        for(int i=8;i<(offhand?9:10);i++) {
            boolean right=i==8;
            m.pushPose();
            m.mulPose(pose[i]);
            q.submitCustomGeometry(m,skin,(entry,out)->arm(entry,out,light,right,slim));
            m.popPose();
        }
        m.popPose();
    }
}
