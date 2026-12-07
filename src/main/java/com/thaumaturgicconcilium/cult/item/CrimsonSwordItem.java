package com.thaumaturgicconcilium.cult.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The Crimson Cult sword: NCR poisons whatever it hits for 6 seconds (Poison II). */
public class CrimsonSwordItem extends Item {
    public CrimsonSwordItem(Properties properties) {
        super(properties);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1), attacker);
    }
}
