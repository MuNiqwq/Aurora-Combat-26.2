package dev.codex.middleclickpearl;

import java.io.*;
import java.util.zip.ZipFile;
import org.joml.*;
import java.lang.Math;

final class OctanePov {
    final int[] counts=new int[9];
    final Clip[] clips;
    private static Vector3f vec(DataInputStream in) throws IOException {
        return new Vector3f(in.readFloat(), in.readFloat(), in.readFloat());
    }
    OctanePov(ZipFile zip)throws IOException{
        try(var in=ApexKnife.data(zip,"geometry/octane_pov")){
            int i;
            if (in.readInt() != 1330665010) {
                throw new IOException("octane pov");
            }
            clips = new Clip[in.readInt()];
            for (i = 0; i < 9; ++i) {
                counts[i] = in.readInt();
            }
            for (i = 0; i < clips.length; ++i) {
                int n = in.readInt();
                int j = in.readInt();
                float fps = in.readFloat();
                Frame[] fs = new Frame[n];
                for (int f = 0; f < n; ++f) {
                    Vector3f r = OctanePov.vec(in);
                    Vector3f l = OctanePov.vec(in);
                    Joint[] js = new Joint[j];
                    for (int k = 0; k < j; ++k) {
                        float x0 = in.readFloat();
                        float x1 = in.readFloat();
                        float x2 = in.readFloat();
                        float tx = in.readFloat();
                        float y0 = in.readFloat();
                        float y1 = in.readFloat();
                        float y2 = in.readFloat();
                        float ty = in.readFloat();
                        float z0 = in.readFloat();
                        float z1 = in.readFloat();
                        float z2 = in.readFloat();
                        float tz = in.readFloat();
                        Matrix3f rot = new Matrix3f(x0, y0, z0, x1, y1, z1, x2, y2, z2);
                        js[k] = new Joint(new Vector3f(tx, ty, tz), new Quaternionf().setFromUnnormalized((Matrix3fc)rot).normalize(), (float)Math.sqrt(x0 * x0 + y0 * y0 + z0 * z0));
                    }
                    fs[f] = new Frame(r, l, js);
                }
                clips[i] = new Clip(fs, fps);
            }
        }
    }
    record Clip(Frame[] frames, float fps) {
        float seconds() {
            return (float)(this.frames.length - 1) / this.fps;
        }

        Frame at(float seconds) {
            float pos = Math.clamp(seconds * this.fps, 0.0f, (float)this.frames.length - 1.0f);
            int n = (int)pos;
            return this.frames[n].mix(this.frames[Math.min(n + 1, this.frames.length - 1)], pos - (float)n, false);
        }
    }

    record Frame(Vector3f main, Vector3f off, Joint[] joints) {
        Frame mix(Frame b, float t, boolean rigid) {
            if (t <= 0.0f) {
                return this;
            }
            if (t >= 1.0f) {
                return b;
            }
            Joint[] parts = new Joint[this.joints.length];
            parts[0] = this.joints[0].mix(b.joints[0], t);
            for (int i = 1; i < parts.length; ++i) {
                parts[i] = rigid ? this.joints[i].relativeTo(this.joints[0]).mix(b.joints[i].relativeTo(b.joints[0]), t).placedOn(parts[0]) : this.joints[i].mix(b.joints[i], t);
            }
            return new Frame(this.main.lerp((Vector3fc)b.main, t, new Vector3f()), this.off.lerp((Vector3fc)b.off, t, new Vector3f()), parts);
        }
    }

    record Joint(Vector3f pos, Quaternionf rot, float scale) {
        Joint mix(Joint b, float t) {
            return new Joint(this.pos.lerp((Vector3fc)b.pos, t, new Vector3f()), this.rot.slerp((Quaternionfc)b.rot, t, new Quaternionf()), this.scale + (b.scale - this.scale) * t);
        }

        Matrix4f matrix() {
            return new Matrix4f().translationRotateScale((Vector3fc)this.pos, (Quaternionfc)this.rot, this.scale);
        }

        Joint relativeTo(Joint root) {
            Quaternionf inv = root.rot.conjugate(new Quaternionf());
            return new Joint(inv.transform(new Vector3f((Vector3fc)this.pos).sub((Vector3fc)root.pos)).div(root.scale), inv.mul((Quaternionfc)this.rot, new Quaternionf()), this.scale / root.scale);
        }

        Joint placedOn(Joint root) {
            return new Joint(root.rot.transform(new Vector3f((Vector3fc)this.pos).mul(root.scale)).add((Vector3fc)root.pos), root.rot.mul((Quaternionfc)this.rot, new Quaternionf()), this.scale * root.scale);
        }
    }

}
