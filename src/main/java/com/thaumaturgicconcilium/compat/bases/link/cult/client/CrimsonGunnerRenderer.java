package com.thaumaturgicconcilium.compat.bases.link.cult.client;

import com.thaumaturgicbases.client.RevolverPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.thaumaturgicconcilium.compat.bases.link.cult.CrimsonGunner;
import com.thaumaturgicbases.revolver.TBRevolver;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A crimson cultist with a gun: the cultist's body under its own outfit, and the line the gun draws while it aims. */
public final class CrimsonGunnerRenderer extends HumanoidMobRenderer<CrimsonGunner, HumanoidModel<CrimsonGunner>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/entity/cultist.png");
    private static final double LINE_WIDTH = 0.012;
    private static final double CULL_RANGE = 32.0;

    public CrimsonGunnerRenderer(EntityRendererProvider.Context context, CrimsonGunnerOutfit.Look look) {
        super(context, new HumanoidModel<>(context.bakeLayer(CrimsonGunnerOutfit.BODY)), 0.5F);
        addLayer(new CrimsonGunnerOutfit(this, context.getModelSet(), look));
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonGunner mob) {
        return TEXTURE;
    }

    private static HumanoidModel.ArmPose armPose(CrimsonGunner mob, HumanoidArm arm) {
        boolean main = arm == mob.getMainArm();
        if (main && mob.aim() != CrimsonGunner.AIM_NONE && mob.aim() != CrimsonGunner.AIM_SHUT) {
            return mob.getMainHandItem().is(TBRevolver.MUSKET.get()) ? RevolverPose.musketPose() : RevolverPose.pose();
        }
        return mob.getItemInHand(main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
    }

    /** What the gunner shows: its aim, or none once its target is gone. */
    static int aim(CrimsonGunner mob) {
        return mob.aimTarget() == null && mob.aim() != CrimsonGunner.AIM_SHUT ? CrimsonGunner.AIM_NONE : mob.aim();
    }

    @Override
    public boolean shouldRender(CrimsonGunner mob, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(mob, frustum, x, y, z)
                || mob.aim() != CrimsonGunner.AIM_NONE && frustum.isVisible(mob.getBoundingBoxForCulling().inflate(CULL_RANGE));
    }

    @Override
    public void render(CrimsonGunner mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model.rightArmPose = armPose(mob, HumanoidArm.RIGHT);
        model.leftArmPose = armPose(mob, HumanoidArm.LEFT);
        super.render(mob, yaw, partial, pose, buffers, light);
        int aim = aim(mob);
        LivingEntity target = mob.aimTarget();
        if (aim != CrimsonGunner.AIM_SHOT && aim != CrimsonGunner.AIM_EXECUTE || target == null || mob.isInvisible()) return;
        Vec3 mark = CrimsonGunner.mark(target, partial);
        Vec3 feet = mob.getPosition(partial);
        Vec3 from = mob.muzzle(mark, partial).subtract(feet);
        Vec3 to = mark.subtract(feet);
        Vec3 along = to.subtract(from).normalize();
        Vec3 a = along.cross(Math.abs(along.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(LINE_WIDTH);
        Vec3 b = along.cross(a).normalize().scale(LINE_WIDTH);
        boolean gold = aim == CrimsonGunner.AIM_EXECUTE;
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        strip(pose.last(), buffer, from, to, a, gold);
        strip(pose.last(), buffer, from, to, b, gold);
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, Vec3 side, boolean gold) {
        Vec3[] quad = {from.subtract(side), from.add(side), to.add(side), to.subtract(side)};
        for (int i = 0; i < 4; i++) vertex(pose, buffer, quad[i], gold);
        for (int i = 3; i >= 0; i--) vertex(pose, buffer, quad[i], gold);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, boolean gold) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(255, gold ? 200 : 30, gold ? 70 : 24, 170);
    }
}
