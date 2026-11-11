package io.github.jes5199.luckyblockfight;

import java.util.Optional;
import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Tells every player whose face goes on each ball. Empty means that side stays yellow. */
public record FacesPayload(Optional<UUID> ball1, Optional<UUID> ball2) implements CustomPacketPayload {
    public static final Type<FacesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(LuckyBlockFight.MODID, "faces"));

    public static final StreamCodec<ByteBuf, FacesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), FacesPayload::ball1,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), FacesPayload::ball2,
            FacesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
