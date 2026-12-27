package dev.codex.middleclickpearl.remaster;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.codex.middleclickpearl.AuroraClient;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Original procedural shaders and meshes. Local surfaces only, with normal world depth. */
public final class RemasterRenderer {
    private static final String[] NAMES={"black_hole","hologram","finisher","ribbon","impact","bed_finale"};
    private static final RenderPipeline[] WORLD=new RenderPipeline[NAMES.length], MENU=new RenderPipeline[NAMES.length];
    static {
        for(int i=0;i<NAMES.length;i++){
            WORLD[i]=pipeline(NAMES[i],false);
            MENU[i]=pipeline(NAMES[i],true);
        }
    }
    private static com.mojang.blaze3d.pipeline.TextureTarget preview;
    private static ByteBufferBuilder allocator;
    private static String failure;
    private static long renderedFrames, renderedVertices;
    private static RenderPipeline pipeline(String name,boolean ui) {
        return RenderPipelines.register(RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("middleclickpearl", (ui?"pipeline/sample_":"pipeline/remaster_") + name))
                .withVertexShader(Identifier.fromNamespaceAndPath("middleclickpearl", ui?"core/sample":"core/remaster"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("middleclickpearl", "core/" + name))
                .withBindGroupLayout(BindGroupLayout.builder().withUniform("Projection", UniformType.UNIFORM_BUFFER).build())
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                .withCull(false).withColorTargetState(new ColorTargetState(java.util.Optional.of(BlendFunction.TRANSLUCENT), GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_RED | ColorTargetState.WRITE_GREEN | ColorTargetState.WRITE_BLUE | ColorTargetState.WRITE_ALPHA)).build());
    }
    public static void initialize() { /* Register custom pipelines before resource reload. */ }
    public static String failure() { return failure; }
    public static long renderedFrames() { return renderedFrames; }
    public static long renderedVertices() { return renderedVertices; }
    public static void close() { releasePreview(); if (allocator != null) { allocator.close(); allocator = null; } }
    public static void render(net.minecraft.world.phys.Vec3 cameraPosition, org.joml.Matrix4fc view, DeltaTracker counter) {
        var client = Minecraft.getInstance();
        if (failure != null || client.level == null || client.player == null || (AuroraClient.REMASTERS.activeCount() == 0 && !HitEffects.active() && AuroraClient.BEDS.scene==null && !AuroraClient.EFFECTS.visible())) { return; }
        try {
            if (allocator == null) { allocator = new ByteBufferBuilder(128 * 1024); }
            var finishes = AuroraClient.REMASTERS.active();
            float delta = counter.getGameTimeDeltaPartialTick(false);
            var fx=AuroraClient.EFFECTS;
            var cfg=AuroraClient.config;
            for(var f:finishes)if(f.style.actor() && cameraPosition.distanceToSqr(f.origin)<=cfg.remasterRange*cfg.remasterRange)
                actor(f,f.progress(delta),new Matrix4f(view),cameraPosition,1,1,false);
            for(int layer=0;layer<NAMES.length;layer++){
                if(layer<3 && finishes.isEmpty() || layer==3 && !fx.visible() || layer==4 && !HitEffects.active() || layer==5 && AuroraClient.BEDS.scene==null)continue;
                Mesh mesh=new Mesh(new BufferBuilder(allocator,PrimitiveTopology.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR),new Matrix4f(view),cameraPosition);
                if(layer==5)BedScene.draw(mesh,delta);
                else if(layer==4)HitEffects.draw(mesh,delta);
                else if(layer==3){
                    new Ribbon(mesh,cfg.rodTrail,fx.rodLight.time+delta).draw(fx.rodLight,delta);
                    new Ribbon(mesh,cfg.snowTrail,fx.snowLight.time+delta).draw(fx.snowLight,delta);
                    new Ribbon(mesh,cfg.eggTrail,fx.eggLight.time+delta).draw(fx.eggLight,delta);
                }else for(var f:finishes){
                    if(f.style.actor() || client.player.distanceToSqr(f.origin)>cfg.remasterRange*cfg.remasterRange)continue;
                    float near=(float)Math.clamp((mesh.camera.distanceTo(f.origin.add(0,1,0))-.8)/1.4,0,1);
                    finish(mesh,f,layer,f.progress(delta),near);
                }
                submit(mesh,WORLD[layer],client.gameRenderer.mainRenderTarget());
            }
            renderedFrames++;
        } catch (RuntimeException | LinkageError error) {
            failure = error.getClass().getSimpleName() + ": " + error.getMessage();
            AuroraClient.LOGGER.error("Remaster renderer paused after GPU error", error);
            AuroraClient.REMASTERS.clear();
        }
    }

    private static void finish(Mesh m,RemasterEngine.Finish f,int layer,float p,float near){
        m.progress=p;
        m.opacity=(float)AuroraClient.config.remasterBrightness*near*(1-smooth(.82f,1,p));
        if(m.opacity<=.005)return;
        if(f.style==RemasterStyle.BLACK_HOLE){
            if(layer==0)hole(m,f,p);
            if(layer==1)body(m,f,p);
        }else if(layer==2){
            float size=f.style.size*f.scale;
            var center=m.view(f.origin.x,f.origin.y+size*.78,f.origin.z);
            m.viewQuad(center.x-size,center.y-size,center.z,center.x+size,center.y+size,-1,-1,1,1,(f.style.ordinal()-RemasterStyle.IRIS.ordinal()+1)/255f,0);
        }
    }

    private static final RenderPipeline[] PLAYER={skinPipeline(false),skinPipeline(true)};
    private static final RenderPipeline[] RITUAL={pipeline("ritual",false),pipeline("ritual",true)};
    private static RenderPipeline skinPipeline(boolean ui){
        return RenderPipelines.register(RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("middleclickpearl",ui?"pipeline/actor_sample":"pipeline/actor"))
                .withVertexShader(Identifier.fromNamespaceAndPath("middleclickpearl",ui?"core/sample":"core/remaster"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("middleclickpearl","core/skin_finish"))
                .withBindGroupLayout(BindGroupLayout.builder().withUniform("Projection",UniformType.UNIFORM_BUFFER).withSampler("Sampler0").build())
                .withVertexBinding(0,DefaultVertexFormat.POSITION_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
                .withCull(false).withColorTargetState(new ColorTargetState(java.util.Optional.of(BlendFunction.TRANSLUCENT), GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_RED | ColorTargetState.WRITE_GREEN | ColorTargetState.WRITE_BLUE | ColorTargetState.WRITE_ALPHA)).build());
    }
    private static void actor(RemasterEngine.Finish f,float t,Matrix4f view,Vec3 camera,float sx,float sy,boolean ui){
        if(t>=.99f)return;
        var fb=ui?preview:Minecraft.getInstance().gameRenderer.mainRenderTarget();
        int pass=ui?1:0;
        var m=new Mesh(new BufferBuilder(allocator,PrimitiveTopology.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR),view,camera);
        m.progress=t;m.sx=sx;m.sy=sy;m.texture=f.texture;
        new Fallen(m,f,t).body();
        submit(m,PLAYER[pass],fb);
        m=new Mesh(new BufferBuilder(allocator,PrimitiveTopology.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR),view,camera);
        m.progress=t;m.sx=sx;m.sy=sy;m.opacity=(float)AuroraClient.config.remasterBrightness;
        var at=m.view(f.origin.x,f.origin.y,f.origin.z);
        float k=f.scale,code=(f.style.ordinal()-RemasterStyle.JUDGMENT.ordinal())/255f;
        m.viewQuad(at.x-2.1f*k,at.y,at.z+(code==0 && t>.27f && t<.465f?.35f:-.18f),at.x+2.1f*k,at.y+4.2f*k,-1,0,1,1,code,0);
        float r=1.72f*k;
        for(int i:GROUND){
            float x=(i&1)==0?-1:1,z=(i&2)==0?-1:1;
            m.vertex(m.view(f.origin.x+r*x,f.origin.y+.026,f.origin.z+r*z),x,z,code,1);
        }
        submit(m,RITUAL[pass],fb);
    }
    private static final int[] GROUND={0,1,2,2,1,3};

    private static void submit(Mesh m,RenderPipeline pipeline,com.mojang.blaze3d.pipeline.RenderTarget fb){
        try(var built=m.out.build()){
            if(built==null)return;
            var vertices=RenderSystem.getDevice().createBuffer(() -> "Aurora vertices", com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX, built.vertexBuffer());
            var tex=m.texture==null?null:Minecraft.getInstance().getTextureManager().getTexture(m.texture);
            try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Aurora effects",
                    fb.getColorTextureView(),java.util.Optional.empty(),fb.getDepthTextureView(),OptionalDouble.empty())){
                pass.setPipeline(pipeline);
                pass.setUniform("Projection",RenderSystem.getProjectionMatrixBuffer());
                if(tex!=null){
                    pass.bindTexture("Sampler0",tex.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.NEAREST));
                }
                pass.setVertexBuffer(0,vertices.slice());
                pass.draw(0,0,built.drawState().vertexCount(),1);
            }
            renderedVertices+=built.drawState().vertexCount();
        }
    }

    public static void releasePreview(){
        if(preview!=null){preview.destroyBuffers();preview=null;}
    }

    private static void begin(int w,int h){
        if(allocator==null)allocator=new ByteBufferBuilder(128*1024);
        int width=w*2,height=h*2;
        if(preview==null)preview=new com.mojang.blaze3d.pipeline.TextureTarget("Aurora studio",width,height,true,GpuFormat.RGBA8_UNORM);
        else if(preview.width!=width || preview.height!=height)preview.resize(width,height);
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(preview.getColorTexture(),new org.joml.Vector4f(8f/255f,19f/255f,35f/255f,1f),preview.getDepthTexture(),1);
    }
    public static void sample(net.minecraft.client.gui.GuiGraphicsExtractor ctx,int x,int y,int w,int h,float seconds,
            RemasterStyle style,dev.codex.middleclickpearl.config.CombatConfig.Trail trail,int trailId){
        begin(w,h);
        boolean ribbon=trail!=null;
        if(!ribbon && style.actor()){
            var f=new RemasterEngine.Finish(style,Vec3.ZERO,.65f,1.8f,-32,true,false);
            var player=Minecraft.getInstance().player;
            if(player==null)f.texture=net.minecraft.client.resources.DefaultPlayerSkin.getDefaultTexture();
            else f.skin(player.getSkin());
            float duration=f.duration*style.ticks/20;
            float ratio=.47f*Math.min(1,h/(float)w)/f.scale;
            var view=new Matrix4f().rotateX(.235f);
            view.m31(-8*(float)Math.sin(.235));
            actor(f,(seconds%(duration+.12f))/duration,view,new Vec3(0,1.44*f.scale,8),ratio,ratio*w/h,true);
            show(ctx,x,y,w,h);
            return;
        }
        int first=ribbon?3:style==RemasterStyle.BLACK_HOLE?0:2;
        float size=ribbon?5.4f:style.size>0?style.size*1.12f:1.8f;
        float scale=ribbon?Math.min(1/size,(float)h/w*.85f):Math.min(1,h/(float)w)/size;
        var cam=new Vec3(0,ribbon?0:style.size>0?style.size*.78:1.15,8);
        for(int layer=first;layer<=(first==0?1:first);layer++){
            Mesh m=new Mesh(new BufferBuilder(allocator,PrimitiveTopology.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR),new Matrix4f(),cam);
            m.sx=scale;m.sy=scale*w/h;
            if(ribbon)new Ribbon(m,trail,seconds*20,trailId).preview(seconds%2.5f);
            else {
                var f=new RemasterEngine.Finish(style,Vec3.ZERO,.65f,1.8f,25,true,false);
                float duration=(float)AuroraClient.config.remasterDuration*style.ticks/20;
                finish(m,f,layer,Math.min(1,(seconds%(duration+.15f))/duration),1);
            }
            submit(m,MENU[layer],preview);
        }
        show(ctx,x,y,w,h);
    }
    public static void detail(net.minecraft.client.gui.GuiGraphicsExtractor ctx,int x,int y,int size,float seconds,dev.codex.middleclickpearl.BedEffects.Style bed,int hit){
        begin(size,size);
        boolean impact=bed==null;
        Mesh m=new Mesh(new BufferBuilder(allocator,PrimitiveTopology.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR),
                new Matrix4f().rotateX(impact?0:.17f),new Vec3(0,impact?0:4.4,8));
        if(impact){
            var cfg=AuroraClient.config;
            float r=.64f*(float)cfg.impactSize;
            m.progress=(float)((seconds%(cfg.impactDuration+.28))/cfg.impactDuration);
            m.opacity=m.progress<1?1:0;
            m.viewQuad(-r,-r,-1,r,r,-1,-1,1,1,hit/255f,cfg.impactColor/255f);
        }else{
            m.sx=m.sy=.17f;
            float duration=bed.ticks/20f;
            BedScene.draw(m,new dev.codex.middleclickpearl.BedEffects.Scene(bed,Vec3.ZERO,0,0),seconds%duration/duration);
        }
        submit(m,MENU[impact?4:5],preview);
        show(ctx,x,y,size,size);
    }
    private static void show(net.minecraft.client.gui.GuiGraphicsExtractor ctx,int x,int y,int w,int h){
        ctx.blit(preview.getColorTextureView(),RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR),
                x,y,x+w,y+h,0,1,1,0);
    }

    private static float smooth(float a, float b, float x) { float t = Math.clamp((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); }
    private static void hole(Mesh m, RemasterEngine.Finish f, float p) {
        float radius = f.scale * (smooth(0, .18f, p) * (1 - smooth(.74f, 1, p))) * 1.65f;
        Vector3f at = m.view(f.origin.x, f.origin.y + f.height * .7, f.origin.z);
        m.viewQuad(at.x - radius, at.y - radius * .85f, at.z, at.x + radius, at.y + radius * .85f, -1.6f, -1.4f, 1.6f, 1.4f, 1, .1f);
    }
    private static void body(Mesh m, RemasterEngine.Finish f, float p) {
        boolean hole = f.style == RemasterStyle.BLACK_HOLE;
        float pull = smooth(.16f, .85f, p), size = hole ? 1 - .97f * pull : 1;
        float width = f.width / .65f, height = f.height / 1.8f;
        Matrix4f model = m.model(f.origin).translate(0, hole ? pull * 1.28f : 0, 0)
                .rotateY((float)Math.toRadians(f.yaw) + (hole ? pull * 6 : .1f))
                .rotateZ(hole ? pull * -.55f : 0).scale(f.scale * width * size, f.scale * height * size, f.scale * width * size);
        if (hole) { m.opacity *= 1 - smooth(.6f, .86f, p); }
        part(m, model, -.24f, .72f, -.13f, .24f, 1.38f, .13f, 7, p, hole, 1);
        part(m, model, -.25f, 1.4f, -.22f, .25f, 1.88f, .22f, 4, p, hole, 3);
        part(m, model, -.51f, .62f, -.11f, -.29f, 1.36f, .11f, 6, p, hole, 5);
        part(m, model, .29f, .62f, -.11f, .51f, 1.36f, .11f, 6, p, hole, 7);
        part(m, model, -.24f, .02f, -.12f, -.025f, .72f, .12f, 6, p, hole, 9);
        part(m, model, .025f, .02f, -.12f, .24f, .72f, .12f, 6, p, hole, 11);
        if (!hole && p < .8f) {
            float scan = 1.92f * (1 - smooth(.1f, .8f, p));
            m.box(model, -.62f, scan, -.31f, .62f, scan + .018f, .31f, 1, .02f);
            m.box(model, -.65f, .01f, -.3f, -.62f, 1.95f, -.27f, .85f, .5f);
            m.box(model, .62f, .01f, -.3f, .65f, 1.95f, -.27f, .85f, .6f);
        }
    }
    private static void part(Mesh m, Matrix4f model, float x1, float y1, float z1, float x2, float y2, float z2, int slices, float p, boolean hole, int seed) {
        for (int i = 0; i < slices; i++) {
            float ya = y1 + (y2 - y1) * i / slices, yb = y1 + (y2 - y1) * (i + 1) / slices - .012f;
            float level = (ya + yb) / 3.76f;
            float split = hole ? 0 : smooth(.14f + (1 - level) * .4f, .65f + (1 - level) * .3f, p);
            int hash = (seed * 37 + i * 17) % 101;
            float shift = (hash / 100f - .5f) * split;
            Matrix4f piece = new Matrix4f(model).translate(shift * 1.6f, split * .32f, (float)Math.sin(seed * 2 + i) * split * .7f);
            m.box(piece, x1, ya, z1, x2, yb, z2, .7f + .3f * (i % 2), hash / 101f);
        }
    }

    static final class Mesh {
        final BufferBuilder out;
        final Matrix4f view;
        final Vec3 camera;
        Identifier texture;
        float progress, opacity, sx=1, sy=1;
        Mesh(BufferBuilder out, Matrix4f view, Vec3 camera) { this.out = out; this.view = new Matrix4f(view); this.camera = camera; }
        Matrix4f model(Vec3 at) { return new Matrix4f().translate((float)(at.x - camera.x), (float)(at.y - camera.y), (float)(at.z - camera.z)); }
        Vector3f view(double x, double y, double z) { return view.transformPosition(new Vector3f((float)(x - camera.x), (float)(y - camera.y), (float)(z - camera.z))); }
        void vertex(Vector3f at, float u, float v, float shade, float seed) {
            out.addVertex(at.x*sx, at.y*sy, at.z).setUv(u, v).setColor(Math.round(progress * 255), Math.round(shade * 255), Math.round(seed * 255), Math.round(Math.clamp(opacity, 0, 1) * 255));
        }
        void vertex(Matrix4f model, float[] xyz, float shade, float seed) {
            Vector3f world = model.transformPosition(new Vector3f(xyz[0], xyz[1], xyz[2]));
            vertex(view.transformPosition(world), xyz[0] + .5f, xyz[1] / 1.9f, shade, seed);
        }
        void tri(Matrix4f model, float[] a, float[] b, float[] c, float shade, float seed) {
            vertex(model, a, shade, seed); vertex(model, b, shade, seed); vertex(model, c, shade, seed);
        }
        void quad(Matrix4f model, float[] a, float[] b, float[] c, float[] d, float shade, float seed) {
            tri(model, a, b, c, shade, seed); tri(model, a, c, d, shade, seed);
        }
        void viewQuad(float x1, float y1, float z, float x2, float y2, float u1, float v1, float u2, float v2, float shade, float seed) {
            Vector3f a = new Vector3f(x1, y1, z), b = new Vector3f(x2, y1, z), c = new Vector3f(x2, y2, z), d = new Vector3f(x1, y2, z);
            vertex(a, u1, v1, shade, seed); vertex(b, u2, v1, shade, seed); vertex(c, u2, v2, shade, seed);
            vertex(a, u1, v1, shade, seed); vertex(c, u2, v2, shade, seed); vertex(d, u1, v2, shade, seed);
        }
        void box(Matrix4f model, float x1, float y1, float z1, float x2, float y2, float z2, float shade, float seed) {
            float[] a={x1,y1,z1}, b={x2,y1,z1}, c={x2,y2,z1}, d={x1,y2,z1}, e={x1,y1,z2}, f={x2,y1,z2}, g={x2,y2,z2}, h={x1,y2,z2};
            quad(model,a,b,c,d,shade*.7f,seed); quad(model,f,e,h,g,shade,seed);
            quad(model,e,a,d,h,shade*.8f,seed); quad(model,b,f,g,c,shade*.85f,seed);
            quad(model,d,c,g,h,shade,seed); quad(model,e,f,b,a,shade*.65f,seed);
        }
        void prism(Matrix4f model, float[][] polygon, float depth, float shade, float seed) {
            for (int i = 1; i < polygon.length - 1; i++) {
                tri(model, new float[]{polygon[0][0],polygon[0][1],depth}, new float[]{polygon[i][0],polygon[i][1],depth}, new float[]{polygon[i+1][0],polygon[i+1][1],depth}, shade,seed);
                tri(model, new float[]{polygon[0][0],polygon[0][1],-depth}, new float[]{polygon[i+1][0],polygon[i+1][1],-depth}, new float[]{polygon[i][0],polygon[i][1],-depth}, shade*.7f,seed);
            }
            for (int i = 0; i < polygon.length; i++) {
                var a=polygon[i]; var b=polygon[(i+1)%polygon.length];
                quad(model,new float[]{a[0],a[1],-depth},new float[]{b[0],b[1],-depth},new float[]{b[0],b[1],depth},new float[]{a[0],a[1],depth},shade*.65f,seed);
            }
        }
    }
    private RemasterRenderer() { }
}
