package com.thaumaturgicconcilium.cult.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;

/** The Crimson Cult sword: NCR poisons whatever it hits for 6 seconds (Poison II). */
public class CrimsonSwordItem extends SwordItem {
    public CrimsonSwordItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1), attacker);
        return true;
    }
}
