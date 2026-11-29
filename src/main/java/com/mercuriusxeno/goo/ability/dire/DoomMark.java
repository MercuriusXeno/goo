package com.mercuriusxeno.goo.ability.dire;

import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;

/**
 * The doom a mob carries: the game tick it was laid, and the rate and cap of the bonus its next hit deals. Doom
 * lays it, and Dregs lays the same mark; it holds until the mob is struck. Saved with the mob and synced to every
 * client drawing it, which floats Doom's mark over its head.
 * decision doom-makes-the-next-hit-deal-bonus-by-time-doomed
 *
 * @param laidAt    the game tick the mark was laid
 * @param perSecond the bonus each second doomed adds
 * @param cap       the most bonus the mark can grow to
 */
public record DoomMark(long laidAt, float perSecond, float cap) {

    /** No doom: the mob carries none. */
    public static final DoomMark NONE = new DoomMark(0L, 0f, 0f);

    /** Saves the mark with the mob. */
    public static final MapCodec<DoomMark> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.LONG.fieldOf("laid_at").forGetter(DoomMark::laidAt),
            Codec.FLOAT.fieldOf("per_second").forGetter(DoomMark::perSecond),
            Codec.FLOAT.fieldOf("cap").forGetter(DoomMark::cap)
    ).apply(inst, DoomMark::new));

    /** Syncs the mark to the clients drawing the mob. */
    public static final StreamCodec<ByteBuf, DoomMark> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, DoomMark::laidAt,
            ByteBufCodecs.FLOAT, DoomMark::perSecond,
            ByteBufCodecs.FLOAT, DoomMark::cap,
            DoomMark::new);

    /**
     * Lays doom on a mob that carries none, from the current tick; a mob already doomed keeps its first mark.
     * Doom's step and Dregs' cell both lay it here.
     * dregs-is-dires-residual-a-passive-doom
     *
     * @param target    the mob
     * @param perSecond the bonus each second doomed adds
     * @param cap       the most bonus doom can grow to
     */
    public static void layIfAbsent(Entity target, float perSecond, float cap) {
        if (!target.hasData(GooAttachments.DOOMED)) {
            target.setData(GooAttachments.DOOMED, new DoomMark(target.level().getGameTime(), perSecond, cap));
        }
    }

    /**
     * The bonus the mark pays on a hit at a game tick.
     *
     * @param now the game tick of the hit
     * @return the bonus damage
     */
    public float bonusAt(long now) {
        return DoomBonus.of(now - laidAt, perSecond, cap);
    }
}
