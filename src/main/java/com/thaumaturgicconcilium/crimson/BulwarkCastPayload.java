package com.thaumaturgicconcilium.crimson;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: a Crimson Bulwark's empowering cast landed on these cult members (entity ids). The client draws
 * the red flame pouring from its hand to each of them ({@code FlameTrail}); nothing else rides on it.
 */
public record BulwarkCastPayload(int caster, List<Integer> targets) implements CustomPacketPayload {
    public static final Type<BulwarkCastPayload> TYPE = new Type<>(ThaumaturgicConcilium.id("bulwark_cast"));
    public static final StreamCodec<ByteBuf, BulwarkCastPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BulwarkCastPayload::caster,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)), BulwarkCastPayload::targets,
            BulwarkCastPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
