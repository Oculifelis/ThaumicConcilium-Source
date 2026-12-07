package com.thaumaturgicconcilium.cult.item;

import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.api.research.TTResearchCategories;
import com.leclowndu93150.thaumaturge.api.warp.IPlayerWarp;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * NCR's Scribing Tools of Knowledge, of Sanitation and Primordial: scribing tools (tag {@code thaumaturge:scribing_tools},
 * so the research table writes with them) that, once their ink is all spent on research, can be used up for a reward.
 * Knowledge: some observation and theory in random categories, and a chance of a curiosity. Sanitation: takes away
 * some warp and wards against it for 20 minutes. Primordial does both, more strongly, wards for an hour, and refills
 * itself instead of running dry. Knowledge and Sanitation are spent ("dry") after one use until refilled with ink.
 * The Technomancer's tools give no reward: they hold vis (charged like any Thaumaturge charge item) and turn it back
 * into ink, one drop a second.
 */
public class ScribingToolsItem extends Item {
    public enum Kind { KNOWLEDGE, SANITATION, PRIMORDIAL, TECHNOMANCER }

    private static final List<ResourceKey<IResearchCategory>> CATEGORIES = List.of(TTResearchCategories.BASICS,
            TTResearchCategories.AUROMANCY, TTResearchCategories.ALCHEMY, TTResearchCategories.ARTIFICE,
            TTResearchCategories.INFUSION, TTResearchCategories.GOLEMANCY, TTResearchCategories.ELDRITCH);

    private final Kind kind;

    public ScribingToolsItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    /** Knowledge and Sanitation tools are spent once their reward is taken: glint off, marked dry, until refilled. */
    private static boolean spent(ItemStack stack) {
        return Boolean.FALSE.equals(stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, net.minecraft.world.entity.Entity entity,
                              net.minecraft.world.entity.EquipmentSlot slot) {
        if (kind == Kind.TECHNOMANCER) {
            if (stack.isDamaged() && level.getGameTime() % 20 == 0 && entity instanceof LivingEntity living
                    && RechargeAccess.consumeCharge(stack, living, 1)) {
                stack.setDamageValue(stack.getDamageValue() - 1);
            }
            return;
        }
        // a refilled tool (damage below max) is no longer spent
        if (stack.getDamageValue() < stack.getMaxDamage() && stack.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)) {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return kind != Kind.TECHNOMANCER && stack.getDamageValue() >= stack.getMaxDamage() && !spent(stack) || super.isFoil(stack);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind == Kind.TECHNOMANCER || stack.getDamageValue() < stack.getMaxDamage() || spent(stack)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer sp && level instanceof ServerLevel server) {
            RandomSource random = sp.getRandom();
            if (kind != Kind.SANITATION) {
                knowledge(sp, random, kind == Kind.PRIMORDIAL);
                double chance = kind == Kind.PRIMORDIAL ? 0.25 : 0.1;
                if (random.nextDouble() <= chance) {
                    Item curio = kind == Kind.PRIMORDIAL
                            ? (random.nextBoolean() ? TTItems.CURIO_ELDRITCH.get() : TTItems.CURIO_TWISTED.get())
                            : (random.nextBoolean() ? TTItems.CURIO_ARCANE.get() : TTItems.CURIO_KNOWLEDGE.get());
                    sp.spawnAtLocation(server, new ItemStack(curio));
                }
            }
            if (kind != Kind.KNOWLEDGE) {
                IPlayerWarp warp = WarpHelper.getWarp(sp);
                boolean primordial = kind == Kind.PRIMORDIAL;
                int normal = warp.get(WarpType.NORMAL);
                warp.reduce(WarpType.NORMAL, normal > (primordial ? 10 : 3) ? (primordial ? 10 : 3) : Math.min(1, normal));
                int temporary = warp.get(WarpType.TEMPORARY);
                warp.reduce(WarpType.TEMPORARY, primordial ? temporary : temporary > 5 ? 5 : Math.min(1, temporary));
                sp.addEffect(new MobEffectInstance(TTMobEffects.WARP_WARD, (primordial ? 60 : 20) * 1200, 0, false, false));
            }
            server.sendParticles(kind == Kind.SANITATION ? ParticleTypes.BUBBLE_POP : ParticleTypes.WITCH,
                    sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.6, 0.8, 0.6, 0.02);
            sp.sendOverlayMessage(Component.translatable("message.thaumaturgicconcilium.scribing_tools." + kind.name().toLowerCase())
                    .withStyle(ChatFormatting.DARK_PURPLE));
            if (kind == Kind.PRIMORDIAL) {
                stack.setDamageValue(0);
            } else {
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 0.8F);
        player.swing(hand);
        return InteractionResult.SUCCESS;
    }

    /** NCR: a third to a half of a full point of each kind (the primordial tools: a half to a whole), random categories. */
    static void knowledge(ServerPlayer player, RandomSource random, boolean strong) {
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        for (KnowledgeType type : KnowledgeType.values()) {
            int full = type.progression();
            int amount = strong ? Mth.nextInt(random, full / 2, full) : Mth.nextInt(random, full / 3, full / 2);
            knowledge.addKnowledge(type, CATEGORIES.get(random.nextInt(CATEGORIES.size())), amount);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (kind != Kind.TECHNOMANCER && stack.getDamageValue() >= stack.getMaxDamage()) {
            tooltip.accept(spent(stack)
                    ? Component.translatable("tooltip.thaumaturgicconcilium.scribing_tools.inactive").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY)
                    : Component.translatable("tooltip.thaumaturgicconcilium.scribing_tools.active").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
