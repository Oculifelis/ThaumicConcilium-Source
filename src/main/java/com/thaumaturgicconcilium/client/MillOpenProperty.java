package com.thaumaturgicconcilium.client;

import com.mojang.serialization.MapCodec;
import com.thaumaturgicconcilium.TCRegistry;
import com.thaumaturgicconcilium.item.MillCharge;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Item model condition {@code thaumaturgicconcilium:mill_open}: the Shard Mill's hopper lid is open (grinding). */
public record MillOpenProperty() implements ConditionalItemModelProperty {
    public static final MapCodec<MillOpenProperty> MAP_CODEC = MapCodec.unit(new MillOpenProperty());

    @Override
    public boolean get(ItemStack stack, ClientLevel level, LivingEntity owner, int seed, ItemDisplayContext context) {
        MillCharge charge = stack.get(TCRegistry.MILL_CHARGE.get());
        return charge != null && charge.open();
    }

    @Override
    public MapCodec<MillOpenProperty> type() {
        return MAP_CODEC;
    }
}
