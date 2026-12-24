package com.thaumaturgicconcilium.mixin;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.item.DistortionPickaxeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Pickaxe of Warped Distortion digs blocks with no hardness slowly. Digging divides by the hardness, so at zero any
 * speed breaks the block at once and no break speed event can slow it.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class DistortionPickaxeMixin {
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void thaumaturgicconcilium$slowSoftest(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (player.getMainHandItem().is(CRRegistry.DISTORTION_PICKAXE.get())
                && ((BlockBehaviour.BlockStateBase) (Object) this).getDestroySpeed(level, pos) == 0.0F) {
            cir.setReturnValue(DistortionPickaxeItem.SOFTEST_PROGRESS);
        }
    }
}
