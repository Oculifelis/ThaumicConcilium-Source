package com.thaumaturgicconcilium.mixin.compat;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultistCleric;
import com.leclowndu93150.thaumaturge.content.entity.EntityCultistKnight;
import com.leclowndu93150.thaumaturge.content.entity.portal.CultistPortals;
import com.thaumaturgicconcilium.compat.bases.link.cult.BasesCult;
import com.thaumaturgicconcilium.compat.bases.link.cult.CrimsonDuelist;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** With Thaumic Bases: one in twelve of the knights and clerics a crimson portal sends is a Crimson Duelist, never two at once. */
@Mixin(CultistPortals.class)
public abstract class BasesDuelistPortalMixin {
    @Unique
    private static final int THAUMATURGICCONCILIUM$ODDS = 12;
    @Unique
    private static final double THAUMATURGICCONCILIUM$RANGE = 32.0;

    @ModifyVariable(method = "summon", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static Mob thaumaturgicconcilium$duelist(Mob arrival, Mob portal, ServerLevel level, Mob sent) {
        if (!(arrival instanceof EntityCultistKnight || arrival instanceof EntityCultistCleric)
                || portal.getRandom().nextInt(THAUMATURGICCONCILIUM$ODDS) != 0
                || !level.getEntitiesOfClass(CrimsonDuelist.class, portal.getBoundingBox().inflate(THAUMATURGICCONCILIUM$RANGE)).isEmpty()) {
            return arrival;
        }
        CrimsonDuelist duelist = BasesCult.CRIMSON_DUELIST.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (duelist == null) return arrival;
        // A greater portal keeps its cultists home; the duelist stays with them.
        if (arrival.hasHome()) duelist.setHomeTo(arrival.getHomePosition(), arrival.getHomeRadius());
        return duelist;
    }
}
