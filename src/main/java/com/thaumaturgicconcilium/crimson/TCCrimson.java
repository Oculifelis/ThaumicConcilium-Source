package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.entity.EntityCultist;
import com.leclowndu93150.thaumaturge.content.entity.boss.EntityCultistLeader;
import com.fundamentum.thrown.ThrownStats;
import com.fundamentum.thrown.ThrownWeapons;
import com.mojang.serialization.Codec;
import com.thaumaturgicconcilium.TCRegistry;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ShieldItem;
import com.thaumaturgicconcilium.cult.CRRegistry;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The crimson half of Thaumic Concilium's mobs: the Paranoid Warrior (TC4 "Samurai", Tainted Magic in the original),
 * the Crimson Paladin, Archer and Ranger, the Paladin's Ethereal Shackles and Crimson Orb, and the "chained" state the
 * shackles put on a player. The Crimson Avanpost tower is pure data (jigsaw structure written by tools/gen_crimson.py);
 * its extra archers and hound pack come from {@link CrimsonArcher}'s escort hook.
 *
 * <p>The support cultists (Standard-Bearer, Hound, Ritualist, Hexer, Alchemist) work on the whole cult: every entity in
 * {@link #CRIMSON_CULT} (a datapack tag) counts as a member.
 */
public final class TCCrimson {
    private static final String MODID = ThaumaturgicConcilium.MODID;

    /** Client handler for a landed Bulwark cast (set by the client setup; does nothing on a server). */
    public static java.util.function.Consumer<BulwarkCastPayload> CAST_HANDLER = p -> {
    };
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);

    // ---- mobs ----
    public static final DeferredHolder<EntityType<?>, EntityType<ParanoidWarrior>> PARANOID_WARRIOR = ENTITIES.register("paranoid_warrior",
            () -> EntityType.Builder.<ParanoidWarrior>of(ParanoidWarrior::new, MobCategory.MONSTER).sized(1.0F, 1.8F).eyeHeight(1.62F)
                    .clientTrackingRange(8).build(key("paranoid_warrior")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonPaladin>> CRIMSON_PALADIN = ENTITIES.register("crimson_paladin",
            () -> EntityType.Builder.<CrimsonPaladin>of(CrimsonPaladin::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_paladin")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonArcher>> CRIMSON_ARCHER = ENTITIES.register("crimson_archer",
            () -> EntityType.Builder.<CrimsonArcher>of(CrimsonArcher::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_archer")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonRanger>> CRIMSON_RANGER = ENTITIES.register("crimson_ranger",
            () -> EntityType.Builder.<CrimsonRanger>of(CrimsonRanger::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_ranger")));

    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonStandardBearer>> CRIMSON_STANDARD_BEARER = ENTITIES.register("crimson_standard_bearer",
            () -> EntityType.Builder.<CrimsonStandardBearer>of(CrimsonStandardBearer::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_standard_bearer")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonHound>> CRIMSON_HOUND = ENTITIES.register("crimson_hound",
            () -> EntityType.Builder.<CrimsonHound>of(CrimsonHound::new, MobCategory.MONSTER).sized(0.6F, 0.85F)
                    .clientTrackingRange(10).build(key("crimson_hound")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonRitualist>> CRIMSON_RITUALIST = ENTITIES.register("crimson_ritualist",
            () -> EntityType.Builder.<CrimsonRitualist>of(CrimsonRitualist::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_ritualist")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonHexer>> CRIMSON_HEXER = ENTITIES.register("crimson_hexer",
            () -> EntityType.Builder.<CrimsonHexer>of(CrimsonHexer::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_hexer")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonSummoner>> CRIMSON_SUMMONER = ENTITIES.register("crimson_summoner",
            () -> EntityType.Builder.<CrimsonSummoner>of(CrimsonSummoner::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_summoner")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonShade>> CRIMSON_SHADE = ENTITIES.register("crimson_shade",
            () -> EntityType.Builder.<CrimsonShade>of(CrimsonShade::new, MobCategory.MONSTER).sized(0.6F, 1.6F).fireImmune()
                    .clientTrackingRange(8).build(key("crimson_shade")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonHighPriest>> CRIMSON_HIGH_PRIEST = ENTITIES.register("crimson_high_priest",
            () -> EntityType.Builder.<CrimsonHighPriest>of(CrimsonHighPriest::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_high_priest")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonBulwark>> CRIMSON_BULWARK = ENTITIES.register("crimson_bulwark",
            () -> EntityType.Builder.<CrimsonBulwark>of(CrimsonBulwark::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_bulwark")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonAlchemist>> CRIMSON_ALCHEMIST = ENTITIES.register("crimson_alchemist",
            () -> EntityType.Builder.<CrimsonAlchemist>of(CrimsonAlchemist::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_alchemist")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonWarden>> CRIMSON_WARDEN = ENTITIES.register("crimson_warden",
            () -> EntityType.Builder.<CrimsonWarden>of(CrimsonWarden::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_warden")));
    /** The Warden's rare elder: shields the cult from range and fires crimson bolts. */
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonHierarch>> CRIMSON_HIERARCH = ENTITIES.register("crimson_hierarch",
            () -> EntityType.Builder.<CrimsonHierarch>of(CrimsonHierarch::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_hierarch")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonInquisitor>> CRIMSON_INQUISITOR = ENTITIES.register("crimson_inquisitor",
            () -> EntityType.Builder.<CrimsonInquisitor>of(CrimsonInquisitor::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key("crimson_inquisitor")));
    /** The cult's boss, called by a Crimson Offering. */
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonKing>> CRIMSON_KING = ENTITIES.register("crimson_king",
            () -> EntityType.Builder.<CrimsonKing>of(CrimsonKing::new, MobCategory.MONSTER).sized(1.2F, 3.6F).fireImmune()
                    .clientTrackingRange(10).build(key("crimson_king")));

    // ---- projectiles ----
    public static final DeferredHolder<EntityType<?>, EntityType<EtherealShacklesEntity>> ETHEREAL_SHACKLES = ENTITIES.register("ethereal_shackles",
            () -> EntityType.Builder.<EtherealShacklesEntity>of(EtherealShacklesEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(4).updateInterval(10).build(key("ethereal_shackles")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonOrbEntity>> CRIMSON_ORB = ENTITIES.register("crimson_orb",
            () -> EntityType.Builder.<CrimsonOrbEntity>of(CrimsonOrbEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(8).updateInterval(2).build(key("crimson_orb")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonFlask>> CRIMSON_TAINT_FLASK_ENTITY = ENTITIES.register("crimson_taint_flask",
            () -> EntityType.Builder.<CrimsonFlask>of(CrimsonFlask::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(6).updateInterval(1).noSummon().build(key("crimson_taint_flask")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonFlask>> CRIMSON_FIRE_FLASK_ENTITY = ENTITIES.register("crimson_fire_flask",
            () -> EntityType.Builder.<CrimsonFlask>of(CrimsonFlask::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(6).updateInterval(1).noSummon().build(key("crimson_fire_flask")));

    // ---- the Alchemist's flasks (Fundamentum thrown weapons; stats below, data in fundamentum/thrown can change them) ----
    /** Speed 0.8, gravity 0.05, 1 hit damage, shatters on the first hit, one used per throw, gone after 10 seconds. */
    static final ThrownStats FLASK_STATS = new ThrownStats(0.8, 0.05, 0, 1.0, 1.0, false, true, true, 200, null);
    public static final DeferredItem<CrimsonFlaskItem> CRIMSON_TAINT_FLASK = flask("crimson_taint_flask", CRIMSON_TAINT_FLASK_ENTITY);
    public static final DeferredItem<CrimsonFlaskItem> CRIMSON_FIRE_FLASK = flask("crimson_fire_flask", CRIMSON_FIRE_FLASK_ENTITY);

    // ---- spawn eggs (stand-in vanilla egg models, see tools/gen_crimson.py) ----
    public static final DeferredItem<SpawnEggItem> PARANOID_WARRIOR_SPAWN_EGG = egg("paranoid_warrior_spawn_egg", PARANOID_WARRIOR);
    public static final DeferredItem<SpawnEggItem> CRIMSON_PALADIN_SPAWN_EGG = egg("crimson_paladin_spawn_egg", CRIMSON_PALADIN);
    public static final DeferredItem<SpawnEggItem> CRIMSON_ARCHER_SPAWN_EGG = egg("crimson_archer_spawn_egg", CRIMSON_ARCHER);
    public static final DeferredItem<SpawnEggItem> CRIMSON_RANGER_SPAWN_EGG = egg("crimson_ranger_spawn_egg", CRIMSON_RANGER);
    public static final DeferredItem<SpawnEggItem> CRIMSON_STANDARD_BEARER_SPAWN_EGG = egg("crimson_standard_bearer_spawn_egg", CRIMSON_STANDARD_BEARER);
    public static final DeferredItem<SpawnEggItem> CRIMSON_HOUND_SPAWN_EGG = egg("crimson_hound_spawn_egg", CRIMSON_HOUND);
    public static final DeferredItem<SpawnEggItem> CRIMSON_RITUALIST_SPAWN_EGG = egg("crimson_ritualist_spawn_egg", CRIMSON_RITUALIST);
    public static final DeferredItem<SpawnEggItem> CRIMSON_HEXER_SPAWN_EGG = egg("crimson_hexer_spawn_egg", CRIMSON_HEXER);
    public static final DeferredItem<SpawnEggItem> CRIMSON_SUMMONER_SPAWN_EGG = egg("crimson_summoner_spawn_egg", CRIMSON_SUMMONER);
    public static final DeferredItem<SpawnEggItem> CRIMSON_SHADE_SPAWN_EGG = egg("crimson_shade_spawn_egg", CRIMSON_SHADE);
    public static final DeferredItem<SpawnEggItem> CRIMSON_HIGH_PRIEST_SPAWN_EGG = egg("crimson_high_priest_spawn_egg", CRIMSON_HIGH_PRIEST);
    public static final DeferredItem<SpawnEggItem> CRIMSON_BULWARK_SPAWN_EGG = egg("crimson_bulwark_spawn_egg", CRIMSON_BULWARK);
    public static final DeferredItem<SpawnEggItem> CRIMSON_ALCHEMIST_SPAWN_EGG = egg("crimson_alchemist_spawn_egg", CRIMSON_ALCHEMIST);
    public static final DeferredItem<SpawnEggItem> CRIMSON_WARDEN_SPAWN_EGG = egg("crimson_warden_spawn_egg", CRIMSON_WARDEN);
    public static final DeferredItem<SpawnEggItem> CRIMSON_HIERARCH_SPAWN_EGG = egg("crimson_hierarch_spawn_egg", CRIMSON_HIERARCH);
    public static final DeferredItem<SpawnEggItem> CRIMSON_INQUISITOR_SPAWN_EGG = egg("crimson_inquisitor_spawn_egg", CRIMSON_INQUISITOR);
    public static final DeferredItem<SpawnEggItem> CRIMSON_KING_SPAWN_EGG = egg("crimson_king_spawn_egg", CRIMSON_KING);

    // ---- gear ----
    /**
     * The Bulwark's shield; blocks like the vanilla shield (90 degrees each side, 0.25 s to raise, axes knock it down).
     * Its guard effects are data, see {@link CrimsonShields}.
     */
    public static final DeferredItem<ShieldItem> CRIMSON_CULT_SHIELD = shield("crimson_cult_shield", 336);
    /** The smithing upgrade of the Crimson Cult Shield, with double its durability. */
    public static final DeferredItem<ShieldItem> CRIMSON_TOWER_SHIELD = shield("crimson_tower_shield", 672);
    /** A light, quick cult blade (6 damage, 2.0 attacks a second); the Inquisitor's weapon. */
    public static final DeferredItem<SwordItem> CRIMSON_CULT_BLADE = gear("crimson_cult_blade",
            p -> new SwordItem(CRRegistry.CULTIST, p.attributes(SwordItem.createAttributes(CRRegistry.CULTIST, 2, -2.0F)).rarity(Rarity.UNCOMMON)));
    /** A cult spear (a Fundamentum spear: hold use to charge, throw while sneaking, see fundamentum data). */
    public static final DeferredItem<CrimsonCultSpearItem> CRIMSON_CULT_SPEAR = gear("crimson_cult_spear",
            p -> new CrimsonCultSpearItem(p.durability(CRRegistry.CULTIST.getUses())
                    .attributes(SwordItem.createAttributes(CRRegistry.CULTIST, 3, -2.9F)).rarity(Rarity.UNCOMMON)));
    /** A cult flail (a Fundamentum flail, see fundamentum/flails data). */
    public static final DeferredItem<SwordItem> CRIMSON_CULT_FLAIL = gear("crimson_cult_flail",
            p -> new SwordItem(CRRegistry.CULTIST, p.attributes(SwordItem.createAttributes(CRRegistry.CULTIST, 3, -3.0F)).rarity(Rarity.UNCOMMON)));
    /** Used at a cult ritual site, it calls the Crimson King. */
    public static final DeferredItem<CrimsonOfferingItem> CRIMSON_OFFERING = gear("crimson_offering",
            p -> new CrimsonOfferingItem(p.stacksTo(16).rarity(Rarity.RARE)));
    /** The Crimson King's crown: a helmet (armour 3, toughness 2). */
    public static final DeferredItem<RedCrownItem> RED_CROWN = gear("red_crown", p -> new RedCrownItem(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()
            .attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.ARMOR, new AttributeModifier(ThaumaturgicConcilium.id("armor.red_crown"), 3.0, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.HEAD)
                    .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(ThaumaturgicConcilium.id("armor.red_crown"), 2.0,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD)
                    .build())));

    // ---- effects (see CrimsonEffects) ----
    public static final DeferredHolder<MobEffect, MobEffect> CRIMSON_BANNER = MOB_EFFECTS.register("crimson_banner", CrimsonEffects::banner);
    public static final DeferredHolder<MobEffect, MobEffect> CRIMSON_WARD = MOB_EFFECTS.register("crimson_ward", CrimsonEffects::ward);

    // ---- tags ----
    /** Every mob the banner, ward and hounds treat as one of the cult. */
    public static final TagKey<EntityType<?>> CRIMSON_CULT = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id("crimson_cult"));
    /** What a Lesser Crimson Portal calls through, one picked at random per minion. */
    public static final TagKey<EntityType<?>> LESSER_PORTAL_MINIONS = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id("lesser_portal_minions"));
    /** Fallen members a Crimson High Priest can raise. */
    public static final TagKey<EntityType<?>> HIGH_PRIEST_REVIVES = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id("high_priest_revives"));
    /** Casters a Crimson Bulwark guards. */
    public static final TagKey<EntityType<?>> BULWARK_CHARGES = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id("bulwark_charges"));
    /** What the Crimson King calls to his side, one picked at random per cultist. */
    public static final TagKey<EntityType<?>> CRIMSON_KING_SUMMONS = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicConcilium.id("crimson_king_summons"));

    // ---- attachments ----
    /**
     * Game time until which a player is chained (the original's {@code chainedTime}, a 100-tick countdown). Stored as an
     * end time so it never needs ticking; synced so the client also blocks the hands and hides them.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> CHAINED_UNTIL = ATTACHMENTS.register("chained_until",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG.fieldOf("until").codec()).sync(ByteBufCodecs.VAR_LONG).build());
    /**
     * Game time until which a Crimson Bulwark's Strength lasts on a cultist, synced so the client can draw its red glow
     * ({@code EmpoweredGlowLayer}). Cleared when the Strength is taken away early.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> EMPOWERED_UNTIL = ATTACHMENTS.register("empowered_until",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG.fieldOf("until").codec()).sync(ByteBufCodecs.VAR_LONG).build());
    /** Game time until which a Crimson Inquisitor's mark lasts on an entity; marked players draw the cult on them. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> INQUISITOR_MARK_UNTIL = ATTACHMENTS.register("inquisitor_mark_until",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG.fieldOf("until").codec()).sync(ByteBufCodecs.VAR_LONG).build());

    private TCCrimson() {
    }

    private static String key(String name) {
        return ThaumaturgicConcilium.id(name).toString();
    }

    private static DeferredItem<SpawnEggItem> egg(String name, Supplier<? extends EntityType<?>> type) {
        DeferredItem<SpawnEggItem> item = ITEMS.registerItem(name, p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem((Supplier) type, 0xFFFFFF, 0xFFFFFF, p));
        TCRegistry.addToTab(item);
        return item;
    }

    private static <I extends Item> DeferredItem<I> gear(String name, java.util.function.Function<Item.Properties, I> factory) {
        DeferredItem<I> item = ITEMS.registerItem(name, factory);
        TCRegistry.addToTab(item);
        return item;
    }

    /** The Red Crown, worn on the head (1.21.1 items equip by interface). */
    public static class RedCrownItem extends Item implements net.minecraft.world.item.Equipable {
        public RedCrownItem(Properties properties) {
            super(properties);
        }

        @Override
        public EquipmentSlot getEquipmentSlot() {
            return EquipmentSlot.HEAD;
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(net.minecraft.world.level.Level level,
                net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
            return swapWithEquipmentSlot(this, level, player, hand);
        }
    }

    private static DeferredItem<CrimsonFlaskItem> flask(String name, Supplier<? extends EntityType<? extends CrimsonFlask>> entity) {
        DeferredItem<CrimsonFlaskItem> item = ITEMS.registerItem(name, p -> new CrimsonFlaskItem(p.stacksTo(16), entity));
        TCRegistry.addToTab(item);
        return item;
    }

    private static DeferredItem<ShieldItem> shield(String name, int durability) {
        // 1.21.1 shields block by class: the vanilla shield's 90 degrees, 5-tick raise and damage rules
        DeferredItem<ShieldItem> item = ITEMS.registerItem(name, p -> new ShieldItem(p.durability(durability)));
        TCRegistry.addToTab(item);
        return item;
    }

    /** One of the mod's sounds (registered in {@link TCRegistry}) by name. */
    static SoundEvent sound(String name) {
        ResourceLocation id = ThaumaturgicConcilium.id(name);
        SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(id);
        return s != null ? s : SoundEvent.createVariableRangeEvent(id);
    }

    /** The Thaumaturge trader mob (made by the other half of phase 2), matched by id so this package does not depend on it. */
    static boolean isThaumaturge(Entity e) {
        return EntityType.getKey(e.getType()).equals(ThaumaturgicConcilium.id("thaumaturge"));
    }

    /** Crimson cult members (Thaumaturge's cultists and Praetor, and the Concilium's own cultists and Pontifex). */
    static boolean isCultist(Entity e) {
        if (e instanceof EntityCultist || e instanceof EntityCultistLeader) {
            return true;
        }
        ResourceLocation id = EntityType.getKey(e.getType());
        return id.getNamespace().equals(MODID) && id.getPath().equals("crimson_pontifex");
    }

    /** A cultist by class, or anything a datapack adds to {@link #CRIMSON_CULT}. */
    public static boolean isCultMember(Entity e) {
        return isCultist(e) || e.getType().is(CRIMSON_CULT);
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        ThrownWeapons.register(CRIMSON_TAINT_FLASK.getId(), FLASK_STATS);
        ThrownWeapons.register(CRIMSON_FIRE_FLASK.getId(), FLASK_STATS);
        ATTACHMENTS.register(modBus);
        MOB_EFFECTS.register(modBus);
        CrimsonEffects.register(NeoForge.EVENT_BUS);
        CrimsonHighPriest.register(NeoForge.EVENT_BUS);
        CrimsonBulwark.register(NeoForge.EVENT_BUS);
        CrimsonWarden.register(NeoForge.EVENT_BUS);
        modBus.addListener(TCCrimson::attributes);
        modBus.addListener(TCCrimson::spawnPlacements);
        modBus.addListener((DataPackRegistryEvent.NewRegistry e) -> e.dataPackRegistry(ParanoidWarriorVariant.REGISTRY_KEY,
                ParanoidWarriorVariant.CODEC));
        Chains.register(NeoForge.EVENT_BUS);
        CrimsonShields.register(modBus, NeoForge.EVENT_BUS);
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(BulwarkCastPayload.TYPE, BulwarkCastPayload.STREAM_CODEC,
                (payload, context) -> CAST_HANDLER.accept(payload)));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(PARANOID_WARRIOR.get(), ParanoidWarrior.createAttributes().build());
        event.put(CRIMSON_PALADIN.get(), CrimsonPaladin.createAttributes().build());
        event.put(CRIMSON_ARCHER.get(), CrimsonArcher.createAttributes().build());
        event.put(CRIMSON_RANGER.get(), CrimsonRanger.createAttributes().build());
        event.put(CRIMSON_STANDARD_BEARER.get(), CrimsonStandardBearer.createAttributes().build());
        event.put(CRIMSON_HOUND.get(), CrimsonHound.createAttributes().build());
        event.put(CRIMSON_RITUALIST.get(), CrimsonRitualist.createAttributes().build());
        event.put(CRIMSON_HEXER.get(), CrimsonHexer.createAttributes().build());
        event.put(CRIMSON_SUMMONER.get(), CrimsonSummoner.createAttributes().build());
        event.put(CRIMSON_SHADE.get(), CrimsonShade.createAttributes().build());
        event.put(CRIMSON_HIGH_PRIEST.get(), CrimsonHighPriest.createAttributes().build());
        event.put(CRIMSON_BULWARK.get(), CrimsonBulwark.createAttributes().build());
        event.put(CRIMSON_ALCHEMIST.get(), CrimsonAlchemist.createAttributes().build());
        event.put(CRIMSON_WARDEN.get(), CrimsonWarden.createAttributes().build());
        event.put(CRIMSON_HIERARCH.get(), CrimsonWarden.createAttributes().build());
        event.put(CRIMSON_INQUISITOR.get(), CrimsonInquisitor.createAttributes().build());
        event.put(CRIMSON_KING.get(), CrimsonKing.createAttributes().build());
    }

    private static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        place(event, PARANOID_WARRIOR.get());
        place(event, CRIMSON_PALADIN.get());
        place(event, CRIMSON_ARCHER.get());
        place(event, CRIMSON_RANGER.get());
        place(event, CRIMSON_STANDARD_BEARER.get());
        place(event, CRIMSON_HOUND.get());
        place(event, CRIMSON_RITUALIST.get());
        place(event, CRIMSON_HEXER.get());
        place(event, CRIMSON_SUMMONER.get());
        place(event, CRIMSON_HIGH_PRIEST.get());
        place(event, CRIMSON_BULWARK.get());
        place(event, CRIMSON_ALCHEMIST.get());
        place(event, CRIMSON_WARDEN.get());
        place(event, CRIMSON_HIERARCH.get());
        place(event, CRIMSON_INQUISITOR.get());
    }

    private static <T extends Monster> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
