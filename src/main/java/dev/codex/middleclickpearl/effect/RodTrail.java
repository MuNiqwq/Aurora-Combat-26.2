package dev.codex.middleclickpearl.effect;

import static dev.codex.middleclickpearl.config.RandomIntervals.sample;

import com.mojang.math.Transformation;
import dev.codex.middleclickpearl.AuroraClient;
import java.util.ArrayDeque;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import dev.codex.middleclickpearl.config.CombatConfig.Trail;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class RodTrail {
    public static final Item[] ITEMS={Items.BONE, Items.FEATHER, Items.BLAZE_ROD, Items.ARROW,
            Items.DIAMOND, Items.EMERALD, Items.AMETHYST_SHARD, Items.NETHER_STAR,
            Items.ENDER_PEARL, Items.SLIME_BALL, Items.SNOWBALL, Items.EGG,
            Items.GOLDEN_APPLE, Items.REDSTONE, Items.POPPY, Items.TOTEM_OF_UNDYING};
    private record Mark(ItemDisplay display, int born, float lifetime) {}
    private final ArrayDeque<Mark> marks=new ArrayDeque<>();
    private final EffectEngine engine;
    private static final class Flight {
        final Projectile entity;
        final float lifetime;
        Vec3 previous;
        double remaining;
        Vec3 handOffset;

        Flight(Projectile entity,Trail cfg) {
            this.entity=entity;
            previous=entity.position();
            remaining=cfg.trailSpacing;
            lifetime=sample(cfg.trailLife,cfg.trailLifeMax)/50f;
        }
    }
    private final ArrayList<Flight> flights=new ArrayList<>();
    private int time;

    RodTrail(EffectEngine engine) { this.engine=engine; }

    void clear() {
        for (var mark:marks) engine.remove(mark.display());
        marks.clear();
        flights.clear();
    }

    void track(Projectile entity,Trail cfg) {
        if (!cfg.shaderTrail && cfg.trailEnabled) flights.add(new Flight(entity,cfg));
    }

    void tick(Minecraft client,Trail cfg) {
        var player=client.player;
        if (cfg.shaderTrail || !cfg.trailEnabled || player==null) {
            if (!flights.isEmpty() || !marks.isEmpty()) clear();
            return;
        }
        if (cfg==AuroraClient.config.rodTrail) {
            var hook=player.fishing;
            if (!flights.isEmpty() && flights.getFirst().entity!=hook) flights.clear();
            if (hook!=null && flights.isEmpty() && !hook.isRemoved()) {
                var flight=new Flight(hook,cfg);
                boolean right=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT;
                if (!player.getMainHandItem().is(Items.FISHING_ROD)) right=!right;
                flight.handOffset=Vec3.directionFromRotation(0,player.getYRot()+(right?90:-90)).scale(.55).add(0,-.32,0);
                flights.add(flight);
            }
        }
        if (flights.isEmpty() && marks.isEmpty()) return;
        time++;
        for (var it=marks.iterator(); it.hasNext();) {
            var mark=it.next();
            if (time-mark.born()>=mark.lifetime()) {
                engine.remove(mark.display());
                it.remove();
            }
        }
        for (var it=flights.iterator();it.hasNext();) {
            var flight=it.next();
            var entity=flight.entity;
            if (entity.isRemoved()) { it.remove(); continue; }
            var next=entity.position();
            if (!(entity instanceof FishingHook hook) ||
                    hook.getHookedIn()==null && !hook.isInWater() && !hook.onGround())
                emit(flight,next,player.getEyePosition(),cfg);
            flight.previous=next;
        }
        if (marks.isEmpty()) return;
        var camera=client.gameRenderer.mainCamera();
        for (var mark:marks) {
            int age=time-mark.born();
            float life=1-age/(float)mark.lifetime();
            float size=(float)cfg.trailSize*life*(2-life);
            var rotation=new Quaternionf().rotateY((float)Math.toRadians(-camera.yRot()))
                    .rotateX((float)Math.toRadians(camera.xRot()));
            if (cfg.trailSpin) rotation.rotateZ(age*.16f);
            mark.display().setTransformation(new Transformation(new Vector3f(),rotation,new Vector3f(size),new Quaternionf()));
        }
    }

    private void emit(Flight flight,Vec3 to,Vec3 eye,Trail cfg) {
        var from=flight.previous;
        double length=from.distanceTo(to);
        // Skip discontinuities when the server relocates a projectile.
        if (length>4) { flight.remaining=cfg.trailSpacing; return; }
        while (flight.remaining<=length) {
            var pos=from.lerp(to,flight.remaining/length);
            flight.remaining+=cfg.trailSpacing;
            double distance=pos.distanceTo(eye);
            if (distance<1.2) continue;
            // Separate overlapping silhouettes along the first-person rod line.
            if (flight.handOffset!=null && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                double weight=Math.clamp((5-distance)/3.8,0,1);
                pos=pos.add(flight.handOffset.scale(weight));
            }
            if (marks.size()>=32) engine.remove(marks.removeFirst().display());
            var display=new ItemDisplay(net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY,engine.world());
            display.setItemStack(ITEMS[cfg.trailItem].getDefaultInstance());
            display.setItemTransform(ItemDisplayContext.NONE);
            display.setBrightnessOverride(new Brightness(15,15));
            engine.add(display,pos);
            marks.addLast(new Mark(display,time,flight.lifetime));
        }
        flight.remaining-=length;
    }
}
