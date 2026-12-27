package dev.codex.middleclickpearl;

import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class FoxBladeTurn {
    private static final float PX = FoxBladeMotion.PIXEL;
    private static final float TIP_X = 0.745f;
    private static final float TIP_Y = 0.054f;
    static final float LENGTH = (float)Math.hypot(0.745f, 0.054f) * 1.3f;
    private static final float AXIS = (float)Math.atan2(0.054f, 0.745f);
    private static final float RAD = (float)Math.PI / 180;

    static Motion.Pose at(boolean right, FoxBladeMotion.Aim aim) {
        float half;
        float middle;
        float depth = aim.palmDepth();
        Vector3f grip = new Vector3f((aim.gripU() - 160.0f) * PX * depth, (90.0f - aim.gripV()) * PX * depth, -depth);
        Vector3f ray = new Vector3f((aim.tipU() - 160.0f) * PX, (90.0f - aim.tipV()) * PX, -1.0f);
        float norm = ray.lengthSquared();
        float branch = (middle = grip.dot((Vector3fc)ray) / norm) - (half = (float)Math.sqrt(Math.max(0.0f, (LENGTH * LENGTH - grip.lengthSquared()) / norm + middle * middle))) > 0.09f && Math.abs(aim.tipDepth() - (middle - half)) < 0.075f && aim.tipDepth() < middle ? -1.0f : 1.0f;
        Vector3f forward = ray.mul(middle + half * branch).sub((Vector3fc)grip);
        if (forward.lengthSquared() < 1.0E-8f) {
            forward.set(right ? 1.0f : -1.0f, 0.0f, 0.0f);
        }
        forward.normalize();
        Vector3f up = new Vector3f((Vector3fc)grip).negate().cross((Vector3fc)forward);
        if (up.lengthSquared() < 1.0E-9f) {
            up.set(0.0f, 1.0f, 0.0f).cross((Vector3fc)forward);
        }
        up.normalize();
        Vector3f face = new Vector3f((Vector3fc)forward).cross((Vector3fc)up);
        Quaternionf q = new Quaternionf().setFromNormalized((Matrix3fc)new Matrix3f((Vector3fc)forward, (Vector3fc)up, (Vector3fc)face)).rotateX(aim.bank() * ((float)Math.PI / 180)).rotateZ(-AXIS);
        Vector3f e = q.getEulerAnglesZYX(new Vector3f()).div((float)Math.PI / 180);
        return new Motion.Pose(grip.x, grip.y, grip.z, e.z, e.y, e.x);
    }

    static ArmFrame arm(Motion.Pose palm, boolean right, boolean mirror) {
        float a = palm.angle() * ((float)Math.PI / 180);
        float b = palm.pitch() * ((float)Math.PI / 180);
        Vector3f towardEye = new Vector3f(-palm.x(), -palm.y(), -palm.z()).normalize();
        Vector3f alongImage = new Vector3f((float)Math.cos(a), -((float)Math.sin(a)), 0.0f);
        alongImage.fma(-alongImage.dot((Vector3fc)towardEye), (Vector3fc)towardEye).normalize();
        Vector3f y = alongImage.mul(-((float)Math.cos(b))).fma(-((float)Math.sin(b)), (Vector3fc)towardEye);
        Vector3f x = new Vector3f(-1.0f, 0.0f, 0.0f);
        x.fma(-x.dot((Vector3fc)y), (Vector3fc)y);
        if (x.lengthSquared() < 1.0E-7f) {
            x.set(0.0f, 0.0f, -1.0f).fma(-y.dot(0.0f, 0.0f, -1.0f), (Vector3fc)y);
        }
        x.normalize().rotateAxis(palm.roll() * ((float)Math.PI / 180), y.x, y.y, y.z);
        Vector3f z = new Vector3f((Vector3fc)x).cross((Vector3fc)y);
        float sign = mirror ? -1.0f : 1.0f;
        return new ArmFrame(sign * palm.x(), palm.y(), palm.z(), x.x, sign * x.y, sign * x.z, sign * y.x, y.y, y.z, sign * z.x, z.y, z.z);
    }

    private FoxBladeTurn() {
    }
}
