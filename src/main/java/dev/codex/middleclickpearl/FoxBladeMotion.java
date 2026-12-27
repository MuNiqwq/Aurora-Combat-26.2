package dev.codex.middleclickpearl;

final class FoxBladeMotion {
    public static final float PIXEL = (float)(Math.tan(Math.toRadians(35.0)) / 90.0);
    public static final float SCALE = 1.3f;

    static Key k(int frame, int u, int v, int depth, int tipU, int tipV, int tipDepth, int bank, int arm, int tilt) {
        return FoxBladeMotion.g(frame, u, v, depth, tipU, tipV, tipDepth, bank, arm, tilt, u, v);
    }

    static Key g(int frame, int u, int v, int depth, int tipU, int tipV, int tipDepth, int bank, int arm, int tilt, int gripU, int gripV) {
        return new Key(frame, new float[]{u, v, 0.01f * (float)depth, tipU, tipV, 0.01f * (float)tipDepth, bank, arm, tilt, gripU, gripV});
    }

    static Key r(int f) {
        return FoxBladeMotion.k(f, 151, 125, 86, 232, 110, 137, 152, 29, 40);
    }

    static Key l(int f) {
        return FoxBladeMotion.k(f, 159, 163, 61, 23, 183, 85, 53, 125, 44);
    }

    private static Track track(Clip c, boolean right) {
        return FoxBladeFrames.clip(c, right);
    }

    public static float duration(Clip c) {
        Track tr = FoxBladeMotion.track(c, true);
        return (float)tr.keys[tr.keys.length - 1].frame / 30.0f;
    }

    private static float depth(Sample s) {
        float gx = (s.c(9) - 160.0f) * PIXEL;
        float gy = (90.0f - s.c(10)) * PIXEL;
        float x = (s.c(3) - 160.0f) * PIXEL;
        float y = (90.0f - s.c(4)) * PIXEL;
        float dot = gx * x + gy * y + 1.0f;
        float perp2 = gx * gx + gy * gy + 1.0f - dot * dot / (x * x + y * y + 1.0f);
        return Math.min(s.c(2), FoxBladeTurn.LENGTH / (float)Math.sqrt(Math.max(1.0E-8f, perp2)));
    }

    static Aim aim(Clip c, boolean right, float t) {
        Sample s = FoxBladeMotion.track(c, right).at(t);
        return new Aim(s.c(3), s.c(4), FoxBladeMotion.depth(s), s.c(5), s.c(6), s.c(9), s.c(10));
    }

    public static Motion.Pose pose(Clip c, boolean right, float t) {
        Sample s = FoxBladeMotion.track(c, right).at(t);
        float d = FoxBladeMotion.depth(s);
        return new Motion.Pose((s.c(0) - 160.0f) * d * PIXEL, (90.0f - s.c(1)) * d * PIXEL, -d, s.c(7), s.c(8), 0.0f);
    }

    public static Motion.Pose blade(Clip clip, boolean right, float t) {
        return FoxBladeTurn.at(right, FoxBladeMotion.aim(clip, right, t));
    }

    static Motion.Pose joined(Clip clip, boolean right, Motion.Pose from, float t) {
        return FoxBladeMotion.join(clip, from, FoxBladeMotion.pose(clip, right, t), t, false);
    }

    static Motion.Pose bladeJoined(Clip clip, boolean right, Motion.Pose from, float t) {
        return FoxBladeMotion.join(clip, from, FoxBladeMotion.blade(clip, right, t), t, true);
    }

    static float entryBlend(Clip c, float t) {
        float d = switch (c.ordinal()) {
            case 3, 4, 6 -> 0.055f;
            case 5 -> 0.07f;
            case 7 -> 0.3f;
            default -> 0.08f;
        };
        return t >= d ? 1.0f : Motion.smooth(t / d);
    }

    private static Motion.Pose join(Clip clip, Motion.Pose from, Motion.Pose target, float t, boolean rigid) {
        if (from == null) {
            return target;
        }
        float w = FoxBladeMotion.entryBlend(clip, t);
        return w >= 1.0f ? target : (rigid ? Motion.Pose.mixShortest(from, target, w) : Motion.Pose.mix(from, target, w));
    }

    private FoxBladeMotion() {
    }

    record Key(int frame, float[] channels) {
    }

    public static enum Clip {
        IDLE,
        DRAW,
        INSPECT,
        SLASH_RIGHT,
        SLASH_LEFT,
        HEAVY,
        COMBO_FINISH,
        SHEATHE,
        REDRAW;


        boolean equip() {
            return this == DRAW || this == REDRAW;
        }
    }

    static final class Track {
        final Key[] keys;
        final float[][] slope;

        Track(Key ... keys) {
            int i;
            this.keys = keys;
            this.slope = new float[keys.length][11];
            for (i = 1; i < keys.length; ++i) {
                if (keys[i].frame > keys[i - 1].frame) continue;
                throw new IllegalArgumentException("unordered fox frames");
            }
            for (i = 1; i < keys.length - 1; ++i) {
                float before = keys[i].frame - keys[i - 1].frame;
                float after = keys[i + 1].frame - keys[i].frame;
                for (int j = 0; j < 11; ++j) {
                    float a = (keys[i].channels[j] - keys[i - 1].channels[j]) / before;
                    float b = (keys[i + 1].channels[j] - keys[i].channels[j]) / after;
                    if (!(a * b > 0.0f)) continue;
                    this.slope[i][j] = 3.0f * (before + after) / ((before + 2.0f * after) / a + (2.0f * before + after) / b);
                }
            }
        }

        Sample at(float seconds) {
            float frame = seconds * 30.0f;
            int hi = this.keys.length - 1;
            int lo = 0;
            if (hi == 0 || frame <= (float)this.keys[0].frame) {
                return new Sample(this, 0, 0, 1.0f, 0.0f, 0.0f, 0.0f);
            }
            if (frame >= (float)this.keys[hi].frame) {
                return new Sample(this, hi, hi, 1.0f, 0.0f, 0.0f, 0.0f);
            }
            while (hi - lo > 1) {
                int m = hi + lo >>> 1;
                if ((float)this.keys[m].frame <= frame) {
                    lo = m;
                    continue;
                }
                hi = m;
            }
            float dt = this.keys[hi].frame - this.keys[lo].frame;
            float u = (frame - (float)this.keys[lo].frame) / dt;
            float v = 1.0f - u;
            return new Sample(this, lo, hi, (1.0f + 2.0f * u) * v * v, (3.0f - 2.0f * u) * u * u, u * v * v * dt, -u * u * v * dt);
        }
    }

    private record Sample(Track tr, int lo, int hi, float p, float q, float a, float b) {
        float c(int j) {
            return this.p * this.tr.keys[this.lo].channels[j] + this.q * this.tr.keys[this.hi].channels[j] + this.a * this.tr.slope[this.lo][j] + this.b * this.tr.slope[this.hi][j];
        }
    }

    record Aim(float tipU, float tipV, float palmDepth, float tipDepth, float bank, float gripU, float gripV) {
    }
}
