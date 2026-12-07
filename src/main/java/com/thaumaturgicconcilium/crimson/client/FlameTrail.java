package com.thaumaturgicconcilium.crimson.client;

import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Crimson Bulwark's empowering cast leaving its hand: a stream of the same red flame it holds up
 * ({@link VeilFlame}, textures/entity/crimson_bulwark_flame.png) pours along an arc to each empowered cult member.
 * The bright head runs out in {@link #TRAVEL} ticks, the tail lets go of the hand after {@link #TAIL_START} and is
 * drawn in after it, and a small flame flares up on the member as the head lands, fading out by {@link #LIFE}.
 * <p>
 * The stream is laid like the hand flame: five blended camera-facing strands over the scrolling flipbook (U from the
 * head back to the tail, so the head carries the texture's white-hot root and the tail its faded tip), an additive
 * white core, and curling tongues that peel off the sides, trail back and rise, each on its own beat. All of it is
 * in the model space of the Bulwark's render layer (pixels, y down), like {@link SummonerVestmentLayer#handFlame}.
 */
public final class FlameTrail {
    /** Ticks the head takes from the hand to the target. */
    public static final float TRAVEL = 5.0F;
    /** Ticks after landing that the tail lets go of the hand. */
    public static final float TAIL_START = 4.0F;
    /** Ticks the whole effect lasts, flare included. */
    public static final float LIFE = 16.0F;
    /** Half-width of the stream at its head, in pixels. */
    public static final float WIDTH = 2.9F;
    /** Height of the arc at mid-way, as a share of the distance. */
    public static final float ARC = 0.16F;
    /** Sideways sway of the stream, in pixels (plus a little per pixel of distance). */
    public static final float SWAY = 2.2F;
    /** Number of tongues along the stream. */
    public static final int TONGUES = 11;

    private static final int N = 26;
    private static final Vector3f UP = new Vector3f(0.0F, -1.0F, 0.0F);
    private static final float[][] STRANDS = {{-0.65F, 0.75F, 0.5F}, {0.65F, 0.75F, 0.5F}, {-0.25F, 1.0F, 0.5F}, {0.25F, 1.0F, 0.5F}, {0.0F, 1.4F, 0.34F}};

    private FlameTrail() {
    }

    /**
     * Adds one stream's quads. {@code from} and {@code to} are in model pixels, {@code age} is ticks since the cast
     * landed, {@code time} the render age for the flicker, {@code seed} keeps two streams apart, {@code camera} is in
     * model blocks.
     */
    public static void build(List<VeilFlame.Quad> out, Vector3f from, Vector3f to, float age, float time, int seed, int outer, Vector3f camera) {
        if (age < 0.0F || age >= LIFE) {
            return;
        }
        Vector3f d = new Vector3f(to).sub(from);
        float len = d.length();
        if (len < 2.0F) {
            return;
        }
        float head = easeOut(clamp(age / TRAVEL));
        float tail = easeIn(clamp((age - TAIL_START) / (LIFE - 3.0F - TAIL_START)));
        float fade = clamp((LIFE - age) / 5.0F);
        float t = time * 0.11F + seed * 1.37F;
        Vector3f side = new Vector3f(d).cross(UP);
        if (side.lengthSquared() < 1.0E-6F) {
            side.set(1.0F, 0.0F, 0.0F);
        }
        side.normalize();
        Vector3f back = new Vector3f(d).normalize().negate();
        Vector3f cam = new Vector3f(camera).mul(16.0F);
        int frame = Math.floorMod((int) (time * 0.5F), 8);

        if (head - tail > 0.015F) {
            Vector3f[] spine = new Vector3f[N];
            Vector3f[] facing = new Vector3f[N];
            float[] wid = new float[N];
            for (int i = 0; i < N; i++) {
                float u = i / (N - 1.0F);
                float s = head - u * (head - tail);
                spine[i] = path(from, d, len, side, s, t);
                float grow = 0.55F + 0.45F * clamp(age / 2.0F);
                wid[i] = WIDTH * grow * (1.0F - 0.74F * (float) Math.pow(u, 0.85)) * Math.min(1.0F, 0.5F + u * 8.0F)
                        * (0.88F + 0.12F * Mth.sin(u * 9.0F - t * 3.0F)) + 0.25F;
            }
            for (int i = 0; i < N; i++) {
                Vector3f along = new Vector3f(spine[Math.min(N - 1, i + 1)]).sub(spine[Math.max(0, i - 1)]);
                Vector3f f = along.cross(new Vector3f(cam).sub(spine[i]));
                facing[i] = f.lengthSquared() < 1.0E-8F ? new Vector3f(side) : f.normalize();
            }

            for (int j = 0; j < STRANDS.length; j++) {
                float[] st = STRANDS[j];
                Vector3f[] pts = new Vector3f[N];
                float[] w = new float[N];
                for (int i = 0; i < N; i++) {
                    float u = i / (N - 1.0F);
                    float off = st[0] * wid[i] + 1.1F * Mth.sin(u * 5.0F - t * 1.3F + j) * u;
                    pts[i] = new Vector3f(facing[i]).mul(off).add(spine[i]).fma(0.9F * Mth.cos(u * 4.0F + j + t) * u, UP).div(16.0F);
                    w[i] = wid[i] * st[1];
                }
                VeilFlame.ribbon(out, pts, w, (frame + j * 3) % 8, VeilFlame.argb(outer, st[2] * fade), false, camera);
            }

            int nc = N - 7;
            Vector3f[] core = new Vector3f[nc];
            float[] cw = new float[nc];
            for (int i = 0; i < nc; i++) {
                core[i] = new Vector3f(spine[i]).div(16.0F);
                cw[i] = wid[i] * 0.34F;
            }
            VeilFlame.ribbon(out, core, cw, (frame + 5) % 8, VeilFlame.argb(0xFFFFFF, 0.55F * fade), true, camera);

            for (int j = 0; j < TONGUES; j++) {
                float u0 = 0.06F + 0.8F * j / TONGUES + 0.03F * Mth.sin(j * 7.1F + seed);
                float dir = ((j + seed) & 1) == 0 ? 1.0F : -1.0F;
                float life = (time * 0.1F + j * 0.37F + seed * 0.21F) % 1.0F;
                float fi = u0 * (N - 1);
                int i0 = Math.min(N - 2, (int) fi);
                float fr = fi - i0;
                Vector3f root = new Vector3f(spine[i0]).lerp(spine[i0 + 1], fr);
                Vector3f across = new Vector3f(facing[i0]).lerp(facing[i0 + 1], fr).normalize().mul(dir);
                float w0 = Mth.lerp(fr, wid[i0], wid[i0 + 1]);
                float tl = (3.2F + 2.6F * Math.abs(Mth.sin(j * 3.3F + seed))) * (w0 / WIDTH + 0.25F) * (0.45F + 0.65F * Mth.sin(life * Mth.PI));
                float curl = 0.6F + 0.6F * Math.abs(Mth.sin(j * 1.7F));
                Vector3f[] pts = new Vector3f[8];
                float[] w = new float[8];
                for (int k = 0; k < 8; k++) {
                    float v = k / 7.0F;
                    float ang = v * curl * 1.6F;
                    pts[k] = new Vector3f(root).fma(w0 * 0.7F + Mth.sin(ang) * tl * 0.45F, across).fma(v * tl * 0.9F, back)
                            .fma((1.0F - Mth.cos(ang)) * tl * 0.3F + v * 0.8F, UP).div(16.0F);
                    w[k] = w0 * 0.45F * (float) Math.pow(1.0F - v, 0.8) + 0.12F;
                }
                boolean add = j % 3 == 0;
                VeilFlame.ribbon(out, pts, w, (frame + j) % 8, VeilFlame.argb(add ? 0xFFFFFF : outer, 0.6F * fade * Mth.sin(life * Mth.PI)), add, camera);
            }
        }

        float flare = clamp((age - TRAVEL + 1.0F) / 2.0F) * (float) Math.pow(clamp((LIFE - age) / (LIFE - TRAVEL)), 0.8);
        if (flare > 0.02F) {
            Matrix4f local = new Matrix4f().translate(to).rotateZ(Mth.PI);
            float k = 0.55F + 0.45F * flare;
            VeilFlame.Shape shape = new VeilFlame.Shape(-6.0F, 17.0F * k, 4.4F * k, 0.28F * k, -1.0F, outer, 0xFFFFFF);
            out.addAll(VeilFlame.build(shape, local, time + seed * 9.0F, flare, 1000.0F, camera));
        }
    }

    /** A point on the stream's arc, {@code s} from 0 at the hand to 1 at the target, in model pixels. */
    private static Vector3f path(Vector3f from, Vector3f d, float len, Vector3f side, float s, float t) {
        float bow = Mth.sin(s * Mth.PI);
        float amp = (SWAY + len * 0.03F) * bow;
        return new Vector3f(d).mul(s).add(from)
                .fma(ARC * len * bow + amp * 0.45F * Mth.cos(s * 7.5F - t * 1.6F), UP)
                .fma(amp * Mth.sin(s * 9.4F - t * 2.0F), side);
    }

    private static float clamp(float v) {
        return Mth.clamp(v, 0.0F, 1.0F);
    }

    private static float easeOut(float v) {
        return 1.0F - (1.0F - v) * (1.0F - v);
    }

    private static float easeIn(float v) {
        return v * v;
    }
}
