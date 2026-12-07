package com.thaumaturgicconcilium.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Every number of a washing soap, kept on the stack as the {@code thaumaturgicconcilium:soap} component so packs and
 * commands can retune a single stack. {@code useTicks} is the longest the scrub may be held, {@code scrubTicks} how long
 * it must be held (the wash comes on the first tick past it), and the chance of the soap's roll is {@code chance}, plus
 * {@code wardBonus} under Warp Ward and {@code pureBonus} while standing in purifying fluid.
 */
public record SoapStats(int useTicks, int scrubTicks, float chance, float wardBonus, float pureBonus, Mode mode) {
    public static final SoapStats ALPHA = new SoapStats(85, 80, 0.50F, 0.25F, 0.25F, Mode.CLEANSE);
    public static final SoapStats BETA = new SoapStats(200, 40, 0.10F, 0.15F, 0.15F, Mode.TRANSMUTE);

    public static final Codec<SoapStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 72000).fieldOf("use_ticks").forGetter(SoapStats::useTicks),
            Codec.intRange(0, 72000).fieldOf("scrub_ticks").forGetter(SoapStats::scrubTicks),
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(SoapStats::chance),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("ward_bonus", 0.0F).forGetter(SoapStats::wardBonus),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("pure_bonus", 0.0F).forGetter(SoapStats::pureBonus),
            Mode.CODEC.fieldOf("mode").forGetter(SoapStats::mode)).apply(i, SoapStats::new));

    public static final StreamCodec<ByteBuf, SoapStats> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SoapStats::useTicks,
            ByteBufCodecs.VAR_INT, SoapStats::scrubTicks,
            ByteBufCodecs.FLOAT, SoapStats::chance,
            ByteBufCodecs.FLOAT, SoapStats::wardBonus,
            ByteBufCodecs.FLOAT, SoapStats::pureBonus,
            ByteBufCodecs.idMapper(i -> Mode.values()[i], Mode::ordinal), SoapStats::mode,
            SoapStats::new);

    /** The roll's chance for a player with or without Warp Ward and purifying fluid, at most 1. */
    public float chanceWith(boolean ward, boolean pure) {
        return Math.min(1.0F, chance + (ward ? wardBonus : 0.0F) + (pure ? pureBonus : 0.0F));
    }

    public SoapStats withChance(float c) {
        return new SoapStats(useTicks, scrubTicks, c, wardBonus, pureBonus, mode);
    }

    /** What a finished wash does. */
    public enum Mode implements StringRepresentable {
        /** Thaumaturge's Sanity Soap wash, then one roll for one more normal warp. */
        CLEANSE,
        /** One roll: one permanent warp becomes two normal warp, or a miss leaves two temporary warp. */
        TRANSMUTE;

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
