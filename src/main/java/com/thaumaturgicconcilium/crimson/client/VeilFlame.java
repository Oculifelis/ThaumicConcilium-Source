package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The veil flame, drawn the way the spirit flames of the Ultima Ratio deities are: a swaying spine that drifts back and
 * squashes against the ground, laid as camera-facing ribbons over a scrolling flipbook (textures/entity/
 * crimson_veil_flame.png, 8 frames of 64x16, U along the flame, V across). Five blended strands give the body, an
 * additive core runs up the middle, and twelve tongues curl off the sides, each living and dying on its own beat.
 * <p>
 * Everything here is built in the model space of a render layer (pixels, y down), so the flame follows the pose the
 * layer is drawn with. {@link #build} returns the quads, {@link #emit} writes them to a vertex consumer. The same file
 * serves both game versions; the render types live in {@link VeilRender}.
 */
public final class VeilFlame {
    static final int FULL_BRIGHT = 15728880;
    private static final int N = 22;
    private static final float[][] STRANDS = {{-0.7F, 0.8F, 0.5F}, {0.7F, 0.8F, 0.5F}, {-0.3F, 1.0F, 0.5F}, {0.3F, 1.0F, 0.5F}, {0.0F, 1.5F, 0.34F}};

    private VeilFlame() {
    }

    /** One textured quad: four corners of (x, y, z, u, v) in model blocks, a colour, and the pass it goes in. */
    public record Quad(float[] v, int argb, boolean additive) {
    }

    /**
     * The flame's proportions in pixels. {@code y0} is where the flame starts along its local +y, {@code length} how
     * far it runs, {@code width} its widest half-width; {@code bend} scales the sway, the back drift and the tongues;
     * {@code tongueDir} 1 curls the tongues back toward the root, -1 throws them on ahead (a rising flame).
     */
    public record Shape(float y0, float length, float width, float bend, float tongueDir, int outer, int core) {
    }

    /**
     * Builds the quads. {@code local} maps flame space (pixels; +y along the flame) into model pixels. {@code room} is
     * how many pixels the flame may run before the ground (a large number for open air). {@code camera} is the camera
     * in model blocks.
     */
    public static List<Quad> build(Shape sh, Matrix4f local, float age, float intensity, float room, Vector3f camera) {
        List<Quad> out = new ArrayList<>(64);
        if (intensity <= 0.01F) {
            return out;
        }
        float t = age * 0.11F;
        float squash = Math.min(1.0F, Math.max(4.0F, room) / sh.length());
        float spread = 1.0F + (1.0F - squash) * 0.7F;
        float b = sh.bend();
        Vector3f[] spine = new Vector3f[N];
        float[] wid = new float[N];
        for (int i = 0; i < N; i++) {
            float s = i / (N - 1.0F);
            float x = b * (4.2F * Mth.sin(s * 3.0F + t) * (float) Math.pow(s, 1.1) + 1.4F * Mth.sin(s * 6.0F + t * 1.7F) * s);
            float y = sh.y0() + s * sh.length() * squash;
            float z = (10.0F * (float) Math.pow(s, 1.5) * squash * b + 2.0F * Mth.sin(s * 2.7F + t * 0.8F) * s * b) * spread;
            spine[i] = new Vector3f(x, y, z);
            wid[i] = (sh.width() * (0.75F + 0.6F * Mth.sin(Math.min(1.0F, s * 1.6F) * Mth.PI * 0.85F)) * (float) Math.pow(1.0F - s, 1.1) + 0.3F) * spread;
        }
        int frame = Math.floorMod((int) (age * 0.5F), 8);

        for (int j = 0; j < STRANDS.length; j++) {
            float[] st = STRANDS[j];
            Vector3f[] pts = new Vector3f[N];
            float[] w = new float[N];
            for (int i = 0; i < N; i++) {
                float s = i / (N - 1.0F);
                Vector3f p = spine[i];
                pts[i] = place(local, p.x + st[0] * wid[i] + 1.2F * Mth.sin(s * 5.0F + t * 1.3F + j) * s * b, p.y,
                        p.z + 1.5F * Mth.cos(s * 4.0F + j + t) * b);
                w[i] = wid[i] * st[1];
            }
            ribbon(out, pts, w, (frame + j * 3) % 8, argb(sh.outer(), st[2] * intensity), false, camera);
        }

        int nc = N - 6;
        Vector3f[] core = new Vector3f[nc];
        float[] cw = new float[nc];
        for (int i = 0; i < nc; i++) {
            core[i] = place(local, spine[i].x, spine[i].y, spine[i].z);
            cw[i] = wid[i] * 0.3F;
        }
        ribbon(out, core, cw, (frame + 5) % 8, argb(sh.core(), 0.5F * intensity), true, camera);

        for (int j = 0; j < 12; j++) {
            float s0 = 0.05F + 0.75F * j / 12.0F + 0.03F * Mth.sin(j * 7.1F);
            float side = (j & 1) == 0 ? 1.0F : -1.0F;
            float life = (age * 0.09F + j * 0.37F) % 1.0F;
            float len = (10.0F + 8.0F * Math.abs(Mth.sin(j * 3.3F))) * (1.25F - s0) * (0.5F + 0.6F * Mth.sin(life * Mth.PI)) * b;
            float curl = 0.6F + 0.6F * Math.abs(Mth.sin(j * 1.7F));
            float fi = s0 * (N - 1);
            int i0 = Math.min(N - 2, (int) fi);
            float f = fi - i0;
            Vector3f root = new Vector3f(spine[i0]).lerp(spine[i0 + 1], f);
            float w0 = Mth.lerp(f, wid[i0], wid[i0 + 1]);
            Vector3f[] pts = new Vector3f[8];
            float[] w = new float[8];
            for (int k = 0; k < 8; k++) {
                float u = k / 7.0F;
                float ang = u * curl * 1.6F;
                pts[k] = place(local, root.x + side * (w0 * 0.9F + Mth.sin(ang) * len * 0.8F),
                        root.y + sh.tongueDir() * (-Mth.sin(ang * 0.8F) * len * 0.6F + u * 2.0F),
                        root.z + u * 2.0F + Mth.sin(t * 2.0F + j) * u);
                w[k] = w0 * 0.33F * (float) Math.pow(1.0F - u, 0.8) + 0.15F;
            }
            boolean add = j % 3 == 0;
            ribbon(out, pts, w, (frame + j) % 8, argb(add ? sh.core() : sh.outer(), 0.6F * intensity * Mth.sin(life * Mth.PI)), add, camera);
        }
        return out;
    }

    /** Writes the quads of one pass. */
    public static void emit(PoseStack.Pose pose, VertexConsumer buf, List<Quad> quads, boolean additive) {
        for (Quad q : quads) {
            if (q.additive() != additive) {
                continue;
            }
            float[] v = q.v();
            for (int c = 0; c < 4; c++) {
                int o = c * 5;
                buf.addVertex(pose, v[o], v[o + 1], v[o + 2]).setColor(q.argb()).setUv(v[o + 3], v[o + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
            }
        }
    }

    /** The camera in the model space of a layer pose (the pose is camera relative, so the camera is its origin). */
    public static Vector3f camera(PoseStack pose) {
        return new Matrix4f(pose.last().pose()).invert().transformPosition(0.0F, 0.0F, 0.0F, new Vector3f());
    }

    private static Vector3f place(Matrix4f local, float x, float y, float z) {
        return local.transformPosition(x, y, z, new Vector3f()).div(16.0F);
    }

    static int argb(int rgb, float alpha) {
        return (Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    /** A strip of quads along the points, each segment turned to face the camera; widths in pixels. */
    static void ribbon(List<Quad> out, Vector3f[] pts, float[] w, int frame, int argb, boolean additive, Vector3f cam) {
        if ((argb >>> 24) < 3) {
            return;
        }
        int n = pts.length;
        float[] cum = new float[n];
        for (int i = 1; i < n; i++) {
            cum[i] = cum[i - 1] + pts[i].distance(pts[i - 1]);
        }
        float total = Math.max(1.0E-4F, cum[n - 1]);
        float v0 = frame / 8.0F;
        float v1 = (frame + 1) / 8.0F;
        Vector3f prev = null;
        for (int i = 0; i < n - 1; i++) {
            Vector3f a = pts[i];
            Vector3f c = pts[i + 1];
            Vector3f along = new Vector3f(c).sub(a);
            if (along.lengthSquared() < 1.0E-10F) {
                continue;
            }
            Vector3f side = along.cross(new Vector3f(cam).sub(a));
            if (side.lengthSquared() < 1.0E-10F) {
                continue;
            }
            side.normalize();
            Vector3f sa = prev != null ? new Vector3f(prev).mul(w[i] / 16.0F) : new Vector3f(side).mul(w[i] / 16.0F);
            Vector3f sb = new Vector3f(side).mul(w[i + 1] / 16.0F);
            prev = side;
            float ua = cum[i] / total;
            float ub = cum[i + 1] / total;
            out.add(new Quad(new float[]{
                    a.x - sa.x, a.y - sa.y, a.z - sa.z, ua, v1,
                    c.x - sb.x, c.y - sb.y, c.z - sb.z, ub, v1,
                    c.x + sb.x, c.y + sb.y, c.z + sb.z, ub, v0,
                    a.x + sa.x, a.y + sa.y, a.z + sa.z, ua, v0}, argb, additive));
        }
    }
}
