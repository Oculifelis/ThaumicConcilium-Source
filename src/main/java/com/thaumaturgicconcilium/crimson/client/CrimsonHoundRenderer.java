package com.thaumaturgicconcilium.crimson.client;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonHound;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** The Crimson Hound: its own lean model and sheet, with glowing red eyes. */
public class CrimsonHoundRenderer extends MobRenderer<CrimsonHound, LivingEntityRenderState, CrimsonHoundModel> {
    private static final Identifier TEXTURE = ThaumaturgicConcilium.id("textures/entity/crimson_hound.png");
    private static final RenderType EYES = RenderTypes.eyes(ThaumaturgicConcilium.id("textures/entity/crimson_hound_eyes.png"));

    public CrimsonHoundRenderer(EntityRendererProvider.Context context) {
        super(context, new CrimsonHoundModel(context.bakeLayer(CrimsonHoundModel.LAYER)), 0.45F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
