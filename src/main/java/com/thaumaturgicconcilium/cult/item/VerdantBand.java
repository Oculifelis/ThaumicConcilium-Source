package com.thaumaturgicconcilium.cult.item;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.leclowndu93150.thaumaturge.content.equipment.bauble.VerdantCharmItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;

/**
 * The Verdant Heart Band: Thaumaturge's own verdant charm (its kind, charge and cures are the charm's, set by the
 * {@code thaumaturge:verdant_type} component), worn on a ring slot instead of the charm's. Thaumaturge only gives its
 * own items a curio, so the band gets one here that ticks the charm's worn effect.
 */
public final class VerdantBand {
    private VerdantBand() {
    }

    public static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(CuriosCapability.ITEM, (stack, ctx) -> new ICurio() {
            @Override
            public ItemStack getStack() {
                return stack;
            }

            @Override
            public void curioTick(SlotContext slot) {
                ((VerdantCharmItem) stack.getItem()).wornTick(stack, slot.entity());
            }
        }, CRRegistry.VERDANT_BAND.get());
    }
}
