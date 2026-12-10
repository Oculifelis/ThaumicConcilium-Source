package com.thaumaturgicconcilium.crimson.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Hold poses for the Warden and the Hierarch: the raised casting hand, plus the Warden's halo turning behind its head
 * and the Hierarch's six ward orbs circling its waist, each bobbing on its own beat. The hold pose also runs on worn
 * armour models, which have neither part, so each part is looked up first.
 */
final class CourtAnims {
    /** Halo turn, radians per tick. */
    static final float HALO_SPIN = 0.05F;
    /** Orb ring turn, radians per tick. */
    static final float ORB_SPIN = 0.06F;
    /** Orb bob, radians per tick, and its height in model pixels. */
    static final float ORB_BOB = 0.1F;
    static final float ORB_BOB_HEIGHT = 0.5F;
    static final int ORBS = 6;

    private CourtAnims() {
    }

    static void warden(Entity entity, HumanoidModel<?> m) {
        SummonerVestmentLayer.holdPose(entity, m);
        if (m.head.hasChild("halo")) {
            m.head.getChild("halo").zRot = CrimsonHumanoidRenderer.age(m) * HALO_SPIN;
        }
    }

    static void hierarch(Entity entity, HumanoidModel<?> m) {
        SummonerVestmentLayer.holdPose(entity, m);
        ModelPart orbs = CrimsonHumanoidRenderer.rootPart(m, "orbs");
        if (orbs == null) {
            return;
        }
        float age = CrimsonHumanoidRenderer.age(m);
        orbs.yRot = age * ORB_SPIN;
        for (int k = 0; k < ORBS; k++) {
            ModelPart o = orbs.getChild("o" + k);
            o.y = o.getInitialPose().y + Mth.sin(age * ORB_BOB + k) * ORB_BOB_HEIGHT;
        }
    }
}
