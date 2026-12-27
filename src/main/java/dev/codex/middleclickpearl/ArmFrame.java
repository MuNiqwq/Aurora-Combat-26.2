package dev.codex.middleclickpearl;

import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

record ArmFrame(float x, float y, float z, float xx, float xy, float xz, float yx, float yy, float yz, float zx, float zy, float zz) {
    public Vector3f point(float px, float py, float pz) {
        return new Vector3f(this.x + this.xx * px + this.yx * py + this.zx * pz, this.y + this.xy * px + this.yy * py + this.zy * pz, this.z + this.xz * px + this.yz * py + this.zz * pz);
    }

    public Quaternionf rotation() {
        return new Quaternionf().setFromNormalized((Matrix3fc)new Matrix3f(this.xx, this.xy, this.xz, this.yx, this.yy, this.yz, this.zx, this.zy, this.zz));
    }

    public static ArmFrame at(Motion.Pose wrist, boolean right, boolean mirror) {
        float side = right != mirror ? 1.0f : -1.0f;
        float x = (mirror ? -wrist.x() : wrist.x()) + side * 0.024f;
        float y = wrist.y() - 0.019f;
        float z = wrist.z() + 0.014f;
        float yx = x - side * 0.61f;
        float yy = y + 0.66f;
        float yz = z - 0.11f;
        float length = (float)Math.sqrt(yx * yx + yy * yy + yz * yz);
        float xx = -1.0f + (yx /= length) * yx;
        float xy = yx * (yy /= length);
        float xz = yx * (yz /= length);
        float width = (float)Math.sqrt(xx * xx + xy * xy + xz * xz);
        float zx = (xy /= width) * yz - (xz /= width) * yy;
        float zy = xz * yx - (xx /= width) * yz;
        float zz = xx * yy - xy * yx;
        double twist = (double)side * (0.24 + 0.3 * Math.sin(Math.toRadians(wrist.roll())));
        float c = (float)Math.cos(twist);
        float s = (float)Math.sin(twist);
        return new ArmFrame(x, y, z, xx * c - zx * s, xy * c - zy * s, xz * c - zz * s, yx, yy, yz, zx * c + xx * s, zy * c + xy * s, zz * c + xz * s);
    }

    public static ArmFrame atAnimated(Motion.Pose wrist, boolean right, boolean mirror) {
        Motion.Pose positionOnly = new Motion.Pose(wrist.x(), wrist.y(), wrist.z(), 0.0f, 0.0f, 0.0f);
        ArmFrame base = ArmFrame.at(positionOnly, right, mirror);
        Quaternionf rotation = base.rotation().mul((Quaternionfc)wrist.rotation());
        Vector3f xAxis = rotation.transform(new Vector3f(1.0f, 0.0f, 0.0f));
        Vector3f yAxis = rotation.transform(new Vector3f(0.0f, 1.0f, 0.0f));
        Vector3f zAxis = rotation.transform(new Vector3f(0.0f, 0.0f, 1.0f));
        return new ArmFrame(base.x(), base.y(), base.z(), xAxis.x, xAxis.y, xAxis.z, yAxis.x, yAxis.y, yAxis.z, zAxis.x, zAxis.y, zAxis.z);
    }
}
