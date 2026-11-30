package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;
import java.util.Optional;

/**
 * Server-to-caster payload: the nearest ore of its kind a held Glimmer or
 * Magnet sensed around its caster, or none in reach, which the palm blob
 * reaches its slimy foot toward.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 * decision slimy-foot-senses-ore-out-to-thirty-two-blocks
 *
 * @param nearest the nearest ore block sensed, empty where none stands in reach
 */
public record OreSensePayload(Optional<BlockPos> nearest) implements CustomPacketPayload {

    /** Payload type ID for registration. */
    public static final Type<OreSensePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Goo.MODID, "ore_sense"));

    /** Stream codec for encoding/decoding. */
    public static final StreamCodec<FriendlyByteBuf, OreSensePayload> STREAM_CODEC =
            StreamCodec.of(OreSensePayload::encode, OreSensePayload::decode);

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(FriendlyByteBuf buf, OreSensePayload payload) {
        buf.writeBoolean(payload.nearest.isPresent());
        payload.nearest.ifPresent(pos -> buf.writeLong(pos.asLong()));
    }

    private static OreSensePayload decode(FriendlyByteBuf buf) {
        return new OreSensePayload(buf.readBoolean() ? Optional.of(BlockPos.of(buf.readLong())) : Optional.empty());
    }
}
