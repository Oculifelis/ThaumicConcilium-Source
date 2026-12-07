package com.thaumaturgicconcilium.crimson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * The worn-armour layer with a per-mob reskin: each armour texture {@code <ns>:textures/models/armor/<file>.png} is
 * swapped for {@code thaumaturgicconcilium:textures/models/armor/<skin>/<file>.png} when a resource pack (or this jar)
 * has one, so the Ritualist's robe reads bone and the Hexer's black while the gear, its models and stats stay the cult's.
 * Otherwise the same as the vanilla armour layer (item models, per-layer tint, glint); trims are not drawn.
 */
public class CultArmorLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final Map<ResourceLocation, ResourceLocation> SWAPS = new ConcurrentHashMap<>();
    private static final EquipmentSlot[] ORDER = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD};

    private final HumanoidModel<T> inner;
    private final HumanoidModel<T> outer;
    private final String skin;

    public CultArmorLayer(RenderLayerParent<T, M> parent, HumanoidModel<T> inner, HumanoidModel<T> outer, String skin) {
        super(parent);
        this.inner = inner;
        this.outer = outer;
        this.skin = skin;
    }

    /** Forgets which reskins exist (on a resource reload). */
    public static void clearCache() {
        SWAPS.clear();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        for (EquipmentSlot slot : ORDER) {
            renderPiece(pose, buffers, light, entity, slot, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
        }
    }

    private void renderPiece(PoseStack pose, MultiBufferSource buffers, int light, T entity, EquipmentSlot slot, float limbSwing,
                             float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack stack = entity.getItemBySlot(slot);
        if (!(stack.getItem() instanceof ArmorItem armour) || armour.getEquipmentSlot() != slot) {
            return;
        }
        boolean innerModel = slot == EquipmentSlot.LEGS;
        HumanoidModel<T> base = innerModel ? inner : outer;
        getParentModel().copyPropertiesTo(base);
        base.setAllVisible(false);
        switch (slot) {
            case HEAD -> {
                base.head.visible = true;
                base.hat.visible = true;
            }
            case CHEST -> {
                base.body.visible = true;
                base.rightArm.visible = true;
                base.leftArm.visible = true;
            }
            case LEGS -> {
                base.body.visible = true;
                base.rightLeg.visible = true;
                base.leftLeg.visible = true;
            }
            default -> {
                base.rightLeg.visible = true;
                base.leftLeg.visible = true;
            }
        }
        Model model = ClientHooks.getArmorModel(entity, stack, slot, base);
        IClientItemExtensions extensions = IClientItemExtensions.of(stack);
        extensions.setupModelAnimations(entity, stack, slot, model, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
        int fallback = extensions.getDefaultDyeColor(stack);
        ArmorMaterial material = armour.getMaterial().value();
        for (int i = 0; i < material.layers().size(); i++) {
            ArmorMaterial.Layer layer = material.layers().get(i);
            int colour = extensions.getArmorLayerTintColor(stack, entity, layer, i, fallback);
            if (colour != 0) {
                ResourceLocation texture = reskin(ClientHooks.getArmorTexture(entity, stack, layer, innerModel, slot));
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, colour);
            }
        }
        if (stack.hasFoil()) {
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorEntityGlint()), light, OverlayTexture.NO_OVERLAY);
        }
    }

    private ResourceLocation reskin(ResourceLocation texture) {
        String path = texture.getPath();
        if (!path.startsWith("textures/models/armor/")) {
            return texture;
        }
        ResourceLocation swap = ThaumaturgicConcilium.id("textures/models/armor/" + skin + "/" + path.substring("textures/models/armor/".length()));
        return SWAPS.computeIfAbsent(swap, s -> Minecraft.getInstance().getResourceManager().getResource(s).isPresent() ? s : texture);
    }
}
