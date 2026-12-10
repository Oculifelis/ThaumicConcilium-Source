package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.cult.CRRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * The six glass vials on the Crimson Alchemist's belt, drawn on anyone wearing the Alchemist's robe. Each vial hangs from
 * its cork and swings a few degrees with the wearer's stride, with a slow idle sway; there is no collision.
 */
public class AlchemistVialsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThaumaturgicConcilium.id("alchemist_vials"), "main");
    private static final ResourceLocation TEXTURE = ThaumaturgicConcilium.id("textures/entity/equipment/humanoid/crimson_alchemist_vials.png");
    /** x, y, z of each vial's belly corner on the body, as laid out with the art. */
    private static final float[][] SPOTS = {
            {-4.4F, 12.6F, -3.6F}, {-1.9F, 13.0F, -3.9F}, {0.9F, 13.0F, -3.9F},
            {3.4F, 12.6F, -3.6F}, {-6.2F, 12.8F, -0.8F}, {4.2F, 12.8F, 0.4F}};
    /** Largest swing from the stride, about 7 degrees, and from the idle sway, about 2. */
    private static final float STRIDE_SWING = 0.12F;
    private static final float IDLE_SWING = 0.035F;

    private final ModelPart body;
    private final ModelPart[] vials = new ModelPart[SPOTS.length];

    public AlchemistVialsLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        this.body = models.bakeLayer(LAYER).getChild("body");
        for (int i = 0; i < vials.length; i++) {
            vials[i] = body.getChild("vial_" + i);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < SPOTS.length; i++) {
            float x = SPOTS[i][0];
            float y = SPOTS[i][1];
            float z = SPOTS[i][2];
            int u = i * 9;
            // pivot at the top of the cork, so the vial hangs from it
            float px = x + 1.0F;
            float py = y - 0.5F;
            float pz = z + 1.0F;
            body.addOrReplaceChild("vial_" + i, CubeListBuilder.create()
                            .texOffs(u, 8).addBox(x - px, y + 1.0F - py, z - pz, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F))
                            .texOffs(u, 0).addBox(x - px, y + 1.0F - py, z - pz, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.25F))
                            .texOffs(u, 6).addBox(x + 0.5F - px, y + 0.2F - py, z + 0.5F - pz, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.1F))
                            .texOffs(u + 4, 6).addBox(x + 0.5F - px, y - 0.5F - py, z + 0.5F - pz, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.15F)),
                    PartPose.offset(px, py, pz));
        }
        return LayerDefinition.create(mesh, 64, 16);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible() || !entity.getItemBySlot(EquipmentSlot.CHEST).is(CRRegistry.CRIMSON_ALCHEMIST_CHESTPLATE.get())) {
            return;
        }
        body.copyFrom(getParentModel().body);
        float stride = Math.min(limbSwingAmount, 1.0F) * STRIDE_SWING;
        for (int i = 0; i < vials.length; i++) {
            float phase = i * 1.3F;
            vials[i].xRot = Mth.cos(limbSwing * 0.6662F + phase) * stride + Mth.sin(ageInTicks * 0.07F + phase) * IDLE_SWING;
            vials[i].zRot = Mth.sin(limbSwing * 0.6662F * 0.5F + phase) * stride * 0.5F + Mth.cos(ageInTicks * 0.05F + phase) * IDLE_SWING;
        }
        body.render(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light,
                LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
    }
}
