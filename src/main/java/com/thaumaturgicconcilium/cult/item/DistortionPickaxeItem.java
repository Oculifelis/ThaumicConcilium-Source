package com.thaumaturgicconcilium.cult.item;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * NCR's Pickaxe of Warped Distortion: it digs every block at a speed set by the block's hardness rather than by its
 * own, so soft blocks are slow and hard ones are fast. Blocks with no hardness, which break at once by hand, take it two
 * seconds (NCR's could not break them at all; see {@code DistortionPickaxeMixin}). Hardness under 5 mines at 0.1, under 20 at half the hardness, anything harder at 5 + hardness. Each break puffs flux-purple smoke.
 */
public class DistortionPickaxeItem extends PickaxeItem {
    public DistortionPickaxeItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 24, 0.3, 0.3, 0.3, 0.4);
            server.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.3F, 1.6F);
        }
        return super.mineBlock(stack, level, state, pos, miner);
    }

    /** Share of a block with no hardness dug each tick: speed means nothing to one, so this stands in for it. */
    public static final float SOFTEST_PROGRESS = 1.0F / 40.0F;

    @EventBusSubscriber(modid = CultContent.MODID)
    static final class Events {
        private Events() {
        }

        @SubscribeEvent
        static void speed(PlayerEvent.BreakSpeed event) {
            if (!event.getEntity().getMainHandItem().is(CRRegistry.DISTORTION_PICKAXE.get())) {
                return;
            }
            float hardness = event.getPosition().map(p -> event.getState().getDestroySpeed(event.getEntity().level(), p))
                    .orElse(event.getState().getBlock().defaultDestroyTime());
            event.setNewSpeed(hardness < 0.0F ? 0.0F : hardness < 5.0F ? 0.1F : hardness < 20.0F ? hardness / 2.0F : 5.0F + hardness);
        }
    }
}
