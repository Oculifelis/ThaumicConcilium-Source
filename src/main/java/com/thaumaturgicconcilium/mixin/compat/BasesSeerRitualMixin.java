package com.thaumaturgicconcilium.mixin.compat;

import com.leclowndu93150.thaumaturge.api.labyrinth.SiteContext;
import com.leclowndu93150.thaumaturge.content.eldritch.site.behavior.CultRitualBehavior;
import com.thaumaturgicconcilium.compat.bases.link.cult.BasesCult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With Thaumic Bases: a Crimson Seer watches over each ritual the cult starts at an obelisk. */
@Mixin(CultRitualBehavior.class)
public abstract class BasesSeerRitualMixin {
    @Unique
    private static final int THAUMATURGICCONCILIUM$NEAR = 16;
    @Unique
    private static final int THAUMATURGICCONCILIUM$FAR = 24;

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lcom/leclowndu93150/thaumaturge/api/labyrinth/SiteContext;activate(I)V"))
    private void thaumaturgicconcilium$seer(SiteContext context, CallbackInfo ci) {
        context.spawnMember(BasesCult.CRIMSON_SEER.get(), THAUMATURGICCONCILIUM$NEAR, THAUMATURGICCONCILIUM$FAR)
                .ifPresent(seer -> seer.restrictTo(seer.getRestrictCenter(), THAUMATURGICCONCILIUM$FAR));
    }
}
