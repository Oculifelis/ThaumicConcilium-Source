package com.thaumaturgicconcilium.crimson.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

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

    static void warden(HumanoidRenderState state, HumanoidModel<?> m) {
        SummonerVestmentLayer.holdPose(state, m);
        if (m.head.hasChild("halo")) {
            m.head.getChild("halo").zRot = state.ageInTicks * HALO_SPIN;
        }
    }

    static void hierarch(HumanoidRenderState state, HumanoidModel<?> m) {
        SummonerVestmentLayer.holdPose(state, m);
        ModelPart root = m.root();
        if (!root.hasChild("orbs")) {
            return;
        }
        ModelPart orbs = root.getChild("orbs");
        orbs.yRot = state.ageInTicks * ORB_SPIN;
        for (int k = 0; k < ORBS; k++) {
            ModelPart o = orbs.getChild("o" + k);
            o.y = o.getInitialPose().y() + Mth.sin(state.ageInTicks * ORB_BOB + k) * ORB_BOB_HEIGHT;
        }
    }
}
