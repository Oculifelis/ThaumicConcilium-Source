package com.thaumaturgicconcilium.cult.item;

import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/** NCR's Ancient Crimson, Crimson Paladin and Crimson Ranger pieces: 4% vis discount and 1 warp each, as NCR. */
public class CultArmorItem extends ArmorItem implements IVisDiscountGear, IWarpingGear {
    public CultArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return 4;
    }

    @Override
    public int warp(ItemStack stack, LivingEntity wearer) {
        return 1;
    }
}
