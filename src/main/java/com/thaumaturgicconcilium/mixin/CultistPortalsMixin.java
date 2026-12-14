package com.thaumaturgicconcilium.mixin;

import com.thaumaturgicconcilium.crimson.TCCrimson;
import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.portal.CultistPortals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Crimson Portals send a Crimson Archer one time in four, as NCR's lesser portals do. */
@Mixin(value = CultistPortals.class, remap = false)
public class CultistPortalsMixin {
    @Inject(method = "rollMinion", at = @At("HEAD"), cancellable = true)
    private static void thaumaturgicconcilium$archer(ServerLevel level, RandomSource random, CallbackInfoReturnable<EntityCultist> cir) {
        if (com.thaumaturgicconcilium.TCConfig.group("crimson") && random.nextFloat() < 0.25F) {
            EntityCultist archer = TCCrimson.CRIMSON_ARCHER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (archer != null) {
                cir.setReturnValue(archer);
            }
        }
    }
}
