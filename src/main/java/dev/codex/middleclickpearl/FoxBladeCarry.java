package dev.codex.middleclickpearl;

import org.joml.Quaternionf;
import org.joml.Vector3f;

final class FoxBladeCarry {
    private State last;
    private State now;
    private int sinceSprint;
    private int land;
    private boolean grounded;
    private boolean sliding;

    FoxBladeCarry() {
        this.reset(true, false);
    }

    void reset(boolean ground, boolean crouch) {
        this.grounded = ground;
        this.sliding = false;
        this.land = 100;
        this.sinceSprint = 100;
        this.last = this.now = new State(0.0f, 0.0f, 0.0f, crouch ? 1.0f : 0.0f, ground ? 0.0f : 1.0f, 0.0f);
    }

    private static float ease(float a, float b, float step) {
        return a + Math.clamp(b - a, -step, step);
    }

    void tick(float distance, boolean sprint, boolean crouch, boolean ground) {
        this.last = this.now;
        int n = this.sinceSprint = sprint ? 0 : Math.min(100, this.sinceSprint + 1);
        if (crouch && this.last.crouch == 0.0f && this.sinceSprint < 5 && distance > 0.075f) {
            this.sliding = true;
        }
        if (!crouch || distance < 0.045f) {
            this.sliding = false;
        }
        this.land = ground && !this.grounded ? 0 : Math.min(100, this.land + 1);
        this.grounded = ground;
        float stride = ground ? Math.clamp(distance, 0.0f, 0.36f) : 0.0f;
        this.now = new State(this.last.phase + stride * (sprint ? 2.55f : 3.9f), FoxBladeCarry.ease(this.last.pace, Math.min(1.0f, stride / 0.18f), 0.25f), FoxBladeCarry.ease(this.last.sprint, sprint ? 1.0f : 0.0f, 0.22f), FoxBladeCarry.ease(this.last.crouch, crouch ? 1.0f : 0.0f, 0.22f), FoxBladeCarry.ease(this.last.air, ground ? 0.0f : 1.0f, 0.25f), FoxBladeCarry.ease(this.last.slide, this.sliding ? 1.0f : 0.0f, 0.2f));
        if (this.last.phase > 6.284f) {
            float lap = (float)Math.PI * 2;
            this.last = new State(this.last.phase - lap, this.last.pace, this.last.sprint, this.last.crouch, this.last.air, this.last.slide);
            this.now = new State(this.now.phase - lap, this.now.pace, this.now.sprint, this.now.crouch, this.now.air, this.now.slide);
        }
    }

    private static float lerp(float a, float b, float f) {
        return a + (b - a) * f;
    }

    Offset at(boolean right, float f, float seconds) {
        float side = right ? 1.0f : -1.0f;
        float g = FoxBladeCarry.lerp(this.last.phase, this.now.phase, f);
        float low = FoxBladeCarry.lerp(this.last.crouch, this.now.crouch, f);
        float run = FoxBladeCarry.lerp(this.last.sprint, this.now.sprint, f);
        float air = FoxBladeCarry.lerp(this.last.air, this.now.air, f);
        float slide = FoxBladeCarry.lerp(this.last.slide, this.now.slide, f);
        float pace = FoxBladeCarry.lerp(this.last.pace, this.now.pace, f) * (1.0f - 0.84f * low) * (1.0f - slide) * (1.0f - air);
        float stride = (float)Math.sin(g) * side * pace;
        float step = (float)Math.cos(2.0f * g) * pace;
        float breath = (float)Math.sin(seconds * 1.65f) * side * (1.0f - 0.65f * pace);
        float settle = this.land >= 6 ? 0.0f : (float)Math.sin(Math.PI * (double)Math.min(1.0f, ((float)this.land + f) / 6.0f));
        return new Offset(stride * (0.012f + 0.034f * run) + side * (air * 0.014f + slide * 0.045f), 0.0025f * breath + stride * (0.01f + 0.019f * run) + 0.007f * step - 0.034f * low + 0.016f * air - 0.044f * settle, -stride * (0.017f + 0.04f * run) - 0.052f * air - 0.065f * slide + 0.012f * settle, side * (1.0f + 3.8f * run) * stride + side * (slide * 5.5f + air * 2.5f), 0.8f * breath + 1.8f * stride + 2.6f * air - 2.8f * settle, 0.65f * breath + (1.4f + 3.4f * run) * stride + side * (3.0f * air + 4.0f * slide));
    }

    private record State(float phase, float pace, float sprint, float crouch, float air, float slide) {
    }

    record Offset(float x, float y, float z, float direction, float lift, float twist) {
        Motion.Pose hand(Motion.Pose p) {
            return p.shift(this.x, this.y, this.z, this.direction, this.lift, this.twist);
        }

        Motion.Pose blade(Motion.Pose p) {
            float rad = (float)Math.PI / 180;
            Quaternionf q = p.rotation().rotateLocalZ(-this.direction * rad).rotateLocalX(this.lift * rad).rotateX(this.twist * rad);
            Vector3f e = q.getEulerAnglesZYX(new Vector3f()).div(rad);
            return new Motion.Pose(p.x() + this.x, p.y() + this.y, p.z() + this.z, e.z, e.y, e.x);
        }
    }
}
