package com.thaumaturgicconcilium.compat.horizons.link;

import com.thaumaturgicconcilium.compat.golem.AssistantCapture;
import dev.movingcastle.thaumichorizons.entity.LostSoul;
import dev.movingcastle.thaumichorizons.jar.Jars;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Thaumic Horizons link (TC4 Concilium {@code HorizonsIntegration}): the Stasis Jar capture the Assistant seal uses. The
 * four creature infusions of the vat (Brain Littering, Golem Bydlo, Red-Powered Mind, Doped Squid) are datapack recipes
 * under {@code data/thaumaturgicconcilium/recipe/creature_infusion}, each loaded only with the mods it needs; essentia
 * amounts are TC4's divided by 4. TC4 also kept the Nether Explorer, Sloppy Alchemist, Withered Botanist and Protolimb
 * out of the vat; those that exist here are in Horizons' {@code creature_infusion_banned} entity tag.
 */
public final class HorizonsLink {
    private HorizonsLink() {
    }

    public static void register() {
        AssistantCapture.setCapturer(HorizonsLink::jar);
    }

    /** A filled Stasis Jar holding the creature, written the way Horizons' own jarring writes it. Lost souls and players are left alone. */
    private static ItemStack jar(LivingEntity target) {
        if (target instanceof Player || target instanceof LostSoul) {
            return ItemStack.EMPTY;
        }
        return Jars.jarStack(Jars.write(target));
    }
}
