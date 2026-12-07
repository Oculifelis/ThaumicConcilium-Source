package com.thaumaturgicconcilium.compat.bases.link.cult.client;

import com.thaumaturgicbases.client.RevolverPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.thaumaturgicconcilium.compat.bases.link.cult.CrimsonGunner;
import com.thaumaturgicbases.revolver.TBRevolver;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A crimson cultist with a gun: the cultist's body under its own outfit, and the line the gun draws while it aims. */
public final class CrimsonGunnerRenderer
        extends HumanoidMobRenderer<CrimsonGunner, CrimsonGunnerRenderer.State, HumanoidModel<CrimsonGunnerRenderer.State>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("thaumaturge", "textures/entity/cultist.png");
    private static final double LINE_WIDTH = 0.012;
    private static final double CULL_RANGE = 32.0;

    public static final class State extends HumanoidRenderState {
        int aim;
        Vec3 from = Vec3.ZERO;
        Vec3 to = Vec3.ZERO;
    }

    public CrimsonGunnerRenderer(EntityRendererProvider.Context context, CrimsonGunnerOutfit.Look look) {
        super(context, new HumanoidModel<>(context.bakeLayer(CrimsonGunnerOutfit.BODY)), 0.5F);
        addLayer(new CrimsonGunnerOutfit(this, context.getModelSet(), look));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }

    @Override
    protected HumanoidModel.ArmPose getArmPose(CrimsonGunner mob, HumanoidArm arm) {
        if (arm == mob.getMainArm() && mob.aim() != CrimsonGunner.AIM_NONE && mob.aim() != CrimsonGunner.AIM_SHUT) {
            return mob.getMainHandItem().is(TBRevolver.MUSKET.get()) ? RevolverPose.musketPose() : RevolverPose.pose();
        }
        return super.getArmPose(mob, arm);
    }

    @Override
    public void extractRenderState(CrimsonGunner mob, State state, float partial) {
        super.extractRenderState(mob, state, partial);
        LivingEntity target = mob.aimTarget();
        state.aim = target == null && mob.aim() != CrimsonGunner.AIM_SHUT ? CrimsonGunner.AIM_NONE : mob.aim();
        if (target == null) return;
        Vec3 mark = CrimsonGunner.mark(target, partial);
        Vec3 feet = mob.getPosition(partial);
        state.from = mob.muzzle(mark, partial).subtract(feet);
        state.to = mark.subtract(feet);
    }

    @Override
    protected AABB getBoundingBoxForCulling(CrimsonGunner mob) {
        AABB box = super.getBoundingBoxForCulling(mob);
        return mob.aim() == CrimsonGunner.AIM_NONE ? box : box.inflate(CULL_RANGE);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, pose, collector, camera);
        if (state.aim != CrimsonGunner.AIM_SHOT && state.aim != CrimsonGunner.AIM_EXECUTE || state.isInvisible) return;
        Vec3 from = state.from;
        Vec3 to = state.to;
        Vec3 along = to.subtract(from).normalize();
        Vec3 a = along.cross(Math.abs(along.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(LINE_WIDTH);
        Vec3 b = along.cross(a).normalize().scale(LINE_WIDTH);
        boolean gold = state.aim == CrimsonGunner.AIM_EXECUTE;
        collector.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> {
            strip(p, buffer, from, to, a, gold);
            strip(p, buffer, from, to, b, gold);
        });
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
