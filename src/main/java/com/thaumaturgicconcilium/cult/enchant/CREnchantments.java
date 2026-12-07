package com.thaumaturgicconcilium.cult.enchant;

import com.thaumaturgicconcilium.cult.CultContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * NCR's three infusion enchantments, here datapack enchantments put on by infusion
 * ({@link com.thaumaturgicconcilium.cult.infusion.InfusionEnchantingRecipe}). Vis Attunement is wholly data: its enchantment
 * adds to Thaumaturge's {@code vis_discount} attribute. Beheading and Chameleon have their code here and in
 * {@link Chameleon}.
 */
@EventBusSubscriber(modid = CultContent.MODID)
public final class CREnchantments {
    public static final ResourceKey<Enchantment> BEHEADING = key("beheading");
    public static final ResourceKey<Enchantment> CHAMELEON = key("chameleon");
    public static final ResourceKey<Enchantment> VIS_ATTUNEMENT = key("vis_attunement");
    /** Enchantments a Chameleon swap leaves in place (NCR's infusion enchantments sat apart from the swapped sets). */
    public static final TagKey<Enchantment> CHAMELEON_KEPT = TagKey.create(Registries.ENCHANTMENT, CultContent.id("chameleon_kept"));

    /** What Beheading takes off an entity type: an item and how many at most (NCR's head drop list, as a data map). */
    public record HeadDrop(Item item, int max) {
        public static final Codec<HeadDrop> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(HeadDrop::item),
                Codec.intRange(1, 64).optionalFieldOf("max", 1).forGetter(HeadDrop::max))
                .apply(i, HeadDrop::new));
    }

    /** {@code data/<ns>/data_maps/entity_type/beheading_heads.json}. A player always drops their own head. */
    public static final DataMapType<net.minecraft.world.entity.EntityType<?>, HeadDrop> HEADS = DataMapType
            .builder(CultContent.id("beheading_heads"), Registries.ENTITY_TYPE, HeadDrop.CODEC)
            .synced(HeadDrop.CODEC, false)
            .build();

    private CREnchantments() {
    }

    private static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, CultContent.id(name));
    }

    public static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(HEADS);
    }

    public static int level(Level level, ResourceKey<Enchantment> key, ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
    }

    public static Holder<Enchantment> holder(Level level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    /** Beheading: a level in ten chance per level that the victim drops its head (NCR: level > rand(10)). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void beheading(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity killer)) {
            return;
        }
        int lvl = level(level, BEHEADING, killer.getMainHandItem());
        if (lvl <= 0 || lvl <= level.getRandom().nextInt(10)) {
            return;
        }
        ItemStack head;
        if (victim instanceof Player player) {
            head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        } else {
            HeadDrop drop = victim.getType().builtInRegistryHolder().getData(HEADS);
            if (drop == null) {
                return;
            }
            head = new ItemStack(drop.item(), 1 + level.getRandom().nextInt(drop.max()));
            // NCR leaves it at one head if the mob already dropped its own (a charged creeper's blast, say)
            if (event.getDrops().stream().anyMatch(e -> e.getItem().is(drop.item()))) {
                return;
            }
        }
        ItemEntity entity = new ItemEntity(level, victim.getX(), victim.getY(), victim.getZ(), head);
        entity.setDefaultPickUpDelay();
        event.getDrops().add(entity);
    }
}
