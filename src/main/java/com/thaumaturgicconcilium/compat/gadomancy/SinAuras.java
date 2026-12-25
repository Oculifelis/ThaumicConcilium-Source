package com.thaumaturgicconcilium.compat.gadomancy;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.crimson.CrimsonStandardBearer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * The sin-aspect aura effects TC4 Concilium gave Gadomancy's Aura Pylons for Forbidden Magic's aspects. Datapack
 * registry {@code thaumaturgicconcilium:sin_aura} (files in {@code data/<ns>/thaumaturgicconcilium/sin_aura/}): an aspect, what it
 * does, every how many ticks, how far from the pylon, and how much. Gadomancy's own aura effects are a closed set of
 * actions, so these run beside them from {@code compat.gadomancy.link.GadomancyLink}, on the same pylons. This class
 * names no Gadomancy type; the registry exists only when Gadomancy is loaded.
 */
public record SinAuras(ResourceKey<IAspect> aspect, Action action, int interval, int range, int amount, int maxExtension) {
    public static final ResourceKey<Registry<SinAuras>> REGISTRY_KEY = ResourceKey.createRegistryKey(ThaumaturgicConcilium.id("sin_aura"));
    public static final Codec<SinAuras> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(IAspect.REGISTRY_KEY).fieldOf("aspect").forGetter(SinAuras::aspect),
            Action.CODEC.fieldOf("action").forGetter(SinAuras::action),
            Codec.intRange(1, 72000).optionalFieldOf("interval", 8).forGetter(SinAuras::interval),
            Codec.intRange(1, 64).optionalFieldOf("range", 8).forGetter(SinAuras::range),
            Codec.intRange(0, 72000).optionalFieldOf("amount", 1).forGetter(SinAuras::amount),
            Codec.intRange(0, 72000).optionalFieldOf("max_extension", 2400).forGetter(SinAuras::maxExtension)
    ).apply(i, SinAuras::new));

    /** Creatures the disarming aura leaves alone. */
    public static final TagKey<EntityType<?>> KEEPS_HELD_GEAR = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id("keeps_held_gear"));

    public enum Action implements StringRepresentable {
        /** Infernus: dropped items in range turn into what a furnace would make of them. */
        SMELT("smelt"),
        /** Luxuria: animals waiting to breed again are ready at once. */
        RESET_BREEDING("reset_breeding"),
        /** Gula: players are fed {@code amount} hunger and saturation. */
        FEED("feed"),
        /** Ira: monsters turn on a random creature near them (8 blocks). */
        PROVOKE("provoke"),
        /**
         * Invidia: creatures other than players drop what they hold. Those tagged {@code keeps_held_gear} (bosses) do not,
         * nor does a Standard-Bearer whose banner is not its first.
         */
        DISARM("disarm"),
        /** Desidia: every effect on a creature lasts {@code amount} ticks longer, up to {@code max_extension} ticks in all. */
        EXTEND_EFFECTS("extend_effects"),
        /** Superbia: monsters are thrown away from the pylon. */
        REPEL("repel");

        public static final Codec<Action> CODEC = StringRepresentable.fromEnum(Action::values);
        private final String name;

        Action(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((DataPackRegistryEvent.NewRegistry event) -> event.dataPackRegistry(REGISTRY_KEY, CODEC));
    }

    /** How much an effect has been stretched so far, and how long it had left at {@code at}. */
    private record Stretch(int added, int left, long at) {
    }

    private static final Map<LivingEntity, Map<Holder<MobEffect>, Stretch>> STRETCHED = new WeakHashMap<>();

    /** Adds time to each effect until it has had {@link #maxExtension} ticks in all. Taking the effect anew starts over. */
    private void extend(LivingEntity living, long now) {
        Map<Holder<MobEffect>, Stretch> had = STRETCHED.computeIfAbsent(living, l -> new HashMap<>());
        had.keySet().retainAll(living.getActiveEffectsMap().keySet());
        for (MobEffectInstance e : new ArrayList<>(living.getActiveEffects())) {
            if (e.isInfiniteDuration()) {
                continue;
            }
            int left = e.getDuration();
            Stretch s = had.get(e.getEffect());
            int added = s == null || left > s.left() - (now - s.at()) + 1 ? 0 : s.added();
            int more = Math.min(amount, maxExtension - added);
            if (more > 0) {
                living.addEffect(new MobEffectInstance(e.getEffect(), left + more, e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon()));
            } else {
                more = 0;
            }
            had.put(e.getEffect(), new Stretch(added + more, left + more, now));
        }
    }

    /** Runs this aura once around {@code centre} (the pylon's lowest block). */
    public void apply(ServerLevel level, BlockPos centre) {
        Vec3 c = Vec3.atCenterOf(centre);
        AABB box = new AABB(centre).inflate(range);
        switch (action) {
            case SMELT -> {
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
                    ItemStack stack = item.getItem();
                    SingleRecipeInput input = new SingleRecipeInput(stack);
                    level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).ifPresent(r -> {
                        ItemStack out = r.value().assemble(input, level.registryAccess());
                        if (!out.isEmpty()) {
                            // Only as many as fit in one stack; the rest waits for the next pulse.
                            int used = Math.clamp(out.getMaxStackSize() / out.getCount(), 1, stack.getCount());
                            ItemStack done = out.copyWithCount(out.getCount() * used);
                            if (used == stack.getCount()) {
                                item.setItem(done);
                            } else {
                                item.setItem(stack.copyWithCount(stack.getCount() - used));
                                level.addFreshEntity(new ItemEntity(level, item.getX(), item.getY(), item.getZ(), done));
                            }
                        }
                    });
                }
            }
            case RESET_BREEDING -> {
                for (AgeableMob mob : level.getEntitiesOfClass(AgeableMob.class, box)) {
                    if (mob.getAge() > 0) {
                        mob.setAge(0);
                    }
                }
            }
            case FEED -> {
                for (Player player : level.getEntitiesOfClass(Player.class, box)) {
                    player.getFoodData().eat(amount, 1.0F);
                }
            }
            case PROVOKE -> {
                for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy)) {
                    List<Mob> near = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8.0), m -> m != mob && m.isAlive());
                    if (!near.isEmpty()) {
                        mob.setLastHurtByMob(near.get(level.getRandom().nextInt(near.size())));
                    }
                }
            }
            case DISARM -> {
                for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof Player)
                        && !e.getType().builtInRegistryHolder().is(KEEPS_HELD_GEAR)
                        && !(e instanceof CrimsonStandardBearer bearer && bearer.bannerRaisedAgain()))) {
                    ItemStack held = living.getMainHandItem();
                    if (!held.isEmpty()) {
                        living.spawnAtLocation(held.copy(), 0.5F);
                        living.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                    }
                }
            }
            case EXTEND_EFFECTS -> {
                for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
                    extend(living, level.getGameTime());
                }
            }
            case REPEL -> {
                // TC4 aimed at (dx, entity y, dz) * (2, 1, 2), so a mob was flung up by its own height above 0; it is now
                // pushed straight away from the pylon, level, at TC4's speed of 1.
                for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy)) {
                    Vec3 away = new Vec3(mob.getX() - c.x, 0.0, mob.getZ() - c.z);
                    if (away.lengthSqr() < 1.0E-4) {
                        continue;
                    }
                    mob.setDeltaMovement(away.normalize());
                    mob.hurtMarked = true;
                }
            }
        }
    }
}
