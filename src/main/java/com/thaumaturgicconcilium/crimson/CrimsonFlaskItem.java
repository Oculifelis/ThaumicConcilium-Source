package com.thaumaturgicconcilium.crimson;

import com.fundamentum.thrown.ThrownWeaponItem;
import com.fundamentum.thrown.ThrownWeapons;
import java.util.function.Supplier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A Crimson Flask: a Fundamentum thrown weapon that throws its own {@link CrimsonFlask}, one off the stack per throw. */
public class CrimsonFlaskItem extends ThrownWeaponItem {
    private final Supplier<? extends EntityType<? extends CrimsonFlask>> entity;

    public CrimsonFlaskItem(Properties properties, Supplier<? extends EntityType<? extends CrimsonFlask>> entity) {
        super(properties);
        this.entity = entity;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return ThrownWeapons.throwFrom(level, player, hand, (l, stack) -> new CrimsonFlask(entity.get(), l));
    }
}
