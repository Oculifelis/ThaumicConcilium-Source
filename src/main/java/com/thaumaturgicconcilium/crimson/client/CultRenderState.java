package com.thaumaturgicconcilium.crimson.client;

import com.thaumaturgicconcilium.crimson.CrimsonBulwark;
import com.thaumaturgicconcilium.crimson.CrimsonHighPriest;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/**
 * What the crimson vestment layers need to know about a mob this frame (1.21.1 has no render states, so it is read
 * from the entity when drawn): whether a High Priest is chanting or the Bulwark casting, how far the Bulwark's cast has
 * risen (0 to 1), how much of its hand flame is left as it pours out, ticks since the cast landed (-1 for none) and
 * where each empowered member is, in the model pixels of its render layer (x, y, z per member).
 */
public class CultRenderState {
    public LivingEntity entity;
    public float partialTick;
    public float ageInTicks;
    public HumanoidArm mainArm = HumanoidArm.RIGHT;
    public double x;
    public double y;
    public double z;
    public float bodyRot;
    public float scale = 1.0F;
    public boolean chanting;
    public float castProgress;
    public float flameLeft = 1.0F;
    public float trailAge = -1.0F;
    public float[] trailPoints = new float[0];
    public int[] trailSeeds = new int[0];

    /** The partial tick of the frame being drawn. */
    public static float partialTick() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
    }

    public static CultRenderState of(LivingEntity e) {
        return of(e, partialTick());
    }

    public static CultRenderState of(LivingEntity e, float partialTick) {
        CultRenderState s = new CultRenderState();
        s.entity = e;
        s.partialTick = partialTick;
        s.ageInTicks = e.tickCount + partialTick;
        s.mainArm = e.getMainArm();
        s.x = Mth.lerp(partialTick, e.xo, e.getX());
        s.y = Mth.lerp(partialTick, e.yo, e.getY());
        s.z = Mth.lerp(partialTick, e.zo, e.getZ());
        s.bodyRot = Mth.rotLerp(partialTick, e.yBodyRotO, e.yBodyRot);
        s.scale = e.getScale();
        if (e instanceof CrimsonHighPriest p) {
            s.chanting = p.isChanting();
        } else if (e instanceof CrimsonBulwark b) {
            s.chanting = b.isCasting();
            s.castProgress = b.isCasting() ? Math.min(1.0F, (b.castAge() + 1.0F) / KnightVestmentLayer.CAST_RISE) : 0.0F;
            KnightVestmentLayer.extractTrail(b, s);
        }
        return s;
    }
}
