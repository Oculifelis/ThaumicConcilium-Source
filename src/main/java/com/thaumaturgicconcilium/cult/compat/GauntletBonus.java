package com.thaumaturgicconcilium.cult.compat;

import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.spell.casting.CasterHands;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgicconcilium.cult.CultContent;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Caster's Gauntlet compat (optional). While a caster in the {@code thaumaturgicconcilium:gauntlet_casters} item tag casts,
 * spells using one of this mod's parts get the bonus set for that part in
 * {@code data/<ns>/data_maps/thaumaturge/spell_part/gauntlet_bonus.json}. With several such parts in one spell the best
 * power and the best vis cost apply, once. The listener is only added when Caster's Gauntlet is installed, and no class of
 * that mod is referenced: the gauntlet is found through the item tag.
 */
public final class GauntletBonus {
    public static final String MOD = "casters_gauntlet";
    public static final TagKey<Item> CASTERS = TagKey.create(Registries.ITEM, CultContent.id("gauntlet_casters"));

    public record Bonus(float power, float visCost) {
        public static final Codec<Bonus> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0.0F, 10.0F).optionalFieldOf("power", 1.0F).forGetter(Bonus::power),
                Codec.floatRange(0.0F, 10.0F).optionalFieldOf("vis_cost", 1.0F).forGetter(Bonus::visCost))
                .apply(i, Bonus::new));
    }

    public static final DataMapType<SpellPart, Bonus> BONUS = DataMapType
            .builder(CultContent.id("gauntlet_bonus"), SpellPart.REGISTRY_KEY, Bonus.CODEC)
            .build();

    private GauntletBonus() {
    }

    public static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(BONUS);
    }

    public static void init() {
        if (ModList.get().isLoaded(MOD) && com.thaumaturgicconcilium.TCConfig.group("castersgauntlet")) {
            NeoForge.EVENT_BUS.addListener(GauntletBonus::onCast);
        }
    }

    private static void onCast(SpellCastEvent.Pre event) {
        if (event.caster() == null) {
            return;
        }
        ItemStack held = CasterHands.held(event.caster());
        if (held.isEmpty() || !held.is(CASTERS)) {
            return;
        }
        Registry<SpellPart> parts = event.caster().level().registryAccess().registryOrThrow(SpellPart.REGISTRY_KEY);
        float[] best = {1.0F, 1.0F};
        boolean[] found = {false};
        event.spell().root().forEach((SpellNode node) -> parts.getHolder(node.part())
                .map(h -> h.getData(BONUS)).ifPresent(b -> {
                    found[0] = true;
                    best[0] = Math.max(best[0], b.power());
                    best[1] = Math.min(best[1], b.visCost());
                }));
        if (found[0]) {
            event.setPower(event.power() * best[0]);
            event.setVisCost(event.visCost() * best[1]);
        }
    }
}
