package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonShade;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/**
 * The Crimson Shade: see-through and full bright, its cloth cycling through four frames, with an additive pass on top
 * for the eyes, and a spirit-flame tail ({@link VeilFlame}) hung from its body. It shrinks and dims over its last
 * moments before it leaves.
 */
public class CrimsonShadeRenderer extends MobRenderer<CrimsonShade, CrimsonShadeModel> {
    static final int FRAMES = 4;
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[FRAMES];
    private static final ResourceLocation[] CORES = new ResourceLocation[FRAMES];

    static {
        for (int i = 0; i < FRAMES; i++) {
            TEXTURES[i] = ThaumaturgicConcilium.id("textures/entity/crimson_shade_" + i + ".png");
            CORES[i] = ThaumaturgicConcilium.id("textures/entity/crimson_shade_core_" + i + ".png");
        }
    }

    public CrimsonShadeRenderer(EntityRendererProvider.Context context) {
        super(context, new CrimsonShadeModel(context.bakeLayer(CrimsonShadeModel.LAYER)), 0.0F);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, CrimsonShade shade, float limbSwing,
                               float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                if (!shade.isInvisible()) {
                    float fade = fade(shade, partialTick);
                    int c = (int) (255 * fade);
                    getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(CORES[frame(shade)])), 0xF00000,
                            OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, c, c, c));
                    VeilRender.draw(pose, buffers, tail(getParentModel().body(), ageInTicks, fade, groundGap(shade),
                            0.6F + 0.4F * fade, VeilFlame.camera(pose)));
                }
            }
        });
    }

    /** The tail's flame: hung from the body, drifting back, squashing on the ground below. */
    static final VeilFlame.Shape TAIL = new VeilFlame.Shape(7.0F, 22.0F, 6.5F, 0.55F, 1.0F, 0xD0B0FF, 0xFFFFFF);

    /** How far the shade floats above the ground under it (blocks, up to 6). */
    static float groundGap(Entity e) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double y = e.getY();
        for (int i = 0; i < 6; i++) {
            p.set(e.getX(), Math.floor(y) - i, e.getZ());
            VoxelShape shape = e.level().getBlockState(p).getCollisionShape(e.level(), p);
            if (!shape.isEmpty()) {
                return (float) Math.max(0.0, y - (p.getY() + shape.max(Direction.Axis.Y)));
            }
        }
        return 6.0F;
    }

    /** The flame tail in the model space of the posed body. */
    static java.util.List<VeilFlame.Quad> tail(ModelPart body, float age, float fade, float gap, float scale, Vector3f camera) {
        Matrix4f local = new Matrix4f().translate(body.x, body.y, body.z).rotateZYX(body.zRot, body.yRot, body.xRot);
        float room = gap * 16.0F / scale + (24.0F - (body.y + TAIL.y0()));
        return VeilFlame.build(TAIL, local, age, fade, room, camera);
    }

    static int frame(CrimsonShade shade) {
        return Math.floorMod(shade.tickCount / 3, FRAMES);
    }

    /** 1 while it lasts, down to 0.3 over its last 30 ticks. */
    static float fade(CrimsonShade shade, float partialTick) {
        return 0.3F + 0.7F * Math.min(1.0F, Math.max(0.0F, shade.getLife() - partialTick) / 30.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonShade shade) {
        return TEXTURES[frame(shade)];
    }

    @Override
    protected void scale(CrimsonShade shade, PoseStack pose, float partialTick) {
        float s = 0.6F + 0.4F * fade(shade, partialTick);
        pose.scale(s, s, s);
    }

    @Override
    protected int getBlockLightLevel(CrimsonShade shade, BlockPos pos) {
        return 15;
    }
}
