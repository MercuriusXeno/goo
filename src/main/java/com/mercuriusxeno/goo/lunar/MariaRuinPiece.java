package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.registry.GooStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * One eldritch ruin of maria, laid from its design in eldritch ground's building parts round its origin on the ground's
 * top, turned to face its front, the way eldritch ground lays its buildings: tech stood switched on, its footing filled
 * in breccia under its floor. An outpost's and a buried ruin's cache rolls the lunar ruin table; a lone building's
 * rolls its city's small cache table, as it would standing in the city.
 * decision maria-ruins-come-as-outpost-lone-building-buried-and-road-marker
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class MariaRuinPiece extends StructurePiece {

    /** The ruin table an outpost's or a buried ruin's cache rolls. */
    public static final ResourceKey<LootTable> RUIN_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "chests/lunar_ruin"));
    private static final String KIND = "Kind";
    private static final String ORIGIN_X = "OX";
    private static final String GROUND_Y = "OY";
    private static final String ORIGIN_Z = "OZ";
    private static final String FRONT = "Front";
    private static final String SEED = "Seed";

    private final MariaSite kind;
    private final BlockPos origin;
    private final Direction front;
    private final long seed;

    /**
     * A ruin round its origin.
     *
     * @param kind   the ruin
     * @param origin its origin, the ground's top block at its centre
     * @param front  the way its front faces: a road marker's road runs that way
     * @param seed   its seed, which draws and dresses it
     */
    public MariaRuinPiece(MariaSite kind, BlockPos origin, Direction front, long seed) {
        super(GooStructures.MARIA_RUIN_PIECE.get(), 0,
                EldritchBuildingPiece.boxOf(MariaRuins.turned(kind, front, seed), origin));
        this.kind = kind;
        this.origin = origin.immutable();
        this.front = front;
        this.seed = seed;
    }

    /**
     * A ruin read back from its saved tag.
     *
     * @param tag the saved tag
     */
    public MariaRuinPiece(CompoundTag tag) {
        super(GooStructures.MARIA_RUIN_PIECE.get(), tag);
        this.kind = MariaSite.values()[tag.getIntOr(KIND, 0)];
        this.origin = new BlockPos(tag.getIntOr(ORIGIN_X, 0), tag.getIntOr(GROUND_Y, 0), tag.getIntOr(ORIGIN_Z, 0));
        this.front = Direction.from2DDataValue(tag.getIntOr(FRONT, 0));
        this.seed = tag.getLongOr(SEED, 0L);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt(KIND, kind.ordinal());
        tag.putInt(ORIGIN_X, origin.getX());
        tag.putInt(GROUND_Y, origin.getY());
        tag.putInt(ORIGIN_Z, origin.getZ());
        tag.putInt(FRONT, front.get2DDataValue());
        tag.putLong(SEED, seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos referencePos) {
        BuildingLook look = BuildingLook.of(seed);
        EldritchBuildingPiece.lay(level, chunkBox, origin, MariaRuins.turned(kind, front, seed),
                new EldritchBuildingPiece.Dressing(look, EldritchBuildingPiece.stateOf(EldritchBuildings.Part.BRECCIA,
                        look), kind == MariaSite.RUIN_LONE ? EldritchBuildingPiece.CACHE_LOOT : RUIN_LOOT), random);
    }
}
