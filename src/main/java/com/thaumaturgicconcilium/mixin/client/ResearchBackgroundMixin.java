package com.thaumaturgicconcilium.mixin.client;

import com.leclowndu93150.thaumaturge.client.screen.research.ThaumonomiconBrowserScreen;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The research screen maps every category background onto 256 x 256 GUI units, whatever the texture's real size, so a
 * background repeats every 256 GUI pixels. Backgrounds from this mod's namespace are drawn with a span wider than the
 * whole view at the furthest zoom instead, so the Concilium nebula shows once with no repeat. Other tabs are untouched.
 */
@Mixin(value = ThaumonomiconBrowserScreen.class, remap = false)
public abstract class ResearchBackgroundMixin {
    /** Thaumaturge's MAX_ZOOM: the span is sized for the widest view, so zooming still scales the nebula. */
    private static final float thaumaturgicconcilium$ZOOM_MAX = 2.0f;

    @Inject(method = "blitLegacyBackground", at = @At("HEAD"), cancellable = true)
    private static void thaumaturgicconcilium$wideBackground(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h,
            float u, float v, int size, CallbackInfo ci) {
        if (!ThaumaturgicConcilium.MODID.equals(texture.getNamespace())) {
            return;
        }
        Window window = Minecraft.getInstance().getWindow();
        int viewW = window.getGuiScaledWidth() - 32 + 4;
        int viewH = window.getGuiScaledHeight() - 32 + 4;
        // 10% spare over the widest view, rounded up to 64 so small window changes do not rescale it
        int span = ((int) Math.ceil(Math.max(viewW, viewH) * thaumaturgicconcilium$ZOOM_MAX * 1.1f) + 63) / 64 * 64;
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, w, h, u, v, w, h, span, span);
        ci.cancel();
    }
}
