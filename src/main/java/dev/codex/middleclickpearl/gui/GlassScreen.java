package dev.codex.middleclickpearl.gui;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.rendererer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public abstract class GlassScreen extends Screen {
    private static final RenderPipeline GLASS = RenderPipelines.register(RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("middleclickpearl", "pipeline/glass"))
            .withVertexShader(Identifier.withDefaultNamespace("core/position_tex_color"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("middleclickpearl", "core/glass"))
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withSampler("Sampler0")
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false)
            .withCull(false).withBlend(BlendFunction.TRANSLUCENT).build());
    private static TextureTarget scene;
    private static int light;

    protected GlassScreen(Component title) { super(title); }
    public static void initialize() { }

    @Override public void renderBackground(GuiGraphicsExtractor c, int mx, int my, float delta) {
        if (minecraft.level == null) renderPanorama(c, delta);
        var fb = minecraft.getMainRenderTarget();
        int w = fb.width, h = fb.height;
        if (scene == null) scene = new TextureTarget("Aurora glass", w, h, false);
        else if (scene.width != w || scene.height != h) scene.resize(w, h);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                fb.getColorTexture(), scene.getColorTexture(), 0, 0, 0, 0, 0, w, h);
        light = (Math.clamp(mx * 255 / width, 0, 255) << 16) | (Math.clamp(my * 255 / height, 0, 255) << 8)
                | (int) ((System.nanoTime() / 47000000L) % 256);
        c.fillGradient(0, 0, width, height, 0x34091629, 0x6B071323);
        minecraft.gui.renderDeferredSubtitles();
    }

    static void drawGlass(GuiGraphicsExtractor c, int x, int y, int w, int h, int tint) {
        c.submitBlit(GLASS, scene.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                x, y, x + w, y + h, 0, 1, 0, 1, tint);
    }

    static void drawBladeSample(GuiGraphicsExtractor c,int x,int y,int w,int h){
        c.submitBlit(RenderPipelines.GUI_TEXTURED,scene.getColorTextureView(),RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                x,y,x+w,y+h,0,1,1,0,0xffffffff);
    }
    static void drawWorldSample(GuiGraphicsExtractor c,int x,int y,int w,int h,int width,int height){
        float dv=.405f,du=dv*w*height/(width*h);
        c.submitBlit(RenderPipelines.GUI_TEXTURED,scene.getColorTextureView(),RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                x,y,x+w,y+h,.5f-du,.5f+du,.5f+dv,.5f-dv,0xffffffff);
    }

    static void pane(GuiGraphicsExtractor c, int x, int y, int w, int h) {
        drawGlass(c, x, y, w, h, 0xFF000000 | light);
    }

    static void ribbon(GuiGraphicsExtractor c, int x, int y, int w, int h) {
        drawGlass(c, x, y, w, h, 0xFE000000 | light);
    }

    @Override public void removed() {
        if (scene != null) {
            scene.destroyBuffers();
            scene = null;
        }
    }
}
