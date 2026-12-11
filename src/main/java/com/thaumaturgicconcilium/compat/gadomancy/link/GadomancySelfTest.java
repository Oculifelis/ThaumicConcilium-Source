package com.thaumaturgicconcilium.compat.gadomancy.link;

import com.gadomancyawakened.aura.AuraPylonBlock;
import com.gadomancyawakened.aura.AuraPylonBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import com.thaumaturgicconcilium.compat.gadomancy.SinAuras;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Self-test checks for the Gadomancy sin auras, run only when Gadomancy is loaded: the sin_aura registry loads all seven
 * entries with known aspects, six of the actions do what they say on real mobs and items (Gula needs a real player), and a
 * built Aura Pylon holding Infernus essentia smelts items through {@link GadomancyLink}.
 */
public final class GadomancySelfTest {
    private static final String[] AURAS = {"desidia", "gula", "infernus", "invidia", "ira", "luxuria", "superbia"};

    private GadomancySelfTest() {
    }

    public static void run(ServerLevel level, CrimsonSelfTest.Check check) {
        var registry = level.registryAccess().lookup(SinAuras.REGISTRY_KEY).orElse(null);
        if (registry == null) {
            check.check("gadomancy_sin_auras_load", false, "no sin_aura registry");
            return;
        }
        var aspects = level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
        List<String> found = new ArrayList<>();
        for (String name : AURAS) {
            registry.get(ResourceKey.create(SinAuras.REGISTRY_KEY, ThaumaturgicConcilium.id(name)))
                    .filter(ref -> aspects.containsKey(ref.value().aspect())).ifPresent(ref -> found.add(name));
        }
        long total = registry.listElements().count();
        check.check("gadomancy_sin_auras_load", found.size() == AURAS.length && total == AURAS.length,
                found.size() + "/" + AURAS.length + " with known aspects, " + total + " entries " + found);
        if (found.size() != AURAS.length) {
            return;
        }
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos c = new BlockPos(spawn.getX() + 24, 200, spawn.getZ() + 24);
        List<String> works = new ArrayList<>();
        List<String> broken = new ArrayList<>();
        actions(level, registry, c, works, broken);
        check.check("gadomancy_sin_aura_actions", broken.isEmpty() && works.size() == 6, works.size() + "/6 work " + works + " broken " + broken);
        check.check("gadomancy_pylon_runs_aura", pylon(level, registry, c.offset(0, -40, 0)), lastPylon);
    }

    private static SinAuras aura(net.minecraft.core.HolderLookup.RegistryLookup<SinAuras> registry, String name) {
        return registry.getOrThrow(ResourceKey.create(SinAuras.REGISTRY_KEY, ThaumaturgicConcilium.id(name))).value();
    }

    private static <T extends Mob> T mob(ServerLevel level, EntityType<T> type, BlockPos at) {
        T mob = type.create(level);
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        level.addFreshEntity(mob);
        return mob;
    }

    private static ItemEntity item(ServerLevel level, ItemStack stack, BlockPos at) {
        ItemEntity item = new ItemEntity(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, stack);
        item.setNoGravity(true);
        item.setDeltaMovement(0, 0, 0);
        level.addFreshEntity(item);
        return item;
    }

    private static void note(boolean ok, String name, String detail, List<String> works, List<String> broken) {
        (ok ? works : broken).add(ok ? name : name + " (" + detail + ")");
    }

    private static void actions(ServerLevel level, net.minecraft.core.HolderLookup.RegistryLookup<SinAuras> registry, BlockPos c,
            List<String> works, List<String> broken) {
        List<Entity> spawned = new ArrayList<>();
        try {
            ItemEntity ore = item(level, new ItemStack(Items.RAW_IRON, 3), c.east());
            spawned.add(ore);
            aura(registry, "infernus").apply(level, c);
            note(ore.getItem().is(Items.IRON_INGOT) && ore.getItem().getCount() == 3, "smelt", ore.getItem().toString(), works, broken);

            Cow cow = mob(level, EntityType.COW, c.west());
            spawned.add(cow);
            cow.setAge(6000);
            aura(registry, "luxuria").apply(level, c);
            note(cow.getAge() == 0, "reset_breeding", "age " + cow.getAge(), works, broken);

            Zombie armed = mob(level, EntityType.ZOMBIE, c.north());
            spawned.add(armed);
            armed.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            aura(registry, "invidia").apply(level, c);
            note(armed.getMainHandItem().isEmpty(), "disarm", armed.getMainHandItem().toString(), works, broken);

            armed.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
            aura(registry, "desidia").apply(level, c);
            var slow = armed.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            note(slow != null && slow.getDuration() == 120, "extend_effects", slow == null ? "no effect" : slow.getDuration() + " ticks", works, broken);

            aura(registry, "ira").apply(level, c);
            note(armed.getLastHurtByMob() != null, "provoke", "no target", works, broken);

            Zombie pushed = mob(level, EntityType.ZOMBIE, c.east(3));
            spawned.add(pushed);
            pushed.setDeltaMovement(0, 0, 0);
            aura(registry, "superbia").apply(level, c);
            note(pushed.getDeltaMovement().x > 0.5, "repel", pushed.getDeltaMovement().toString(), works, broken);
        } finally {
            spawned.forEach(Entity::discard);
            level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(c).inflate(10)).forEach(Entity::discard);
        }
    }

    private static String lastPylon = "";

    private static boolean pylon(ServerLevel level, net.minecraft.core.HolderLookup.RegistryLookup<SinAuras> registry, BlockPos base) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("gadomancyawakened", "aura_pylon"));
        if (!(block instanceof AuraPylonBlock)) {
            lastPylon = "no aura_pylon block";
            return false;
        }
        BlockPos core = base.above(2);
        ItemEntity ore = null;
        try {
            level.setBlock(base, block.defaultBlockState().setValue(AuraPylonBlock.PART, AuraPylonBlock.Part.BASE), 3);
            level.setBlock(base.above(), block.defaultBlockState().setValue(AuraPylonBlock.PART, AuraPylonBlock.Part.SHAFT), 3);
            level.setBlock(core, block.defaultBlockState().setValue(AuraPylonBlock.PART, AuraPylonBlock.Part.CORE), 3);
            BlockState coreState = level.getBlockState(core);
            String parts = level.getBlockState(base).getValue(AuraPylonBlock.PART) + "/" + level.getBlockState(base.above()).getValue(AuraPylonBlock.PART)
                    + "/" + coreState.getValue(AuraPylonBlock.PART);
            if (!(level.getBlockEntity(base) instanceof AuraPylonBlockEntity pylon)) {
                lastPylon = "no pylon block entity at the base, parts " + parts;
                return false;
            }
            var infernus = level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY)
                    .getHolderOrThrow(ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath("forsakenmagic", "infernus")));
            // The core takes its aspect from a swallowed vis crystal; load one in as a saved pylon would hold it
            if (level.getBlockEntity(core) instanceof AuraPylonBlockEntity coreBe) {
                ItemStack crystal = new ItemStack(com.leclowndu93150.thaumaturge.registry.TTItems.ESSENTIA_CRYSTAL.get());
                crystal.set(com.leclowndu93150.thaumaturge.registry.TTDataComponents.CRYSTAL_ASPECT.get(),
                        new com.leclowndu93150.thaumaturge.api.aspect.AspectInstance(infernus, 1));
                net.minecraft.nbt.CompoundTag tag = coreBe.saveWithoutMetadata(level.registryAccess());
                tag.put("crystal", crystal.save(level.registryAccess()));
                coreBe.loadWithComponents(tag, level.registryAccess());
            }
            // Essentia only enters the base from a tube below it
            int added = pylon.addEssentia(infernus, 5, Direction.DOWN);
            ore = item(level, new ItemStack(Items.RAW_GOLD, 2), base.above().east(2));
            int ran = GadomancyLink.runCore(level, registry, core, 0L);
            boolean smelted = ore.getItem().is(Items.GOLD_INGOT);
            lastPylon = "parts " + parts + ", essentia added " + added + " held " + pylon.getEssentiaAmount(Direction.UP) + ", auras run " + ran
                    + ", item " + ore.getItem();
            return ran == 1 && smelted;
        } finally {
            if (ore != null) {
                ore.discard();
            }
            level.setBlock(core, Blocks.AIR.defaultBlockState(), 2 | 16);
            level.setBlock(base.above(), Blocks.AIR.defaultBlockState(), 2 | 16);
            level.setBlock(base, Blocks.AIR.defaultBlockState(), 2 | 16);
            level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(base).inflate(4)).forEach(Entity::discard);
        }
    }
}
