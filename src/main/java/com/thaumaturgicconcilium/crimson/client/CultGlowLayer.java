package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** A full-bright glow sheet drawn over a cult biped with the same UVs, like a spider's eyes. */
public final class CultGlowLayer extends RenderLayer<CultRenderState, HumanoidModel<CultRenderState>> {
    private final Function<CultRenderState, @Nullable Identifier> glow;

    public CultGlowLayer(RenderLayerParent<CultRenderState, HumanoidModel<CultRenderState>> parent, Identifier glow) {
        this(parent, s -> glow);
    }

    /** @param glow the sheet for this frame, or null to draw none */
    public CultGlowLayer(RenderLayerParent<CultRenderState, HumanoidModel<CultRenderState>> parent, Function<CultRenderState, @Nullable Identifier> glow) {
        super(parent);
        this.glow = glow;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, CultRenderState state, float yRot, float xRot) {
        Identifier sheet = glow.apply(state);
        if (!state.isInvisible && sheet != null) {
            collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.eyes(sheet), 0xF00000, OverlayTexture.NO_OVERLAY,
                    state.outlineColor, null);
        }
    }
}
