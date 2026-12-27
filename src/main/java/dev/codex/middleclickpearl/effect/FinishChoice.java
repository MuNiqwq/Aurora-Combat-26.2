package dev.codex.middleclickpearl.effect;

import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.remaster.RemasterStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** One stable selection namespace for the original and procedural renderers. */
public record FinishChoice(EffectStyle original, RemasterStyle shader) {
    public static final List<FinishChoice> ALL;
    static {
        var all = new ArrayList<FinishChoice>();

        for(var s : RemasterStyle.values()) if(s.actor()) all.add(new FinishChoice(null,s));
        for(var s : RemasterStyle.values()) if(s.size>0) all.add(new FinishChoice(null,s));
        for(var s : RemasterStyle.values()) if(s.size==0) all.add(new FinishChoice(null,s));
        EffectStyle.OPTIONS.forEach(s -> all.add(new FinishChoice(s,null)));
        ALL = List.copyOf(all);
    }
    public String id() { return shader == null ? "ORIGINAL:" + original.name() : "SHADER:" + shader.name(); }
    public boolean isShader() { return shader != null; }
    public String name(){return isShader()?shader.title:original.title;}
    public String title() { return (isShader() ? "[着色器] " : "[原版] ") + (isShader() ? shader.title : original.title); }
    public String description() { return isShader() ? shader.description : original.description; }
    public int color() { return isShader() ? shader.audio.color : original.color; }
    public static FinishChoice parse(String id) { return ALL.stream().filter(c -> c.id().equals(id)).findFirst().orElse(null); }
    public void play(Minecraft c, Vec3 at, float width, float height, UUID corpse, LivingEntity target, boolean audio) {
        if(isShader()) { AuroraClient.REMASTERS.play(c,shader,at,width,height,corpse,target,false,audio); }
        else { AuroraClient.EFFECTS.play(c,original,at,width,height,corpse,target,audio); }
    }
    public void preview(Minecraft c) {
        if(c.player == null || c.level == null) { return; }
        double a=Math.toRadians(c.player.getYRot());
        Vec3 at=c.player.position().add(-Math.sin(a)*8,0,Math.cos(a)*8);
        AuroraClient.EFFECTS.clear(); AuroraClient.REMASTERS.clear();
        if(isShader()) { AuroraClient.REMASTERS.play(c,shader,at,.65f,1.8f,null,c.player,true,false); }
        else { AuroraClient.EFFECTS.play(c,original,at,.65f,1.8f,null,c.player,false); AuroraClient.EFFECTS.markLatestPreview(); }
    }
}
