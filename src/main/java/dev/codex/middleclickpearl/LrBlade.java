package dev.codex.middleclickpearl;

import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.render.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class LrBlade {
    private static final Path DIR=FabricLoader.getInstance().getConfigDir().resolve("aurora-blades");
    private static final Path[] PACKS={DIR.resolve("lrtactical-forge-1.20.1-0.4.4.jar"),DIR.resolve("DeltaForce Melee Pack-0.2.0.jar"),DIR.resolve("delta-reshaper-1.3.0-original-forge-1.20.1.jar"),DIR.resolve("Valorant Knife Pack-0.1.0.jar"),DIR.resolve("apex-duet-fabric-2.21.0+26.3.jar")};
    private static final String[] IDS={"karambit","dagger","annihil","cobra_vanguard","executor","mercy","null_annihil","polaris","quenching","shadowkiller","silencefd","thieve_sea","treasure_kn","reshaper","desire_blade","eternal_axe","eternal_karambit","future_butterfly","future_dagger","thunder_hammer","twin_blades","fox_blades","grand_slam","butterfly_knife"};
    public static final String[] NAMES={"","","暗星","影锋","处刑者","怜悯","免费暗星","北极星","龙牙","赤枭","战术匕首","黑海","信条","重塑","悲悯之刃","金琅斧","紫金爪刀","RGX蝴蝶刀","RGX匕首","神罚战锤","绝命二重奏","稚狐夜刃","棒球棍","蝴蝶刀"};
    // Start of the recovery, in seconds. Rows follow IDS, columns follow the three melee clips.
    private static final float[][] RECOVERY={
        {.45f,.42f,.46f},{.32f,.32f,.51f},{.75f,.75f,1.0417f},{.50f,.42f,.67f},
        {.75f,.9848f,.6667f},{.38f,.38f,.45f},{.75f,.75f,1.0417f},{1f,.4583f,1.0417f},
        {1.0069f,.9375f,.9833f},{.58f,.5417f,1.0417f},{.50f,.46f,.46f},{.45f,.42f,.70f},
        {.75f,.5f,.9167f},{.572379f,.593743f,.922723f},
        {.44f,.57f,1.2f},{.58f,.58f,.65f},{.7f,.5667f,.7333f},{.6f,.6f,1.1f},{.62f,.48f,.53f},{.58f,.58f,.65f},
        {.32f,.32f,.38f},{.32f,.32f,.38f},{.38f,.38f,.4f},{.3f,.3f,.34f}
    };
    private final float[] recovery;
    public static void cycle(Minecraft client) {
        var cfg=AuroraClient.config;
        var list=cfg.bladePool;
        int start=list.indexOf(cfg.bladeModel);
        for(int i=1;i<=list.size();i++){
            int id=list.get((start+i)%list.size());
            if(!available(id))continue;
            if(id!=cfg.bladeModel) {
                cfg.bladeModel=id;
                cfg.save();
            }
            client.player.displayClientMessage(net.minecraft.network.chat.Component.literal("刀皮  /  "+NAMES[id-3]),true);
            return;
        }
        client.player.displayClientMessage(net.minecraft.network.chat.Component.literal("请先在刀皮页勾选轮换刀皮"),true);
    }
    private static final LrBlade[] rigs=new LrBlade[IDS.length];
    private static LrBlade current;
    private static final boolean[] failed=new boolean[IDS.length];
    private final BladeAudio audio=new BladeAudio();
    private ApexKnife apex;
    private Reshaper reshaper;
    private boolean alternate;
    private static final Path[] opened=new Path[PACKS.length];
    private static Path pack(int id) throws IOException {
        int index=id>=20?4:id>=14?3:id<2?0:id==13?2:1;
        if(index==0)return PACKS[0];
        if(opened[index]==null) {
            // ZipFile needs a seekable file. Never load classes from these archives.
            String path="/aurora-packs/"+PACKS[index].getFileName()+".bin";
            try(var stream=LrBlade.class.getResourceAsStream(path)) {
                if(stream==null)throw new FileNotFoundException(path);
                Path temp=Files.createTempFile("aurora-blades-", ".bin");
                temp.toFile().deleteOnExit();
                Files.copy(stream,temp,StandardCopyOption.REPLACE_EXISTING);
                opened[index]=temp;
            }
        }
        return opened[index];
    }
    private static final Vector3f ZERO=new Vector3f(),ONE=new Vector3f(1);
    private static final float DEG=(float)Math.PI/180;
    private final ArrayList<Bone> bones=new ArrayList<>();
    private final Map<String,Clip> clips=new HashMap<>();
    private final Vector3f eye=new Vector3f();
    private final RenderType layer;
    private static boolean inspectRequested;
    private static boolean previewing;
    public static int previewId=-1;
    public static void preview(int id){
        if(previewId==id)return;
        if(id<0 || previewId<0)unequip();
        previewId=id;
        previewing=id>=0;
        inspectRequested=previewing;
    }
    public static void inspect() { inspectRequested=true; }
    private long started,attackAt;
    private boolean sprint;
    private float changedAt;
    private float previousSwing;
    private int combo,segment;
    private String action="draw";

    public static boolean available(int model) { return model>=5 && !failed[model-3]; }
    private static int visible=-1;
    private static long retractAt;
    public static void unequip() { visible=-1;retractAt=0;inspectRequested=false; if(current!=null)BladeAudio.stop(); current=null; }

    private record Key(float time,Vector3f in,Vector3f out,boolean smooth) {}
    private record Clip(float length,Map<String,Track[]> tracks) {}

    private static Vector3f vec(JsonElement e) {
        if(e==null)return ZERO;
        if(e.isJsonPrimitive())return new Vector3f(e.getAsFloat());
        var a=e.getAsJsonArray();
        return new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat());
    }

    private static class Track {
        final ArrayList<Key> keys=new ArrayList<>();
        Track(JsonElement channel) {
            if(!channel.isJsonObject()) {
                var v=vec(channel);
                keys.add(new Key(0,v,v,false));
                return;
            }
            for(var entry:channel.getAsJsonObject().entrySet()) {
                var v=entry.getValue();
                var obj=v.isJsonObject()?v.getAsJsonObject():null;
                var post=vec(obj==null?v:obj.get("post"));
                keys.add(new Key(Float.parseFloat(entry.getKey()),obj!=null && obj.has("pre")?vec(obj.get("pre")):post,
                        post,obj!=null && obj.has("lerp_mode") && "catmullrom".equals(obj.get("lerp_mode").getAsString())));
            }
            keys.sort(Comparator.comparingDouble(Key::time));
        }

        void sample(float time,Vector3f dst) {
            int i=0;
            while(i+1<keys.size() && time>=keys.get(i+1).time)i++;
            Key a=keys.get(i);
            if(time<a.time || i+1==keys.size()) {dst.set(time<a.time?a.in:a.out);return;}
            Key b=keys.get(i+1);
            float t=(time-a.time)/(b.time-a.time);
            if(!a.smooth && !b.smooth) {dst.set(a.out).lerp(b.in,t);return;}
            float t2=t*t,t3=t*t2;
            dst.set(keys.get(Math.max(0,i-1)).out).mul(.5f*(-t+2*t2-t3))
               .fma(1-2.5f*t2+1.5f*t3,a.out).fma(.5f*t+2*t2-1.5f*t3,b.in)
               .fma(.5f*(t3-t2),keys.get(Math.min(keys.size()-1,i+2)).in);
        }
    }

    static JsonObject json(ZipFile zip,String name) throws IOException {
        try(var in=zip.getInputStream(zip.getEntry(name+".json"))) {
            return JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private LrBlade(int indexId) throws IOException {
        recovery=RECOVERY[indexId];
        String id=IDS[indexId];
        Path PACK=pack(indexId);
        String ROOT=indexId>=14?"assets/wtyj/":indexId<2?"assets/lrtactical/":"assets/delta_wt/";
        try(var zip=new ZipFile(PACK.toFile())) {
            if(indexId>=20){
                apex=new ApexKnife(zip,PACK,indexId-20,audio);
                layer=null;
                return;
            }
            if(indexId==13) {
                reshaper=new Reshaper(zip,PACK,audio);
                layer=null;
                return;
            }
            var geo=json(zip,ROOT+"geo_models/melee/"+id+"_geo").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            int width=geo.getAsJsonObject("description").get("texture_width").getAsInt();
            Map<String,Bone> index=new HashMap<>();
            for(var value:geo.getAsJsonArray("bones")) {
                var b=value.getAsJsonObject();
                String name=b.get("name").getAsString();
                if(name.equals("idle_view"))eye.set(vec(b.get("pivot")));
                Bone parent=b.has("parent")?index.get(b.get("parent").getAsString()):null;
                if(parent==null && !name.equals("root"))continue;
                Bone bone=new Bone(name,parent,b,width);
                bones.add(bone);
                index.put(name,bone);
            }
            var anim=json(zip,ROOT+"animations/melee/"+id+".animation").getAsJsonObject("animations");
            for(var entry:anim.entrySet()) {
                var data=entry.getValue().getAsJsonObject();
                if(data.has("sound_effects"))for(var cue:data.getAsJsonObject("sound_effects").entrySet()) {
                    var choice=new JsonObject();
                    String file=cue.getValue().getAsJsonObject().get("effect").getAsString();
                    if(file.equals("eternal_karambit_rotate_1"))file="wtyj:melee/eternal_karambit/"+file;
                    choice.addProperty("name",file);
                    var options=new JsonArray();
                    options.add(choice);
                    audio.add(entry.getKey(),Float.parseFloat(cue.getKey()),PACK,ROOT+"tacz_sounds/",options);
                }
                var tracks=new HashMap<String,Track[]>();
                if(data.has("bones"))for(var ch:data.getAsJsonObject("bones").entrySet()) {
                    if(!index.containsKey(ch.getKey()))continue;
                    var v=ch.getValue().getAsJsonObject();
                    Track[] tr=new Track[3];
                    String[] names={"position","rotation","scale"};
                    for(int i=0;i<3;i++)if(v.has(names[i]))tr[i]=new Track(v.get(names[i]));
                    if(indexId==14 && ch.getKey().equals("righthand") && v.has("scale") && v.get("scale").isJsonPrimitive() && v.get("scale").getAsFloat()==0)
                        tr[2]=new Track(JsonParser.parseString(entry.getKey().equals("static_idle")||entry.getKey().equals("draw")?"[1,1.5,1]":"[1,1,1]"));
                    tracks.put(ch.getKey(),tr);
                }
                clips.put(entry.getKey(),new Clip(data.has("animation_length")?data.get("animation_length").getAsFloat():1,tracks));
            }
            var tex=Identifier.fromNamespaceAndPath("middleclickpearl","lr/"+id);
            try(var in=zip.getInputStream(zip.getEntry(ROOT+"textures/melee/"+id+"_uv.png"))) {
                Minecraft.getInstance().getTextureManager().register(tex,new DynamicTexture(()->id,NativeImage.read(in)));
            }
            layer=RenderTypes.entityCutoutNoCull(tex);
        }
    }

    private static void rotate(Matrix4f m,Vector3f r) {
        m.rotateZYX(-r.z*DEG,r.y*DEG,-r.x*DEG);
    }

    private static final String[] SIDES={"north","east","south","west","up","down"};
    private static final int[][] CORNERS={{2,3,1,0},{3,7,5,1},{7,6,4,5},{6,2,0,4},{6,7,3,2},{0,1,5,4}};
    private static final int[][] NORMALS={{0,0,-1},{1,0,0},{0,0,1},{-1,0,0},{0,1,0},{0,-1,0}};
    private static final class Bone {
        final String name;
        final Bone parent;
        final Vector3f pivot,rotation;
        final Vector3f[] channels={new Vector3f(),new Vector3f(),new Vector3f()};
        final Vector3f extra=new Vector3f();
        final Matrix4f matrix=new Matrix4f();
        final boolean arm;
        final float[] mesh;
        int count;

        Bone(String name,Bone parent,JsonObject data,int width) {
            this.name=name;
            this.parent=parent;
            pivot=vec(data.get("pivot"));
            rotation=vec(data.get("rotation"));
            arm=name.endsWith("hand_pos");
            var cubes=data.getAsJsonArray("cubes");
            mesh=new float[cubes==null?0:cubes.size()*24*8];
            if(cubes!=null)for(var cube:cubes) bake(cube.getAsJsonObject(),width);
        }

        void bake(JsonObject c,int width) {
            Vector3f origin=vec(c.get("origin")),size=vec(c.get("size")),p=vec(c.get("pivot"));
            float expand=c.has("inflate")?c.get("inflate").getAsFloat():0;
            if(arm) {
                origin.x+=size.x*.13f;
                origin.z+=size.z*.13f;
                size.x*=.74f;
                size.z*=.74f;
                size.y-=.8f;
            }
            Matrix4f local=new Matrix4f().translation(p);
            rotate(local,vec(c.get("rotation")));
            local.translate(-p.x,-p.y,-p.z);
            var uv=c.get("uv");
            for(int f=0;f<6;f++){
                float u,v,du,dv;
                if(uv.isJsonArray()){
                    var a=uv.getAsJsonArray();
                    float dx=size.x,dy=size.y,dz=size.z;
                    float start=switch(f){case 0,4->dz;case 1->dz+dx;case 2->dz*2+dx;case 3->0;default->dz+dx;};
                    u=(a.get(0).getAsFloat()+start)/width;
                    v=(a.get(1).getAsFloat()+(f<4?dz:0))/width;
                    du=(f==1||f==3?dz:dx)/width;
                    dv=(f<4?dy:dz)/width;
                }else{
                    var face=uv.getAsJsonObject().getAsJsonObject(SIDES[f]);
                    if(face==null)continue;
                    var start=face.getAsJsonArray("uv");
                    var span=face.getAsJsonArray("uv_size");
                    u=start.get(0).getAsFloat()/width;v=start.get(1).getAsFloat()/width;
                    du=span.get(0).getAsFloat()/width;dv=span.get(1).getAsFloat()/width;
                }
                if(arm) {
                    boolean right=name.startsWith("right");
                    boolean slim=Minecraft.getInstance().player.getSkin().model()==net.minecraft.world.entity.player.PlayerModelType.SLIM;
                    u=((right?40:32)+(slim?new int[]{4,0,11,7,4,7}:new int[]{4,0,12,8,4,8})[f])/64f;
                    v=((right?16:48)+(f<4?4:0))/64f;
                    du=(slim && f!=1 && f!=3?3:4)/64f;dv=(f<4?12:4)/64f;
                    if(f<4){v+=dv;dv=-dv;}
                }
                int[] n=NORMALS[f];
                var normal=local.transformDirection(new Vector3f(n[0],n[1],n[2]));
                for(int j=0;j<4;j++) {
                    int bits=CORNERS[f][j];
                    var point=local.transformPosition(new Vector3f(origin).add(
                        (bits&1)==0?-expand:size.x+expand,(bits&2)==0?-expand:size.y+expand,(bits&4)==0?-expand:size.z+expand));
                    mesh[count++]=point.x;mesh[count++]=point.y;mesh[count++]=point.z;
                    mesh[count++]=u+((j==1 || j==2)?du:0);mesh[count++]=v+(j>1?dv:0);
                    mesh[count++]=normal.x;mesh[count++]=normal.y;mesh[count++]=normal.z;
                }
            }
        }

        void pose(Clip base,Clip active,float t,Clip motion,float phase) {
            Track[] rest=base.tracks.get(name),track=active.tracks.get(name),overlay=motion==null?null:motion.tracks.get(name);
            for(int i=0;i<3;i++) {
                Vector3f dst=channels[i];
                Track k=track==null?null:track[i];
                if(k==null && rest!=null)k=rest[i];
                if(k==null)dst.set(i==2?ONE:ZERO);else k.sample(t,dst);
                if(overlay!=null && overlay[i]!=null) {
                    overlay[i].sample(phase%motion.length,extra);
                    if(i==2)dst.mul(extra);else dst.add(extra);
                }
            }
            if(parent==null)matrix.identity();else matrix.set(parent.matrix);
            matrix.translate(channels[0]).translate(pivot);
            rotate(matrix,channels[1].add(rotation));
            matrix.scale(channels[2]).translate(-pivot.x,-pivot.y,-pivot.z);
        }

        void draw(PoseStack.Pose pose,VertexConsumer out,int light) {
            for(int k=0;k<count;k+=8)
                out.addVertex(pose,mesh[k],mesh[k+1],mesh[k+2]).setColor(-1).setUv(mesh[k+3],mesh[k+4])
                   .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose,mesh[k+5],mesh[k+6],mesh[k+7]);
        }
    }

    public static boolean present(int id,AbstractClientPlayer player,PoseStack m,SubmitNodeCollector queue,int light,int side,float swing,float age){
        long now=System.nanoTime();
        if(visible>=0 && visible!=id && retractAt==0)retractAt=now;
        if(retractAt!=0){
            float length=current!=null && current.apex!=null?current.apex.stowTime():0;
            float u=Math.min(1,(now-retractAt)*1e-9f/(length>0?length:.18f));
            if(u<1 && !(id>=0 && swing>0 && !previewing)){
                float f=length>0?0:u*u*(3-2*u);
                m.pushPose();
                m.translate(side*.16f*f,-.93f*f,.11f*f);
                m.mulPose(new org.joml.Quaternionf().rotateZ(-side*.53f*f));
                boolean inspect=inspectRequested;
                inspectRequested=false;
                boolean drawn=render(visible,player,m,queue,light,side,0,age);
                inspectRequested=inspect;
                m.popPose();
                return drawn;
            }
            boolean inspect=inspectRequested;
            unequip();
            inspectRequested=inspect;
        }
        if(id<0)return false;
        visible=id;
        return render(id,player,m,queue,light,side,swing,age);
    }
    private static boolean render(int id,AbstractClientPlayer player,PoseStack m,SubmitNodeCollector queue,int light,int side,float swing,float age) {
        if(failed[id])return false;
        if(rigs[id]==null) {
            if(!available(id+3)) {unequip();return false;}
            try {rigs[id]=new LrBlade(id);}
            catch(IOException | RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger("aurora-combat").warn("Cannot load blade {}",IDS[id],e);
                unequip();failed[id]=true;
                return false;
            }
        }
        rigs[id].frame(player,m,queue,light,side,swing,age);
        return true;
    }

    private void frame(AbstractClientPlayer player,PoseStack m,SubmitNodeCollector queue,int light,int side,float swing,float age) {
        long now=System.nanoTime();
        var cfg=AuroraClient.config;
        long before=started;
        if(current!=this) {
            current=this;
            action="draw";started=now;previousSwing=0;attackAt=0;
        }
        if(previewing && before==started && retractAt==0 && (now-started)*1e-9f>(reshaper!=null?reshaper.duration(action):apex!=null?apex.duration(action):clips.get(action).length)+.85f)inspectRequested=true;
        if(inspectRequested) {
            inspectRequested=false;
            action=alternate && clips.containsKey("inspect_1")?"inspect_1":"inspect";
            alternate=!alternate;
            started=now;
        }
        boolean attacking=action.startsWith("melee_");
        float duration=apex!=null?apex.duration(action):reshaper==null?clips.get(action).length:reshaper.duration(action);
        float elapsedAttack=(now-started)*1e-9f;
        boolean protectedSwing=cfg.bladeUninterrupted && attacking && elapsedAttack<Math.min(duration,recovery[segment]);
        if(!protectedSwing && swing>0 && (previousSwing==0 || swing<previousSwing)) {
            combo=attacking && (now-attackAt<1_200_000_000L || elapsedAttack<duration+.4f)?(combo+1)%3:0;
            attackAt=started=now;
            segment=cfg.bladeAction==0?combo:cfg.bladeAction-1;
            action="melee_"+(segment+1);
        }
        previousSwing=swing;
        float t=(now-started)*1e-9f;
        if(!previewing){
            if(before!=started)audio.start(action);
            audio.tick(t);
        }
        var skin=RenderTypes.entityCutoutNoCull(player.getSkin().body().texturePath());
        if(apex!=null){
            if(before!=started)apex.start(action,segment,player);
            float length=apex.stowTime();
            float stow=retractAt!=0&&length>0?Math.min(1,(now-retractAt)*1e-9f/length):-1;
            apex.render(age,m,queue,light,side,t,player,skin,player.getSkin().model()==net.minecraft.world.entity.player.PlayerModelType.SLIM,stow);
            return;
        }
        if(reshaper!=null) {
            boolean running=cfg.bladeIdle && player.isSprinting();
            float phase=age/20;
            if(sprint!=running){sprint=running;changedAt=phase;}
            String move=cfg.bladeIdle?"idle":"static_idle";
            if(sprint)move=phase-changedAt<.266667f?"run_start":"run";
            else if(changedAt>0 && phase-changedAt<.633333f)move="run_end";
            else if(cfg.bladeIdle && player.getDeltaMovement().horizontalDistanceSqr()>.001)move="walk_forward";
            reshaper.render(m,queue,skin,light,side,action,t,move,phase-changedAt,!player.getOffhandItem().isEmpty(),player.getSkin().model()==net.minecraft.world.entity.player.PlayerModelType.SLIM);
            return;
        }
        Clip clip=clips.get(action),base=clips.get("static_idle");
        if(t>=clip.length)clip=base;
        Clip motion=null;
        float phase=age/20;
        if(clip==base && cfg.bladeIdle && !clips.containsKey("run_start")){
            motion=clips.get(player.getDeltaMovement().horizontalDistanceSqr()>.001?"walk_forward":"idle");
        }else if(clip==base && cfg.bladeIdle && clips.containsKey("run_start")) {
            var speed=player.getDeltaMovement();
            if(player.isSprinting()!=sprint) {
                sprint=!sprint;
                changedAt=phase;
            }
            float elapsed=phase-changedAt;
            if(sprint) {
                var start=clips.get("run_start");
                motion=elapsed<start.length?start:clips.get("run");
                phase=elapsed<start.length?elapsed:elapsed-start.length;
            } else if(changedAt>0 && elapsed<clips.get("run_end").length) {
                motion=clips.get("run_end");
                phase=elapsed;
            }
            else if(speed.horizontalDistanceSqr()>.001) {
                double angle=player.getYRot()*Math.PI/180;
                double forward=speed.z*Math.cos(angle)-speed.x*Math.sin(angle);
                motion=clips.get(Math.abs(forward)<speed.horizontalDistance()*.5?"walk_sideway":forward>0?"walk_forward":"walk_backward");
            } else motion=clips.get("idle");
        }
        else {sprint=false;changedAt=0;}
        m.pushPose();
        m.translate(side*(float)cfg.bladeX,(float)cfg.bladeY,0);
        float scale=(float)cfg.bladeSize/16;
        m.scale(-side*scale,scale,1/16f);
        m.translate(-eye.x,-eye.y,-eye.z-1.25f);
        for(Bone b:bones) {
            b.pose(base,clip,t,motion,phase);
            if(b.name.equals("lefthand_pos") && !player.getOffhandItem().isEmpty())continue;
            if(b.count==0 && !b.arm)continue;
            m.pushPose();
            m.mulPose(b.matrix);
            if(b.arm && b.count==0){
                boolean main=b.name.equals("righthand_pos");
                boolean slim=player.getSkin().model()==net.minecraft.world.entity.player.PlayerModelType.SLIM;
                m.translate(main?6:-6,20,b.pivot.z);
                m.scale(21,-40,-21);
                queue.submitCustomGeometry(m,skin,(pose,out)->Reshaper.arm(pose,out,light,main==(side>0),slim));
            }else queue.submitCustomGeometry(m,b.arm?skin:layer,(pose,out)->b.draw(pose,out,light));
            m.popPose();
        }
        m.popPose();
    }
}
