package com.thaumaturgicconcilium.crimson.client;

import java.util.function.BiConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;

/**
 * A Thaumaturge armour model worn by a crimson biped as one of its own layers: posed as Thaumaturge poses it (tabards
 * and capes swaying with the stride, the arm poses of the parent model), then given the mob's hold pose.
 */
final class CultWorn {
    final HumanoidModel<LivingEntity> model;
    private final BiConsumer<CultRenderState, HumanoidModel<?>> hold;

    CultWorn(HumanoidModel<LivingEntity> model, BiConsumer<CultRenderState, HumanoidModel<?>> hold) {
        this.model = model;
        this.hold = hold;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    void pose(HumanoidModel<?> parent, CultRenderState state, float limbSwing, float limbSwingAmount, float netHeadYaw, float headPitch) {
        ((HumanoidModel) parent).copyPropertiesTo(model);
        model.prepareMobModel(state.entity, limbSwing, limbSwingAmount, state.partialTick);
        model.setupAnim(state.entity, limbSwing, limbSwingAmount, state.ageInTicks, netHeadYaw, headPitch);
        hold.accept(state, model);
    }
}
