package com.thaumaturgicconcilium.cult.client;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import com.thaumaturgicconcilium.cult.enchant.CREnchantments;
import com.thaumaturgicconcilium.cult.enchant.Chameleon;
import com.leclowndu93150.thaumaturge.client.model.TTModelsHandlers;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client-only registration. The Crimson Archer is drawn with Thaumaturge's own cultist renderer. */
@EventBusSubscriber(modid = CultContent.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CRClient {
    /** Swaps the held Chameleon tool to its next set of enchantments (NCR's key, unbound there; G here). */
    /** Concilium's own key category (registered there). */
    public static final String CATEGORY = com.thaumaturgicconcilium.boss.client.TCBossesClient.CATEGORY;
    static final KeyMapping CHAMELEON_KEY = new KeyMapping("key.thaumaturgicconcilium.chameleon", InputConstants.KEY_G, CATEGORY);

    private CRClient() {
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CRRegistry.OVERGROWN_TAINTACLE.get(), OvergrownTaintacleRenderer::new);
    }

    /** The band shows its kind like Thaumaturge's charm does, from the same item property. */
    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(CRRegistry.VERDANT_BAND.get(), TTModelsHandlers.VERDANT_TYPE_PROPERTY_ID,
                (stack, level, entity, seed) -> stack.getOrDefault(TTDataComponents.VERDANT_TYPE.get(), 0)));
    }

    @SubscribeEvent
    static void keys(RegisterKeyMappingsEvent event) {
        event.register(CHAMELEON_KEY);
    }

    /** Game-bus client events: the Chameleon key and its tooltip line. */
    @EventBusSubscriber(modid = CultContent.MODID, value = Dist.CLIENT)
    static final class Game {
        private Game() {
        }

        @SubscribeEvent
        static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            while (CHAMELEON_KEY.consumeClick()) {
                if (mc.player != null && CREnchantments.level(mc.player.level(), CREnchantments.CHAMELEON, mc.player.getMainHandItem()) > 0) {
                    PacketDistributor.sendToServer(Chameleon.CyclePayload.INSTANCE);
                }
            }
        }

        @SubscribeEvent
        static void tooltip(ItemTooltipEvent event) {
            if (event.getEntity() == null) {
                return;
            }
            int level = CREnchantments.level(event.getEntity().level(), CREnchantments.CHAMELEON, event.getItemStack());
            if (level > 0) {
                Chameleon.Sets sets = event.getItemStack().getOrDefault(CRRegistry.CHAMELEON_SETS.get(), Chameleon.Sets.EMPTY);
                event.getToolTip().add(Component.translatable("tooltip.thaumaturgicconcilium.chameleon",
                        Math.floorMod(sets.current(), level + 1) + 1, level + 1, CHAMELEON_KEY.getTranslatedKeyMessage())
                        .withStyle(ChatFormatting.DARK_PURPLE));
            }
        }
    }
}
