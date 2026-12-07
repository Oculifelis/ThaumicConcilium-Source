package com.thaumaturgicconcilium.cult.enchant;

import com.thaumaturgicconcilium.cult.CRRegistry;
import com.thaumaturgicconcilium.cult.CultContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Chameleon: a tool holds its level + 1 sets of enchantments and the Chameleon key swaps the held tool to the next
 * set. The sets live in the {@code thaumaturgicconcilium:chameleon} component; the enchantments tagged
 * {@code thaumaturgicconcilium:chameleon_kept} (Chameleon itself, Beheading, Vis Attunement) stay on through every swap.
 */
public final class Chameleon {
    /** The set the tool wears now, and every set it has stored (the worn one's entry is stale until swapped out). */
    public record Sets(int current, List<ItemEnchantments> sets) {
        public static final Sets EMPTY = new Sets(0, List.of());
        public static final Codec<Sets> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("current").forGetter(Sets::current),
                ItemEnchantments.CODEC.listOf().fieldOf("sets").forGetter(Sets::sets))
                .apply(i, Sets::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sets> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sets::current,
                ItemEnchantments.STREAM_CODEC.apply(ByteBufCodecs.list()), Sets::sets,
                Sets::new);
    }

    /** The Chameleon key was pressed. */
    public record CyclePayload() implements CustomPacketPayload {
        public static final CyclePayload INSTANCE = new CyclePayload();
        public static final Type<CyclePayload> TYPE = new Type<>(CultContent.id("chameleon_cycle"));
        public static final StreamCodec<ByteBuf, CyclePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private Chameleon() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(CyclePayload.TYPE, CyclePayload.STREAM_CODEC, (payload, ctx) -> cycle(ctx));
    }

    private static void cycle(IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        int level = CREnchantments.level(player.level(), CREnchantments.CHAMELEON, stack);
        if (level <= 0) {
            return;
        }
        int count = level + 1;
        Sets sets = stack.getOrDefault(CRRegistry.CHAMELEON_SETS.get(), Sets.EMPTY);
        List<ItemEnchantments> stored = new ArrayList<>(sets.sets());
        while (stored.size() < count) {
            stored.add(ItemEnchantments.EMPTY);
        }
        int current = Math.floorMod(sets.current(), count);

        // take the swappable enchantments off and file them under the current set
        ItemEnchantments.Mutable worn = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(stack));
        ItemEnchantments.Mutable kept = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        worn.removeIf(h -> {
            if (h.is(CREnchantments.CHAMELEON_KEPT)) {
                kept.set(h, worn.getLevel(h));
                return true;
            }
            return false;
        });
        stored.set(current, worn.toImmutable());

        int next = (current + 1) % count;
        ItemEnchantments.Mutable out = new ItemEnchantments.Mutable(stored.get(next));
        for (Holder<Enchantment> h : kept.keySet()) {
            out.set(h, kept.getLevel(h));
        }
        EnchantmentHelper.setEnchantments(stack, out.toImmutable());
        stack.set(CRRegistry.CHAMELEON_SETS.get(), new Sets(next, List.copyOf(stored)));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
        player.displayClientMessage(Component.translatable("message.thaumaturgicconcilium.chameleon", next + 1, count), true);
    }
}
