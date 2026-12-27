package dev.codex.middleclickpearl;

import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

final class Motion {
    public static final Pose R = new Pose(0.356f, -0.333f, -0.68f, 159.0f, -11.0f, -22.0f);
    public static final Pose L = new Pose(-0.373f, -0.378f, -0.65f, 10.0f, -6.0f, 15.0f);
    static final Pose RUN_R = new Pose(0.785f, 0.25f, -0.7f, 185.0f, 69.0f, 127.0f);
    static final Pose RUN_L = new Pose(-0.074f, -0.343f, -0.71f, 178.0f, 20.0f, 149.0f);
    static final Pose LOW_R = new Pose(0.12f, -0.4f, -0.67f, 119.0f, 73.0f, -42.0f);
    static final Pose LOW_L = new Pose(-0.13f, -0.39f, -0.65f, 46.0f, 68.0f, 133.0f);
    static float smooth(float value) {
        float f = Math.clamp(value, 0.0f, 1.0f);
        return f * f * (3.0f - 2.0f * f);
    }

    public static Motion.Pose carry(boolean right, float phase, float step, float run, float low, float seconds) {
        float side = right ? 1.0f : -1.0f;
        float swing = (float)Math.sin(phase) * side * step;
        float rise = (float)Math.cos(phase * 2.0f) * step;
        float breath = 0.0035f * (float)Math.sin(seconds * 2.0f) * (1.0f - step);
        Motion.Pose walk = (right ? Motion.R : Motion.L).shift(0.021f * swing, 0.012f * rise + 0.013f * swing + breath, -0.023f * swing, 2.2f * swing, 2.8f * swing, 1.4f * rise);
        Motion.Pose sprint = (right ? Motion.RUN_R : Motion.RUN_L).shift((right ? 0.028f : 0.048f) * swing, (right ? 0.018f : 0.013f) * rise + (right ? 0.015f : 0.009f) * swing, -0.024f * swing, (right ? 2.7f : 4.3f) * swing, (right ? 2.1f : 3.4f) * swing, 2.2f * rise);
        return Motion.Pose.mix(Motion.Pose.mix(walk, sprint, run), right ? Motion.LOW_R : Motion.LOW_L, low);
    }
    public record Pose(float x, float y, float z, float angle, float pitch, float roll) {
        public Pose shift(float x, float y, float z, float angle, float pitch, float roll) {
            return new Pose(this.x + x, this.y + y, this.z + z, this.angle + angle, this.pitch + pitch, this.roll + roll);
        }

        static Pose mix(Pose a, Pose b, float f) {
            return a.shift((b.x - a.x) * f, (b.y - a.y) * f, (b.z - a.z) * f, (b.angle - a.angle) * f, (b.pitch - a.pitch) * f, (b.roll - a.roll) * f);
        }

        static Pose mixShortest(Pose a, Pose b, float f) {
            if (f <= 0.0f) {
                return a;
            }
            if (f >= 1.0f) {
                return b;
            }
            Vector3f e = a.rotation().slerp((Quaternionfc)b.rotation(), f).getEulerAnglesZYX(new Vector3f()).mul(57.295776f);
            return new Pose(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f, a.z + (b.z - a.z) * f, e.z, e.y, e.x);
        }

        Quaternionf rotation() {
            float rad = (float)Math.PI / 180;
            return new Quaternionf().rotationZYX(this.angle * rad, this.pitch * rad, this.roll * rad);
        }
    }

}
