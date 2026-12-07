package com.thaumaturgicconcilium.cult.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * NCR's Axe of Execution: every hit sets the target alight for 10 seconds, 5 more per level of Fire Aspect, and a
 * block it fells goes up in smoke and flame. It is made carrying Beheading II (in its infusion recipe's result).
 */
public class ExecutionAxeItem extends AxeItem {
    public ExecutionAxeItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        int fireAspect = attacker.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .get(Enchantments.FIRE_ASPECT).map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
        target.igniteForSeconds(10 + 5 * fireAspect);
        return true;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (miner instanceof Player player && level instanceof ServerLevel server && player.hasCorrectToolForDrops(state)) {
            double x = pos.getX() + 0.5D, y = pos.getY() + 0.5D, z = pos.getZ() + 0.5D;
            server.sendParticles(ParticleTypes.SMOKE, x, y, z, 16, 0.3D, 0.3D, 0.3D, 0.0D);
            server.sendParticles(ParticleTypes.FLAME, x, y, z, 16, 0.3D, 0.3D, 0.3D, 0.0D);
            level.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return super.mineBlock(stack, level, state, pos, miner);
    }
}
