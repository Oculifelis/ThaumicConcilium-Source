package com.thaumaturgicconcilium.crimson.client;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.util.function.BiConsumer;
import com.thaumaturgicconcilium.crimson.BulwarkCastPayload;
import com.thaumaturgicconcilium.crimson.Chains;
import com.thaumaturgicconcilium.crimson.CrimsonBulwark;
import com.thaumaturgicconcilium.crimson.CrimsonHexer;
import com.thaumaturgicconcilium.crimson.CrimsonHighPriest;
import com.thaumaturgicconcilium.crimson.CrimsonHierarch;
import com.thaumaturgicconcilium.crimson.CrimsonInquisitor;
import com.thaumaturgicconcilium.crimson.CrimsonStandardBearer;
import com.thaumaturgicconcilium.crimson.CrimsonSummoner;
import com.thaumaturgicconcilium.crimson.CrimsonWarden;
import com.thaumaturgicconcilium.crimson.TCCrimson;
import com.thaumaturgicconcilium.spell.client.GlowingOrbRenderer;
import com.fundamentum.thrown.ThrownWeaponRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side of the crimson mobs. The original drew shackled arms (shackles.obj + chain.obj through its ethereal
 * shader) in place of the hands while chained; the port simply hides the first-person hands for that time.
 */
public final class TCCrimsonClient {
    /** The original's own sheets (CC0, 64x32). The Ranger wore TC4's plain cultist skin: Thaumaturge's is used. */
    private static final Identifier PARANOID_WARRIOR = ThaumaturgicConcilium.id("textures/entity/paranoid_warrior.png");
    private static final Identifier CRIMSON_PALADIN = ThaumaturgicConcilium.id("textures/entity/crimson_paladin.png");
    private static final Identifier CRIMSON_ARCHER = ThaumaturgicConcilium.id("textures/entity/crimson_archer.png");
    private static final Identifier CULTIST = Identifier.fromNamespaceAndPath("thaumaturge", "textures/entity/cultist.png");
    private static final Identifier CRIMSON_STANDARD_BEARER = ThaumaturgicConcilium.id("textures/entity/crimson_standard_bearer.png");
    private static final Identifier CRIMSON_RITUALIST = ThaumaturgicConcilium.id("textures/entity/crimson_ritualist.png");
    private static final Identifier CRIMSON_HEXER = ThaumaturgicConcilium.id("textures/entity/crimson_hexer.png");
    private static final Identifier HEXER_EYES = ThaumaturgicConcilium.id("textures/entity/crimson_hexer_eyes.png");
    private static final Identifier CRIMSON_SUMMONER = ThaumaturgicConcilium.id("textures/entity/crimson_summoner.png");
    private static final Identifier CRIMSON_INQUISITOR = ThaumaturgicConcilium.id("textures/entity/crimson_inquisitor.png");
    private static final Identifier INQUISITOR_GLOW = ThaumaturgicConcilium.id("textures/entity/crimson_inquisitor_glow.png");
    private static final Identifier CRIMSON_WARDEN = ThaumaturgicConcilium.id("textures/entity/crimson_warden.png");
    private static final Identifier WARDEN_GLOW = ThaumaturgicConcilium.id("textures/entity/crimson_warden_glow.png");
    private static final Identifier CRIMSON_HIERARCH = ThaumaturgicConcilium.id("textures/entity/crimson_hierarch.png");
    private static final Identifier HIERARCH_GLOW = ThaumaturgicConcilium.id("textures/entity/crimson_hierarch_glow.png");
    private static final Identifier CRIMSON_ALCHEMIST = ThaumaturgicConcilium.id("textures/entity/crimson_alchemist.png");

    private TCCrimsonClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(TCCrimsonClient::renderers);
        modBus.addListener(TCCrimsonClient::layers);
        modBus.addListener(TCCrimsonClient::reloads);
        modBus.addListener(VeilRender::pipelines);
        modBus.addListener(TCCrimsonClient::glowLayers);
        modBus.addListener(TCCrimsonClient::glowState);
        CrimsonTopHatModel.register(modBus);
        NeoForge.EVENT_BUS.addListener(TCCrimsonClient::hideChainedHands);
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> e.register(BulwarkCastPayload.TYPE, (payload, context) -> {
            var level = Minecraft.getInstance().level;
            if (level != null && level.getEntity(payload.caster()) instanceof CrimsonBulwark b) {
                b.landCast(payload.targets());
            }
        }));
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TCCrimson.PARANOID_WARRIOR.get(), c -> new CrimsonHumanoidRenderer<>(c, PARANOID_WARRIOR, 0.5F));
        event.registerEntityRenderer(TCCrimson.CRIMSON_PALADIN.get(), c -> new CrimsonHumanoidRenderer<>(c, CRIMSON_PALADIN, 0.5F));
        event.registerEntityRenderer(TCCrimson.CRIMSON_ARCHER.get(), c -> new CrimsonHumanoidRenderer<>(c, CRIMSON_ARCHER, 0.5F, (e, m) -> {
            // the bow is in use (synced) while the archer draws, so both arms pull it back; a data pack crossbow is held aimed
            if (e.isUsingItem() && e.getUseItem().getItem() instanceof BowItem) {
                if (e.getMainArm() == HumanoidArm.RIGHT) {
                    m.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
                } else {
                    m.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
                }
            } else if (e.getMainHandItem().getItem() instanceof CrossbowItem) {
                m.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        }));
        event.registerEntityRenderer(TCCrimson.CRIMSON_RANGER.get(), c -> new CrimsonHumanoidRenderer<>(c, CULTIST, 0.5F));
        // The Standard-Bearer wears the Paladin's gear and holds its own raised standard (not the banner item).
        event.registerEntityRenderer(TCCrimson.CRIMSON_STANDARD_BEARER.get(), c -> new CrimsonHumanoidRenderer<CrimsonStandardBearer>(c,
                CRIMSON_STANDARD_BEARER, 0.5F, (e, s) -> {
                    s.bannerDown = e.isBannerDown();
                    s.isCrouching = s.bannerDown;
                })
                .holdPose(CultStandardLayer::holdPose).withoutHeldItems()
                .with(r -> new CultStandardLayer<>(r, c.getModelSet())));
        event.registerEntityRenderer(TCCrimson.CRIMSON_HOUND.get(), CrimsonHoundRenderer::new);
        // Ritualist / Hexer: the cult robe reskinned (textures/entity/equipment/<mob>/), bone and black; the Hexer's eyes glow.
        event.registerEntityRenderer(TCCrimson.CRIMSON_RITUALIST.get(), c -> new CrimsonHumanoidRenderer<>(c, CRIMSON_RITUALIST, 0.5F,
                (e, s) -> {
                }, "crimson_ritualist"));
        event.registerEntityRenderer(TCCrimson.CRIMSON_HEXER.get(), c -> new CrimsonHumanoidRenderer<CrimsonHexer>(c, CRIMSON_HEXER, 0.5F, (e, s) -> {
            if (e.isCasting()) {
                s.rightArmPose = HumanoidModel.ArmPose.THROW_TRIDENT;
            }
        }, "crimson_hexer").with(r -> new HoodEyesLayer<>(r, c.getModelSet(), HEXER_EYES)));
        // Summoner: a black-violet body under modelled vestments (SummonerVestmentLayer), right hand raised with a spirit flame (VeilFlame).
        event.registerEntityRenderer(TCCrimson.CRIMSON_SUMMONER.get(), c -> new CrimsonHumanoidRenderer<CrimsonSummoner>(c, CRIMSON_SUMMONER, 0.5F,
                        (e, s) -> s.chanting = e.isCasting())
                .holdPose(SummonerVestmentLayer::holdPose).withoutHeldItems()
                .with(r -> new SummonerVestmentLayer<>(r, c.getModelSet())));
        // High Priest: the Praetor's plates over our vestments, a spirit flame on each hand; both arms rise while it chants.
        event.registerEntityRenderer(TCCrimson.CRIMSON_HIGH_PRIEST.get(), c -> new CrimsonHumanoidRenderer<CrimsonHighPriest>(c, CRIMSON_SUMMONER, 0.5F,
                        (e, s) -> s.chanting = e.isChanting())
                .holdPose(PraetorVestmentLayer::holdPose).withoutHeldItems()
                .with(r -> new PraetorVestmentLayer<>(r, c.getModelSet())));
        // Bulwark: Knight plates over our vestments, shield drawn by the held-item layer; the shield arm guards while raised,
        // and the empty main hand rises with a red flame while it casts.
        event.registerEntityRenderer(TCCrimson.CRIMSON_BULWARK.get(), c -> new CrimsonHumanoidRenderer<CrimsonBulwark>(c, CRIMSON_SUMMONER, 0.5F,
                        (e, s) -> {
                            if (e.isShieldRaised()) {
                                if (e.getMainArm() == HumanoidArm.RIGHT) {
                                    s.leftArmPose = HumanoidModel.ArmPose.BLOCK;
                                } else {
                                    s.rightArmPose = HumanoidModel.ArmPose.BLOCK;
                                }
                            }
                            s.chanting = e.isCasting();
                            s.castProgress = e.isCasting() ? Math.min(1.0F, (e.castAge() + 1.0F) / KnightVestmentLayer.CAST_RISE) : 0.0F;
                            KnightVestmentLayer.extractTrail(e, s);
                        })
                .holdPose(KnightVestmentLayer::castPose)
                .with(r -> new KnightVestmentLayer<>(r, c.getModelSet())));
        // Alchemist: its own robes (worn armour, see CultArmorClient) with the belt vials; a fire flask in hand.
        event.registerEntityRenderer(TCCrimson.CRIMSON_ALCHEMIST.get(), c -> new CrimsonHumanoidRenderer<>(c, CRIMSON_ALCHEMIST, 0.5F)
                .with(r -> new AlchemistVialsLayer<>(r, c.getModelSet())));
        // Warden and Hierarch: their own bipeds with the robes built in, a glow sheet each, the casting hand raised; the
        // Warden's halo turns and the Hierarch's ward orbs circle (CourtAnims).
        event.registerEntityRenderer(TCCrimson.CRIMSON_WARDEN.get(), c -> new CrimsonHumanoidRenderer<CrimsonWarden>(c, CrimsonWardenModel.LAYER,
                CRIMSON_WARDEN, 0.5F, (e, s) -> s.chanting = e.isProtecting()).holdPose(CourtAnims::warden)
                .with(r -> new CultGlowLayer(r, WARDEN_GLOW)));
        event.registerEntityRenderer(TCCrimson.CRIMSON_HIERARCH.get(), c -> new CrimsonHumanoidRenderer<CrimsonHierarch>(c, CrimsonHierarchModel.LAYER,
                CRIMSON_HIERARCH, 0.5F, (e, s) -> s.chanting = e.isProtecting()).holdPose(CourtAnims::hierarch)
                .with(r -> new CultGlowLayer(r, HIERARCH_GLOW)));
        // Inquisitor: its own biped with the gear built in (CrimsonInquisitorModel) and a glow sheet for lenses, eyes and brand.
        event.registerEntityRenderer(TCCrimson.CRIMSON_INQUISITOR.get(), c -> new CrimsonHumanoidRenderer<CrimsonInquisitor>(c, CrimsonInquisitorModel.LAYER,
                CRIMSON_INQUISITOR, 0.5F, (e, s) -> {
                }).with(r -> new CultGlowLayer(r, INQUISITOR_GLOW)));
        event.registerEntityRenderer(TCCrimson.CRIMSON_KING.get(), CrimsonKingRenderer::new);
        event.registerEntityRenderer(TCCrimson.CRIMSON_TAINT_FLASK_ENTITY.get(), ThrownWeaponRenderer::new);
        event.registerEntityRenderer(TCCrimson.CRIMSON_FIRE_FLASK_ENTITY.get(), ThrownWeaponRenderer::new);
        event.registerEntityRenderer(TCCrimson.CRIMSON_SHADE.get(), CrimsonShadeRenderer::new);
        event.registerEntityRenderer(TCCrimson.ETHEREAL_SHACKLES.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(TCCrimson.CRIMSON_ORB.get(), GlowingOrbRenderer::new);
    }

    /** The empowered red glow ({@link EmpoweredGlowLayer}) goes on every living renderer. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void glowLayers(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : event.getEntityTypes()) {
            Object renderer = event.getRenderer((EntityType) type);
            if (renderer instanceof LivingEntityRenderer living) {
                living.addLayer(new EmpoweredGlowLayer(living));
            }
        }
        // the Alchemist's belt vials on players wearing its robe
        for (var skin : event.getSkins()) {
            var player = event.getPlayerRenderer(skin);
            if (player != null) {
                player.addLayer(new AlchemistVialsLayer<>(player, event.getContext().getModelSet()));
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void glowState(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier((Class) LivingEntityRenderer.class, (BiConsumer) (Object e, Object s) ->
                EmpoweredGlowLayer.extract((net.minecraft.world.entity.LivingEntity) e,
                        (net.minecraft.client.renderer.entity.state.LivingEntityRenderState) s));
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CrimsonHoundModel.LAYER, CrimsonHoundModel::createLayer);
        event.registerLayerDefinition(CultStandardLayer.LAYER, CultStandardLayer::createLayer);
        event.registerLayerDefinition(HoodEyesLayer.LAYER, HoodEyesLayer::createLayer);
        event.registerLayerDefinition(AlchemistVialsLayer.LAYER, AlchemistVialsLayer::createLayer);
        event.registerLayerDefinition(SummonerVestmentLayer.LAYER, SummonerVestmentLayer::createLayer);
        event.registerLayerDefinition(PraetorVestmentLayer.LAYER, PraetorVestmentLayer::createLayer);
        event.registerLayerDefinition(KnightVestmentLayer.LAYER, KnightVestmentLayer::createLayer);
        event.registerLayerDefinition(CrimsonShadeModel.LAYER, CrimsonShadeModel::createLayer);
        event.registerLayerDefinition(CrimsonKingModel.LAYER, CrimsonKingModel::createLayer);
        event.registerLayerDefinition(CrimsonKingEldritchModel.LAYER, CrimsonKingEldritchModel::createLayer);
        event.registerLayerDefinition(CrimsonInquisitorModel.LAYER, CrimsonInquisitorModel::createLayer);
        event.registerLayerDefinition(CrimsonWardenModel.LAYER, CrimsonWardenModel::createLayer);
        event.registerLayerDefinition(CrimsonHierarchModel.LAYER, CrimsonHierarchModel::createLayer);
    }

    private static void reloads(AddClientReloadListenersEvent event) {
        event.addListener(ThaumaturgicConcilium.id("cult_armour_skins"), (ResourceManagerReloadListener) manager -> CultArmorLayer.clearCache());
    }

    private static void hideChainedHands(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && Chains.isChained(player)) {
            event.setCanceled(true);
        }
    }
}
