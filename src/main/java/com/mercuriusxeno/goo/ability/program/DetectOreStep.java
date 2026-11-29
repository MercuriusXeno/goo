package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.crystal.OreSource;
import com.mercuriusxeno.goo.ability.crystal.OreVeins;
import com.mercuriusxeno.goo.network.EntityVisuals;
import com.mercuriusxeno.goo.network.OreRevealPayload;
import com.mercuriusxeno.goo.network.OreSensePayload;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Glimmer's and Magnet's ore sense: while held it finds the nearest ore of
 * its tag within its radius of the caster and sends the caster that block,
 * which the palm blob reaches its slimy foot toward, and reveals every vein
 * within {@value #REVEAL_REACH} blocks to show through walls. It sends no sweep. A sense walks
 * the whole sphere, so it runs on the press and every half second of the
 * hold rather than every tick, each walk reading no block of a section whose
 * palette holds none of the tag's ore:
 * {@code detect_ore tag=goo:gem_ores goo=crystal radius=32 life=100}.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 * decision slimy-foot-senses-ore-out-to-thirty-two-blocks
 * decision ore-shows-through-blocks-out-to-eight
 * decision glitter-sphere-icons-gem-ore-groups
 *
 * @param tag    the block tag the sense finds
 * @param goo    the goo type whose color the revealed ore glows in
 * @param radius the radius in blocks the sense reaches
 * @param life   ticks each vein's ore shows through walls once revealed
 */
public record DetectOreStep(TagKey<Block> tag, ResourceKey<GooTypeDefinition> goo, int radius, int life)
        implements Step, TakesNoEntity {

    /** Held ticks from one sense of the ore around the caster to the next: half a second. */
    public static final int SENSE_EVERY = 10;
    /**
     * Blocks from the caster the revealed ore shows through walls out to,
     * its own number beside the radius the foot senses out to.
     * decision ore-shows-through-blocks-out-to-eight
     */
    public static final int REVEAL_REACH = 8;
    private static final String NAME = "detect_ore";

    /** Codec for the step's params. */
    public static final MapCodec<DetectOreStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            TagKey.codec(Registries.BLOCK).fieldOf("tag").forGetter(DetectOreStep::tag),
            GooTypes.ID_CODEC.fieldOf("goo").forGetter(DetectOreStep::goo),
            Codec.INT.fieldOf("radius").forGetter(DetectOreStep::radius),
            Codec.INT.fieldOf("life").forGetter(DetectOreStep::life)
    ).apply(inst, DetectOreStep::new));

    /** The registered type. */
    public static final StepType<DetectOreStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<DetectOreStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        int held = context.hostAs(ChannelHost.class).channelAim().map(ChannelAim::held)
                .orElse(ChannelAim.FIRST_TICK);
        if (held < ChannelAim.FIRST_TICK) {
            return true;
        }
        LivingEntity caster = context.hostAs(TargetHost.class).target();
        heldTick(caster.getUUID(), held, caster.position(), new LevelOres(caster.level(), tag),
                payload -> EntityVisuals.sendToSelf(caster, payload));
        return true;
    }

    /**
     * The nearest ore a sense found and the veins it reveals.
     *
     * @param nearest the nearest ore block within the radius, empty where none stands
     * @param reveal  the veins within the radius, to show through walls
     */
    public record Sense(Optional<BlockPos> nearest, OreRevealPayload reveal) {
    }

    /**
     * One held tick of the sense around a caster: on the press and every
     * {@value #SENSE_EVERY} ticks after, it sends the caster the nearest ore
     * and, where any stands in reach, the veins revealed.
     *
     * @param casterId the caster
     * @param held     the hold's age, 1 on the press
     * @param casterAt where the caster stands
     * @param ores     the ore around the caster
     * @param send     sends a payload to the caster's client
     */
    public void heldTick(UUID casterId, int held, Vec3 casterAt, OreSource ores, Consumer<CustomPacketPayload> send) {
        if ((held - ChannelAim.FIRST_TICK) % SENSE_EVERY != 0) {
            return;
        }
        Sense sense = senseAt(ores, casterAt);
        OreSensePayload sensed = new OreSensePayload(sense.nearest());
        SentOreSenses.SERVER.sent(casterId, sensed);
        send.accept(sensed);
        if (!sense.reveal().veins().isEmpty()) {
            send.accept(sense.reveal());
        }
    }

    /**
     * The sense around a caster over the ore a level holds.
     *
     * @param level    the level the sense walks
     * @param casterAt where the caster stands
     * @return the nearest ore and the veins revealed
     */
    public Sense senseAt(Level level, Vec3 casterAt) {
        return senseAt(new LevelOres(level, tag), casterAt);
    }

    /**
     * The sense around a caster: the ore block within the radius nearest
     * the caster's block, and every vein within the reveal's reach of it.
     *
     * @param ores     the ore around the caster
     * @param casterAt where the caster stands
     * @return the nearest ore and the veins revealed
     */
    public Sense senseAt(OreSource ores, Vec3 casterAt) {
        BlockPos center = BlockPos.containing(casterAt);
        return HeldSweepSections.profiled(HeldSweepSections.ORE_WALK, () -> {
            Optional<BlockPos> nearest = veinsWithin(center, radius, ores).stream()
                    .flatMap(vein -> vein.blocks().stream())
                    .min(Comparator.comparingDouble(block -> block.distSqr(center)));
            // decision ore-glow-takes-the-casting-goos-color
            return new Sense(nearest, new OreRevealPayload(veinsWithin(center, REVEAL_REACH, ores), life, goo));
        });
    }

    private static List<OreVeins.Vein> veinsWithin(BlockPos center, int reach, OreSource ores) {
        return OreVeins.firstReachedIn(center, 0, reach, reach, ores);
    }

    /**
     * The tag's ore as a level holds it: a section's palette answers
     * whether it may hold any, so the walk reads no block of a section of
     * stone or air alone; a chunk not loaded is read block by block, as the
     * level reads it.
     * decision diagnose-and-correct-the-lag-on-four-sense-abilities
     *
     * @param level the level the sense walks
     * @param tag   the block tag the sense finds
     */
    record LevelOres(Level level, TagKey<Block> tag) implements OreSource {

        @Override
        public @Nullable Identifier oreAt(BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.is(tag) ? BuiltInRegistries.BLOCK.getKey(state.getBlock()) : null;
        }

        @Override
        public boolean mayHoldOre(int sectionX, int sectionY, int sectionZ) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(sectionX, sectionZ);
            if (chunk == null) {
                return true;
            }
            if (sectionY < chunk.getMinSectionY() || sectionY > chunk.getMaxSectionY()) {
                return false;
            }
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
            return !section.hasOnlyAir() && section.getStates().maybeHas(state -> state.is(tag));
        }
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.empty();
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.CHANNEL, HostCapability.TARGET);
    }
}
