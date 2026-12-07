package com.thaumaturgicconcilium.crimson.client;

import java.util.function.BiConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/**
 * A Thaumaturge armour model worn by a crimson biped as one of its own layers: posed as Thaumaturge poses it (tabards
 * and capes swaying with the stride, the arm poses of the render state), then given the mob's hold pose.
 */
final class CultWorn<S extends CultRenderState> extends Model<S> {
    private final HumanoidModel<HumanoidRenderState> inner;
    private final BiConsumer<HumanoidRenderState, HumanoidModel<?>> hold;

    CultWorn(HumanoidModel<HumanoidRenderState> inner, BiConsumer<HumanoidRenderState, HumanoidModel<?>> hold) {
        super(inner.root(), inner.renderType());
        this.inner = inner;
        this.hold = hold;
    }

    @Override
    public void setupAnim(S state) {
        inner.setupAnim(state);
        hold.accept(state, inner);
    }
}
