package dev.codex.middleclickpearl;

import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.*;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.rendererer.SubmitNodeCollector;
import net.minecraft.client.rendererer.rendertype.RenderType;
import net.minecraft.client.rendererer.rendertype.RenderTypes;
import net.minecraft.client.rendererer.texture.DynamicTexture;
import net.minecraft.client.rendererer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import org.joml.*;
import java.lang.Math;

final class ApexKnife {
    private static final String ROOT="assets/apexduet/";
    private final int kind;
    private final Part[] parts;
    private final Track[][] tracks=new Track[5][];
    private OctanePov octane;
    private int group,style,inspection,draw,hit;
    private float duration;
    private final Motion.Pose[] last=new Motion.Pose[4],entry=new Motion.Pose[4];
    private OctanePov.Frame previous,from;
    private final int[] sections=new int[5];
    private final FoxBladeCarry carry=new FoxBladeCarry();
    private int tick, movement=-1;
    private float phase;
    private float moved;
    static DataInputStream data(ZipFile z,String name)throws IOException{
        return new DataInputStream(new BufferedInputStream(z.getInputStream(z.getEntry(ROOT+name+".bin"))));
    }
    private record Track(int count,float fps,int stride,float[] values){
        float length(){return (count-1)/fps;}
        Sample at(float time){
            float frame=Math.clamp(time*fps,0f,count-1f);
            int i=(int)frame;
            return new Sample(values,i*stride,Math.min(i+1,count-1)*stride,frame-i);
        }
    }
    private record Sample(float[] data,int a,int b,float mix){
        float value(int j){return data[a+j]+mix*(data[b+j]-data[a+j]);}
        boolean visible(int j){return value(j+1)>-2;}
        Quaternionf rot(int j){return new Quaternionf(data[j],data[j+1],data[j+2],data[j+3]);}
        Motion.Pose pose(int pos,int rot){
            Vector3f e=rot(a+rot).slerp(rot(b+rot),mix).getEulerAnglesZYX(new Vector3f()).mul(57.29578f);
            return new Motion.Pose(value(pos),value(pos+1),value(pos+2),e.z,e.y,e.x);
        }
    }
    private void load(ZipFile z,String name,int group,int groups,int stride)throws IOException{
        try(var in=data(z,"animations/"+name)){
            in.readInt();
            for(int g=group;g<group+groups;g++){
                tracks[g]=new Track[in.readInt()];
                for(int i=0;i<tracks[g].length;i++){
                    int n=in.readInt();
                    float fps=in.readFloat();
                    int width=stride==0?in.readInt():stride;
                    float[] values=new float[n*width];
                    for(int j=0;j<values.length;j++)values[j]=in.readFloat();
                    tracks[g][i]=new Track(n,fps,width,values);
                }
            }
        }
    }
    private record Part(float[] vertices,RenderType layer){
        void submit(PoseStack m,SubmitNodeCollector q,int light,int begin,int end){
            q.submitCustomGeometry(m,layer,(pose,out)->{
                for(int k=begin;k<end;k+=8)
                    out.addVertex(pose,vertices[k],vertices[k+1],vertices[k+2]).setColor(-1).setUv(vertices[k+3],vertices[k+4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose,vertices[k+5],vertices[k+6],vertices[k+7]);
            });
        }
        void show(PoseStack m,SubmitNodeCollector q,int light,Motion.Pose pose,float scale,boolean bat){
            m.pushPose();
            m.translate(pose.x(),pose.y(),pose.z());
            m.mulPose(pose.rotation());
            m.scale(scale,scale,scale);
            if(bat)m.translate(-.5f,-.104166664f,-.5f);
            submit(m,q,light,0,vertices.length);
            m.popPose();
        }
    }
    private static float[] mesh(ZipFile z,String name)throws IOException{
        try(var in=new DataInputStream(new BufferedInputStream(z.getInputStream(z.getEntry(ROOT+"geometry/"+name+".bin"))))){
            if(in.readInt()!=0x44554554)throw new IOException(name);
            float[] data=new float[in.readInt()*8];
            for(int i=0;i<data.length;i+=8){
                for(int j=0;j<8;j++)data[i+j]=in.readFloat();
                in.readByte();
            }
            return data;
        }
    }
    ApexKnife(ZipFile z,Path path,int kind,BladeAudio audio)throws IOException{
        this.kind=kind;
        String[] names=switch(kind){
            case 0 -> new String[]{"blade","duet_cider_bottle","duet_cider_cap","duet_chopstick_left","duet_chopstick_right","duet_sushi"};
            case 1 -> new String[]{"fox_blades_right","fox_blades_left"};
            case 2 -> new String[]{"grand_slam","bat_canister","bat_flyer","bat_cell","bat_card_a","bat_card_b","bat_card_c"};
            default -> new String[]{"octane_butterfly_knife"};
        };
        parts=new Part[names.length];
        var layers=new java.util.HashMap<String,RenderType>();
        for(int i=0;i<names.length;i++){
            String tex=switch(kind){
                case 0 -> i==0?"twin_blades":i<3?"duet_cider":i<5?"duet_chopsticks":"duet_sushi";
                case 1 -> "fox_blades";
                case 2 -> i==0?"grand_slam":"bat_inspect";
                default -> "octane_heirloom";
            };
            if(!layers.containsKey(tex)){
                var id=Identifier.fromNamespaceAndPath("middleclickpearl","apex/"+tex);
                try(var in=z.getInputStream(z.getEntry(ROOT+"textures/item/"+tex+".png"))){
                    Minecraft.getInstance().getTextureManager().register(id,new DynamicTexture(()->tex,NativeImage.read(in)));
                }
                layers.put(tex,RenderTypes.entityCutoutNoCull(id));
            }
            parts[i]=new Part(mesh(z,names[i]),layers.get(tex));
        }
        if(kind==0){
            load(z,"duet_inspect_retail",2,1,0);
            try(var in=data(z,"animations/heirloom_hands")){
                in.readInt();
                for(int g=0;g<5;g++){
                    int count=in.readInt();
                    if(g>=3)tracks[g-3]=new Track[count];
                    for(int i=0;i<count;i++){
                        int n=in.readInt();
                        if(g<3){in.skipNBytes(n*13L*4);continue;}
                        float[] values=new float[n*20];
                        for(int j=0;j<values.length;j++)values[j]=in.readFloat();
                        tracks[g-3][i]=new Track(n,n-1,20,values);
                    }
                }
            }
        }
        if(kind==2){
            load(z,"bat_retail",0,4,0);
            try(var in=data(z,"geometry/grand_slam_sections")){
                for(int i=1;i<5;i++)sections[i]=sections[i-1]+in.readInt()*8;
            }
            load(z,"bat_props_retail",4,1,7);
        }
        if(kind==3)octane=new OctanePov(z);
        var events=LrBlade.json(z,ROOT+"sounds");
        String[] actions={"draw","inspect","melee_1","melee_2","melee_3"};
        for(int i=0;i<5;i++){
            String event=switch(kind){
                case 1 -> "fox_blades."+(i==0?"draw":i==1?"inspect":"swing_"+(i-1));
                case 3 -> "octane_fx.knife_"+(i==0?"draw":i==1?"showcase":"swing");
                default -> "heirloom."+(kind==2?"bat_":"blade_")+(i==0?"draw_0":i==1?"look":"attack_"+(i-2));
            };
            var options=new JsonArray();
            for(var sample:events.getAsJsonObject(event).getAsJsonArray("sounds")){
                if(sample.isJsonPrimitive()){
                    var o=new JsonObject();o.add("name",sample);options.add(o);
                }else options.add(sample);
            }
            audio.add(actions[i],0,path,ROOT+"sounds/",options);
        }
    }
    private static final float[] DRAW_SECONDS = new float[]{3.03f, 1.13f, 0.92f, 1.27f, 1.18f, 0.81f, 1.01f, 1.25f, 1.28f};
    private static final float[] STRIKE_SECONDS = new float[]{1.12f, 1.21f, 1.15f, 1.24f, 1.11f, 1.17f, 1.06f, 1.17f, 1.13f, 1.07f};
    private FoxBladeMotion.Clip fox;
    float duration(String action){return duration;}
    float stowTime(){
        return kind==1?FoxBladeMotion.duration(FoxBladeMotion.Clip.SHEATHE):kind==2?tracks[3][7].length():0;
    }
    void start(String action,int segment,AbstractClientPlayer player){
        group=action.equals("draw")?0:action.equals("inspect")?2:1;
        if(group==0){
            java.util.Arrays.fill(last,null);
            previous=null;
            carry.reset(player.onGround(),player.isShiftKeyDown());
        }
        System.arraycopy(last,0,entry,0,4);
        from=previous;
        movement=-1;
        boolean running=player.isSprinting(),low=player.isShiftKeyDown();
        if(kind==1){
            fox=switch(group){
                case 0 -> draw++==0?FoxBladeMotion.Clip.DRAW:FoxBladeMotion.Clip.REDRAW;
                case 2 -> FoxBladeMotion.Clip.INSPECT;
                default -> segment==0?FoxBladeMotion.Clip.SLASH_RIGHT:segment==1?FoxBladeMotion.Clip.SLASH_LEFT:
                    (hit++%2==0?FoxBladeMotion.Clip.COMBO_FINISH:FoxBladeMotion.Clip.HEAVY);
            };
            duration=FoxBladeMotion.duration(fox);
        }else if(kind==3){
            style=group==0?1:group==2?2+inspection++%2:5;
            duration=octane.clips[style].seconds();
        }else{
            if(group==2)style=inspection++%tracks[2].length;
            else if(group==0)style=kind==0?(!player.onGround()?0:1+draw++%8):draw++==0?0:running?6+draw%5:1+draw%5;
            else if(AuroraClient.config.bladeAction!=0)style=segment;
            else if(kind==2)style=!player.onGround()?10:low?5:running?6+hit++%3:hit++%5;
            else style=running?6+hit++%3:low?5:hit++%5;
            duration=kind==0&&group!=2?(group==0?DRAW_SECONDS:STRIKE_SECONDS)[style]:tracks[group][style].length();
        }
    }
    private Motion.Pose blend(int index,Motion.Pose pose,float weight){
        return last[index]=entry[index]==null?pose:Motion.Pose.mixShortest(entry[index],pose,weight);
    }
    private static void arm(PoseStack m,SubmitNodeCollector q,int light,RenderType skin,boolean slim,boolean right,ArmFrame frame,float width){
        m.pushPose();
        m.translate(frame.x(),frame.y(),frame.z());
        m.mulPose(frame.rotation());
        m.translate(0,-.70f,0);
        float w=width*2.25f;
        m.scale(w,2.6f,w);
        q.submitCustomGeometry(m,skin,(pose,out)->Reshaper.arm(pose,out,light,right,slim));
        m.popPose();
    }
    void render(float age,PoseStack m,SubmitNodeCollector q,int light,int side,float t,AbstractClientPlayer player,RenderType skin,boolean slim,float stow){
        var cfg=AuroraClient.config;
        boolean support=player.getOffhandItem().isEmpty();
        boolean rest=t>=duration;
        boolean running=cfg.bladeIdle&&player.isSprinting();
        boolean crouch=cfg.bladeIdle&&player.isShiftKeyDown();
        boolean air=cfg.bladeIdle&&!player.onGround();
        float stride=cfg.bladeIdle?(float)Math.min(.36,player.getDeltaMovement().horizontalDistance()):0;
        if(tick!=player.tickCount){
            tick=player.tickCount;
            carry.tick(stride,running,crouch,!air);
            phase+=stride*(running?2.55f:3.9f);
        }
        float partial=age-(int)age;
        int move=stow>=0?7:!rest?-1:kind==2?(air?(crouch?5:3)+(running?1:0):crouch?2:running?1:0):running?1:0;
        if(move!=movement){
            System.arraycopy(last,0,entry,0,4);
            movement=move;
            moved=t;
            from=previous;
        }
        float elapsed=move<0?t:t-moved;
        float weight=Motion.smooth(elapsed/(move<0?.08f:.14f));
        m.pushPose();
        m.translate(side*(float)cfg.bladeX,(float)cfg.bladeY,0);
        m.scale(side,1,1);
        float size=(float)cfg.bladeSize;
        if(kind==3){
            int clip=rest?(running?4:0):style;
            var track=octane.clips[clip];
            var frame=track.at(clip==0?track.seconds():clip==4?elapsed%track.seconds():t);
            if(from!=null&&weight<1)frame=from.mix(frame,weight,true);
            previous=frame;
            for(int h=0;h<(support?2:1);h++){
                var v=h==0?frame.main():frame.off();
                if(h==1&&clip==3){
                    float f=t*track.fps();
                    float contact=Motion.smooth((f-178)/14)*(1-Motion.smooth((f-210)/19));
                    if(contact>0){
                        Vector3f tip=frame.joints()[5].matrix().transformPosition(new Vector3f(.00404533f,-.00004556f,-.00004556f));
                        Vector3f target=new Vector3f(v);
                        for(int j=0;j<8;j++){
                            var hand=ArmFrame.at(new Motion.Pose(target.x,target.y,target.z,0,0,0),false,false);
                            target.add(tip).sub(hand.point(-(slim?1.25f:1.75f)*.045f,.078f,.09f));
                        }
                        v=v.lerp(target,contact,new Vector3f());
                    }
                }
                arm(m,q,light,skin,slim,(h==0)==(side>0),ArmFrame.at(new Motion.Pose(v.x,v.y,v.z,0,0,0),h==0,false),.72f);
            }
            var root=frame.joints()[0].pos();
            m.translate(root.x,root.y,root.z);
            m.scale(size,size,size);
            m.translate(-root.x,-root.y,-root.z);
            int first=0;
            for(int i=0;i<frame.joints().length;i++){
                m.pushPose();
                m.mulPose(frame.joints()[i].matrix());
                int end=first+octane.counts[i]*8;
                parts[0].submit(m,q,light,first,end);
                first=end;
                m.popPose();
            }
        }else if(kind==1){
            var clip=stow>=0?FoxBladeMotion.Clip.SHEATHE:rest?FoxBladeMotion.Clip.IDLE:fox;
            float time=stow>=0?stow*stowTime():elapsed;
            for(int h=0;h<(support?2:1);h++){
                boolean right=h==0;
                var wrist=last[h]=FoxBladeMotion.joined(clip,right,entry[h],time);
                var blade=last[h+2]=FoxBladeMotion.bladeJoined(clip,right,entry[h+2],time);
                if(rest&&stow<0&&cfg.bladeIdle){
                    var offset=carry.at(right,partial,age*.05f);
                    last[h]=wrist=offset.hand(wrist);
                    last[h+2]=blade=offset.blade(blade);
                }
                arm(m,q,light,skin,slim,right==(side>0),FoxBladeTurn.arm(wrist,right,false),.62f);
                parts[h].show(m,q,light,blade,1.3f*size,false);
            }
        }else if(kind==0){
            Sample sample=rest?null:tracks[group][style].at(group==2?t:t/duration);
            for(int h=0;h<(support?2:1);h++){
                int pos=6+h*7;
                var carry=Motion.carry(h==0,phase+partial*stride*(running?2.55f:3.9f),Math.min(1,stride/.18f),running?1:0,crouch?1:0,cfg.bladeIdle?age*.05f:0);
                var wrist=blend(h,rest?carry:sample.pose(h*3,pos+3),weight);
                var blade=blend(h+2,rest?carry:sample.pose(pos,pos+3),weight);
                arm(m,q,light,skin,slim,(h==0)==(side>0),ArmFrame.at(wrist,h==0,false),.72f);
                if(rest||sample.visible(pos))parts[0].show(m,q,light,blade,.91f*size,false);
            }
            if(!rest&&group==2&&style>=2)for(int i=0;i<5;i++){
                int pos=20+7*i;
                if(sample.visible(pos))parts[i+1].show(m,q,light,sample.pose(pos,pos+3),1,false);
            }
        }else{
            Track track=move<0?tracks[group][style]:tracks[3][move];
            Sample sample=track.at(stow>=0?stow*track.length():rest?elapsed%track.length():t);
            var bat=blend(2,sample.pose(6,9),weight);
            for(int h=0;h<(support?2:1);h++){
                var wrist=blend(h,sample.pose(h*3,9),weight);
                arm(m,q,light,skin,slim,(h==0)==(side>0),ArmFrame.at(wrist,h==0,false),.72f);
            }
            float open=move<0&&group==2&&style==3?Motion.smooth((t-6.17f)/.87f)*(1-Motion.smooth((t-11.81f)/.66f)):0;
            if(open==0)parts[0].show(m,q,light,bat,1.9f*size,true);
            else{
                m.pushPose();
                m.translate(bat.x(),bat.y(),bat.z());
                m.mulPose(bat.rotation());
                m.scale(1.9f*size,1.9f*size,1.9f*size);
                m.translate(-.5f,-.104166664f,-.5f);
                for(int j=0;j<4;j++){
                    m.pushPose();
                    float sign=j==2?-1:1;
                    float x=.5f+sign*1.52f/48;
                    m.translate(x,.7916667f,.5f);
                    if(j==1)m.scale(1,1-.88f*open,1);
                    if(j>=2)m.mulPose(new Quaternionf().rotateZ(-sign*.61086524f*open));
                    m.translate(-x,-.7916667f,-.5f);
                    parts[0].submit(m,q,light,sections[j],sections[j+1]);
                    m.popPose();
                }
                m.popPose();
            }
            if(move<0&&group==2)switch(style){
                case 1 -> parts[1].show(m,q,light,tracks[4][0].at(t).pose(0,3),1.14f,false);
                case 2,5 -> parts[2].show(m,q,light,(t<7.266667f?tracks[4][1].at(t):tracks[4][2].at(t-7.266667f)).pose(0,3),2,false);
                case 3 -> {if(t>6.25f&&t<12.28f)parts[3].show(m,q,light,sample.pose(13,16),1.5662162f,false);}
                case 4 -> {for(int i=0;i<3;i++)parts[4+i].show(m,q,light,tracks[4][3+i].at(t).pose(0,3),.84f,false);}
            }
        }
        m.popPose();
    }
}
