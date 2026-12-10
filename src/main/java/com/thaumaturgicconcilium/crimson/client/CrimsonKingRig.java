package com.thaumaturgicconcilium.crimson.client;

import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Moves a Crimson King model after its pose is reset: the art's part scales, a travelling wave down every tentacle,
 * the halo of floating eyes turning about z, the head following the look, and the parts only the enraged form shows.
 *
 * <p>Tentacle wave (from the art's model.json): segment k (0 at the base) adds
 * {@code wave * (sin(clock + phase + 0.8k) - sin(phase + 0.8k))} to its rest x rotation and 0.4 of that to z, so the
 * rest pose is frame 0. The clock runs at {@link #IDLE_SPEED} per tick, {@link #ATTACK_SPEED} while fighting
 * (advanced by the renderer so a change of pace never jumps).
 */
final class CrimsonKingRig {
    static final float IDLE_SPEED = 0.12F;
    static final float ATTACK_SPEED = 0.3F;
    /** Halo turn, radians per tick. */
    static final float HALO_SPIN = 0.03F;

    private final ModelPart[] scaled;
    private final float[] scales;
    private final ModelPart[][] tentacles;
    private final float[] waves;
    private final float[] phases;
    private final ModelPart[] enragedOnly;
    private final ModelPart head;
    private final ModelPart halo;

    CrimsonKingRig(ModelPart root, Map<String, Float> partScales, String[][] tentaclePaths, float[] waves, float[] phases, String[] enragedOnly) {
        this.scaled = new ModelPart[partScales.size()];
        this.scales = new float[partScales.size()];
        int i = 0;
        for (Map.Entry<String, Float> e : partScales.entrySet()) {
            scaled[i] = at(root, e.getKey());
            scales[i++] = e.getValue();
        }
        this.tentacles = new ModelPart[tentaclePaths.length][];
        for (int t = 0; t < tentaclePaths.length; t++) {
            tentacles[t] = new ModelPart[tentaclePaths[t].length];
            for (int k = 0; k < tentaclePaths[t].length; k++) {
                tentacles[t][k] = at(root, tentaclePaths[t][k]);
            }
        }
        this.waves = waves;
        this.phases = phases;
        this.enragedOnly = new ModelPart[enragedOnly.length];
        for (int p = 0; p < enragedOnly.length; p++) {
            this.enragedOnly[p] = at(root, enragedOnly[p]);
        }
        this.head = at(root, "root/body/head");
        ModelPart body = at(root, "root/body");
        this.halo = body.hasChild("halo") ? body.getChild("halo") : null;
    }

    /** A part by its path from the model root, e.g. {@code root/body/head}. */
    static ModelPart at(ModelPart root, String path) {
        ModelPart p = root;
        for (String name : path.split("/")) {
            p = p.getChild(name);
        }
        return p;
    }

    /** Clock advance per tick for the King's pace. */
    static float speed(boolean fighting) {
        return fighting ? ATTACK_SPEED : IDLE_SPEED;
    }

    void pose(float clock, float age, float headYaw, float headPitch, boolean enraged) {
        for (int i = 0; i < scaled.length; i++) {
            scaled[i].xScale = scales[i];
            scaled[i].yScale = scales[i];
            scaled[i].zScale = scales[i];
        }
        for (int t = 0; t < tentacles.length; t++) {
            for (int k = 0; k < tentacles[t].length; k++) {
                float off = phases[t] + 0.8F * k;
                float d = waves[t] * (Mth.sin(clock + off) - Mth.sin(off));
                tentacles[t][k].xRot += d;
                tentacles[t][k].zRot += 0.4F * d;
            }
        }
        if (halo != null) {
            halo.zRot += age * HALO_SPIN;
        }
        head.yRot += Mth.clamp(headYaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD * 0.6F;
        head.xRot += Mth.clamp(headPitch, -30.0F, 30.0F) * Mth.DEG_TO_RAD * 0.4F;
        for (ModelPart p : enragedOnly) {
            p.visible = enraged;
        }
    }
}
