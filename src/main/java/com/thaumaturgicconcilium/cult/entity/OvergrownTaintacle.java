package com.thaumaturgicconcilium.cult.entity;

import com.leclowndu93150.thaumaturge.content.entity.boss.EntityTaintacleGiant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * NCR's Overgrown Taintacle: a miniboss of Thaumaturge's Tainted Lands. Thaumaturge's giant taintacle (its
 * rage, boss bar and behaviour) with NCR's numbers: 200 health, 16 armour, 9 damage, unmovable, and arrows and other
 * projectiles cannot hurt it (NCR's default immunity threshold of 100%).
 */
public class OvergrownTaintacle extends EntityTaintacleGiant {
    public OvergrownTaintacle(EntityType<? extends OvergrownTaintacle> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityTaintacleGiant.createAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }
}
