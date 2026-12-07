package com.thaumaturgicconcilium.mixin.client;

import com.leclowndu93150.thaumaturge.client.screen.research.ThaumonomiconBrowserScreen;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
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
    /** Thaumaturge's ZOOM_MAX: the span is sized for the widest view, so zooming still scales the nebula. */
    private static final float thaumaturgicconcilium$ZOOM_MAX = 2.0f;

    @Shadow
    private float zoom;

    @Inject(method = "drawParallax", at = @At("HEAD"), cancellable = true)
    private void thaumaturgicconcilium$wideBackground(GuiGraphicsExtractor graphics, Identifier texture, double u, double v,
            CallbackInfo ci) {
        if (!ThaumaturgicConcilium.MODID.equals(texture.getNamespace())) {
            return;
        }
        Screen screen = (Screen) (Object) this;
        int viewW = screen.width - 32 + 4;
        int viewH = screen.height - 32 + 4;
        int w = (int) (viewW * zoom);
        int h = (int) (viewH * zoom);
        // 10% spare over the widest view, rounded up to 64 so small window changes do not rescale it
        int span = ((int) Math.ceil(Math.max(viewW, viewH) * thaumaturgicconcilium$ZOOM_MAX * 1.1f) + 63) / 64 * 64;
        int offset = (int) (14 * zoom);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, offset, offset, (float) u, (float) v, w, h, w, h, span, span);
        ci.cancel();
    }
}
