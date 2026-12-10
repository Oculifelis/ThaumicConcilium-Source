package com.thaumaturgicconcilium.crimson;

import com.fundamentum.thrown.ThrownWeaponItem;
import com.fundamentum.thrown.ThrownWeapons;
import java.util.function.Supplier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A Crimson Flask: a Fundamentum thrown weapon that throws its own {@link CrimsonFlask}, one off the stack per throw. */
public class CrimsonFlaskItem extends ThrownWeaponItem {
    private final Supplier<? extends EntityType<? extends CrimsonFlask>> entity;

    public CrimsonFlaskItem(Properties properties, Supplier<? extends EntityType<? extends CrimsonFlask>> entity) {
        super(properties);
        this.entity = entity;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        InteractionResult result = ThrownWeapons.throwFrom(level, player, hand, (l, stack) -> new CrimsonFlask(entity.get(), l));
        return new InteractionResultHolder<>(result, held);
    }
}
