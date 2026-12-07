package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Two glowing points in the dark of a hood (the Hexer): a flat 5x1 strip just inside the hood's rim that follows the
 * head, drawn full-bright like a spider's or an enderman's eyes.
 */
public class HoodEyesLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("hood_eyes"), "main");

    private final ModelPart head;
    private final RenderType type;

    public HoodEyesLayer(RenderLayerParent<T, M> parent, EntityModelSet models, ResourceLocation texture) {
        super(parent);
        this.head = models.bakeLayer(LAYER).getChild("head");
        this.type = RenderType.eyes(texture);
    }

    /** 16x16 sheet: the strip's front face is u 0-4, v 0. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -4.5F, -4.55F, 5.0F, 1.0F, 0.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        head.copyFrom(getParentModel().head);
        head.render(pose, buffers.getBuffer(type), 0xF00000, OverlayTexture.NO_OVERLAY);
    }
}
