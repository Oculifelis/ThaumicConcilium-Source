package com.thaumaturgicconcilium.mixin.compat;

import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import com.thaumaturgicconcilium.cult.CultContent;
import com.thaumaturgicconcilium.cult.compat.GauntletCaps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Caster's Gauntlet tints the trim only for its own metals; with the crimson cap fitted the trim turns crimson. */
@Mixin(targets = "com.bocha.castersgauntlet.client.ClientItemModelRegistration", remap = false)
public abstract class GauntletColorMixin {
    @Inject(method = "tint", at = @At("RETURN"), cancellable = true)
    private static void thaumaturgicconcilium$crimson(ItemStack stack, int index, CallbackInfoReturnable<Integer> cir) {
        if (index != 1 && index != 2) {
            return;
        }
        WandParts parts = WandVisHelper.getParts(stack);
        if (parts == null || parts.cap() == null) {
            return;
        }
        ResourceLocation key = TTWandParts.caps().getKey(parts.cap());
        if (key != null && key.getNamespace().equals(CultContent.MODID) && key.getPath().equals(GauntletCaps.CAP_PATH)) {
            cir.setReturnValue(GauntletCaps.CRIMSON);
        }
    }
}
