package dev.codex.middleclickpearl.gui;

import dev.codex.middleclickpearl.AuroraClient;
import java.util.function.BiConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Inclusive interval; equal bounds deliberately retain fixed timing. */
public final class IntervalSettingScreen extends GlassScreen {
    private final Screen parent;
    private final String unit;
    private final int allowedMin, allowedMax;
    private final BiConsumer<Integer,Integer> setter;
    private String lowDraft, highDraft, error = "";
    private StudioButton save;
    public IntervalSettingScreen(Screen parent, String title, int low, int high, int min, int max, BiConsumer<Integer,Integer> setter) {
        this(parent,title,low,high,min,max,setter,"毫秒");
    }
    public IntervalSettingScreen(Screen parent, String title, int low, int high, int min, int max, BiConsumer<Integer,Integer> setter,String unit) {
        super(Component.literal(title)); this.unit=unit; this.parent = parent; allowedMin = min; allowedMax = max; this.setter = setter;
        lowDraft = Integer.toString(low); highDraft = Integer.toString(high);
    }
    @Override protected void init() {
        int w = Math.min(width - 32,420), x = (width-w)/2, y = height/2, half = (w-12)/2;
        var low = new EditBox(font,x,y-23,half,25,Component.literal("最小值（"+unit+"）"));
        var high = new EditBox(font,x+half+12,y-23,half,25,Component.literal("最大值（"+unit+"）"));
        low.setMaxLength(8); low.setValue(lowDraft);
        high.setMaxLength(8); high.setValue(highDraft);
        addRenderableWidget(low);
        addRenderableWidget(high);
        var lower=addRenderableWidget(new BoundSlider(low,x,y+10,half,"最小值"));
        var upper=addRenderableWidget(new BoundSlider(high,x+half+12,y+10,half,"最大值"));
        low.setResponder(v -> { lowDraft=v; lower.follow(v); validate(); });
        high.setResponder(v -> { highDraft=v; upper.follow(v); validate(); });
        save=addRenderableWidget(new StudioButton(x,y+62,half,27,"保存",this::commit));
        addRenderableWidget(new StudioButton(x+half+12,y+62,half,27,"取消",this::onClose)); setInitialFocus(low); validate();
    }
    private final class BoundSlider extends AbstractSliderButton {
        private final EditBox field;
        BoundSlider(EditBox field,int x,int y,int w,String title) {
            super(x,y,w,22,Component.literal(title),0);
            this.field=field;
            follow(field.getValue());
        }
        void follow(String draft) {
            try {
                int v=Integer.parseInt(draft.trim());
                value=(Math.clamp(v,allowedMin,allowedMax)-allowedMin)/(double)(allowedMax-allowedMin);
            } catch (NumberFormatException ignored) {}
        }
        @Override protected void updateMessage() {}
        @Override protected void applyValue() {
            field.setValue(Long.toString(Math.round(allowedMin+value*(allowedMax-allowedMin))));
        }
    }

    private int[] values() {
        try { int a=Integer.parseInt(lowDraft.trim()),b=Integer.parseInt(highDraft.trim()); return a>=allowedMin&&b<=allowedMax&&a<=b?new int[]{a,b}:null; }
        catch(NumberFormatException e) { return null; }
    }
    private void validate() { boolean valid=values()!=null; if(save!=null) { save.active=valid; } error=valid?"":"请输入范围内的整数，最小值不能大于最大值"; }
    private void commit() {
        var v=values(); if(v==null) { validate(); return; } setter.accept(v[0],v[1]);
        if(AuroraClient.config.save()) { onClose(); } else { error="保存失败"; }
    }
    @Override public boolean keyPressed(KeyEvent key) { if(key.key()==GLFW.GLFW_KEY_ENTER||key.key()==GLFW.GLFW_KEY_KP_ENTER) { commit(); return true; } return super.keyPressed(key); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractRenderState(GuiGraphicsExtractor c,int mx,int my,float delta) {
        int w=Math.min(width-32,420),x=(width-w)/2,y=height/2,half=(w-12)/2;
        int glassWidth = Math.min(width - 8, 452); pane(c, (width - glassWidth) / 2, height / 2 - 104, glassWidth, 216);
        c.drawCenteredString(font,title,width/2,y-82,0xFF8CFFEB);
        c.drawCenteredString(font,"范围 "+allowedMin+"–"+allowedMax+" "+unit+" · 相同为固定值",width/2,y-62,0xFFD2E0F3);
        c.drawString(font,"最小值（"+unit+"）",x,y-39,0xFFE7ECFA); c.drawString(font,"最大值（"+unit+"）",x+half+12,y-39,0xFFE7ECFA);
        c.drawCenteredString(font,error,width/2,y+42,0xFFFF8D94); super.render(c,mx,my,delta);
    }
}
