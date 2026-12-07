package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The Crimson Top Hat: reveals like Goggles of Revealing, 4 runic shielding, 2% vis discount, 4 warp. */
public class CrimsonTopHatItem extends ArmorItem implements IVisDiscountGear {
    public static final int RUNIC_CHARGE = 4;
    public static final int WARP = 4;
    public static final int VIS_DISCOUNT = 2;

    public CrimsonTopHatItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return VIS_DISCOUNT;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.thaumaturgicconcilium.vis_discount", VIS_DISCOUNT).withStyle(ChatFormatting.DARK_PURPLE));
    }
}
