package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonShade;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The Crimson Shade: see-through and full bright, its cloth cycling through four frames, with an additive pass on top
 * for the eyes, and a spirit-flame tail ({@link VeilFlame}) hung from its body. It shrinks and thins out over its last
 * moments before it leaves.
 */
public class CrimsonShadeRenderer extends MobRenderer<CrimsonShade, CrimsonShadeRenderState, CrimsonShadeModel> {
    static final int FRAMES = 4;
    private static final Identifier[] TEXTURES = new Identifier[FRAMES];
    private static final Identifier[] CORES = new Identifier[FRAMES];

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
            public void submit(PoseStack pose, SubmitNodeCollector collector, int light, CrimsonShadeRenderState state, float yRot, float xRot) {
                if (!state.isInvisible) {
                    collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.eyes(CORES[frame(state)]), 0xF00000,
                            OverlayTexture.NO_OVERLAY, state.outlineColor, null);
                    CrimsonShadeModel model = getParentModel();
                    model.setupAnim(state);
                    VeilRender.submit(pose, collector, tail(model.body(), state.ageInTicks, state.fade, state.groundGap,
                            0.6F + 0.4F * state.fade, VeilFlame.camera(pose)));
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

    static int frame(CrimsonShadeRenderState state) {
        return Math.floorMod((int) (state.ageInTicks / 3.0F), FRAMES);
    }

    @Override
    public CrimsonShadeRenderState createRenderState() {
        return new CrimsonShadeRenderState();
    }

    @Override
    public void extractRenderState(CrimsonShade shade, CrimsonShadeRenderState state, float partialTick) {
        super.extractRenderState(shade, state, partialTick);
        state.fade = 0.3F + 0.7F * Math.min(1.0F, Math.max(0.0F, shade.getLife() - partialTick) / 30.0F);
        state.groundGap = groundGap(shade);
    }

    @Override
    public Identifier getTextureLocation(CrimsonShadeRenderState state) {
        return TEXTURES[frame(state)];
    }

    @Override
    protected void scale(CrimsonShadeRenderState state, PoseStack pose) {
        float s = 0.6F + 0.4F * state.fade;
        pose.scale(s, s, s);
    }

    @Override
    protected int getModelTint(CrimsonShadeRenderState state) {
        return ARGB.white(state.fade);
    }

    @Override
    protected int getBlockLightLevel(CrimsonShade shade, BlockPos pos) {
        return 15;
    }
}
