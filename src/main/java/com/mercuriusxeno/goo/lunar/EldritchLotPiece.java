package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterialBlock;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Area;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Building;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Path;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import java.util.List;

/**
 * The street round one building of eldritch ground's city: a road of alien tile laid in the ground's top round the edge
 * of the building's area, the paths joining its door to that road, and broken stretches of plain alien wall standing a
 * block in from the road. Neighbouring areas share their edges, so their roads meet as one street, and every building
 * reaches its neighbours by road. The road is cut from the city's one family, a building's walls from a family its seed
 * draws.
 * decision eldritch-walls-and-roads-link-the-buildings-into-one-city
 * decision buildings-place-material-families-by-design-never-by-roll
 */
public final class EldritchLotPiece extends StructurePiece {

    /** A wall stretch runs four blocks along the wall line before the next is drawn. */
    static final int STRETCH = 4;
    /** Two stretches in three stand; the third lies broken away. */
    private static final int STRETCH_ODDS = 3;
    /** A standing stretch rises one or two blocks over the ground. */
    private static final int TALLEST_WALL = 2;
    /** How far over and under its building's ground the street's box reaches. */
    private static final int REACH_UP_DOWN = 16;
    private static final long WALL_FAMILY = 0x7F4A7C159E3779B9L;
    private static final long STRETCHES = 0x27D4EB2F165667C5L;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS;
    private static final String VARIETAL = "Varietal";
    private static final String ORIGIN_X = "OX";
    private static final String ORIGIN_Z = "OZ";
    private static final String MIN_X = "AX0";
    private static final String MIN_Z = "AZ0";
    private static final String MAX_X = "AX1";
    private static final String MAX_Z = "AZ1";
    private static final String DOOR = "Door";
    private static final String SEED = "Seed";
    private static final String SPAN = "Span";
    private static final String ROAD = "Road";

    private final Building building;
    private final AlienMaterial road;

    /**
     * The street round a building.
     *
     * @param building the building
     * @param groundY  the top of its ground at its origin
     * @param road     the family the city's roads are cut from
     */
    public EldritchLotPiece(Building building, int groundY, AlienMaterial road) {
        super(GooStructures.ELDRITCH_LOT_PIECE.get(), 0, new BoundingBox(building.area().minX(),
                groundY - REACH_UP_DOWN, building.area().minZ(), building.area().maxX(), groundY + REACH_UP_DOWN,
                building.area().maxZ()));
        this.building = building;
        this.road = road;
    }

    /**
     * A street read back from its saved tag.
     *
     * @param tag the saved tag
     */
    public EldritchLotPiece(CompoundTag tag) {
        super(GooStructures.ELDRITCH_LOT_PIECE.get(), tag);
        Area area = new Area(tag.getIntOr(MIN_X, 0), tag.getIntOr(MIN_Z, 0), tag.getIntOr(MAX_X, 0),
                tag.getIntOr(MAX_Z, 0));
        this.building = new Building(BuildingVarietal.values()[tag.getIntOr(VARIETAL, 0)], tag.getIntOr(ORIGIN_X, 0),
                tag.getIntOr(ORIGIN_Z, 0), area, Direction.from2DDataValue(tag.getIntOr(DOOR, 0)),
                tag.getLongOr(SEED, 0L), tag.getIntOr(SPAN, 1));
        this.road = AlienMaterial.values()[tag.getIntOr(ROAD, 0)];
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt(VARIETAL, building.varietal().ordinal());
        tag.putInt(ORIGIN_X, building.originX());
        tag.putInt(ORIGIN_Z, building.originZ());
        tag.putInt(MIN_X, building.area().minX());
        tag.putInt(MIN_Z, building.area().minZ());
        tag.putInt(MAX_X, building.area().maxX());
        tag.putInt(MAX_Z, building.area().maxZ());
        tag.putInt(DOOR, building.door().get2DDataValue());
        tag.putLong(SEED, building.seed());
        tag.putInt(SPAN, building.span());
        tag.putInt(ROAD, road.ordinal());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos referencePos) {
        Area area = building.area();
        List<Path> paths = building.paths();
        BlockState tile = GooBlocks.ALIEN_TILE.get().defaultBlockState().setValue(AlienMaterialBlock.MATERIAL, road);
        BlockState wall = GooBlocks.ALIEN_STONE.get().defaultBlockState().setValue(AlienMaterialBlock.MATERIAL,
                wallFamily(building.seed()));
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = Math.max(area.minX(), chunkBox.minX()); x <= Math.min(area.maxX(), chunkBox.maxX()); x++) {
            for (int z = Math.max(area.minZ(), chunkBox.minZ()); z <= Math.min(area.maxZ(), chunkBox.maxZ()); z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (isRoad(area, paths, x, z)) {
                    level.setBlock(at.set(x, top, z), tile, PLACE_FLAGS);
                } else if (area.onWallLine(x, z)) {
                    for (int rise = 1; rise <= wallHeight(building.seed(), x, z); rise++) {
                        level.setBlock(at.set(x, top + rise, z), wall, PLACE_FLAGS);
                    }
                }
            }
        }
        EldritchGateways.kindFor(building).ifPresent(kind -> {
            EldritchGateways.Span span = EldritchGateways.spanFor(building);
            layGateway(level, chunkBox, new BlockPos(span.x(), getBoundingBox().minY() + REACH_UP_DOWN, span.z()), kind,
                    span.alongX(), BuildingLook.of(building.seed()));
        });
    }

    /**
     * Lays a gateway over a road at its span's cell, its legs filled down to the ground under them; the lab's lunar
     * gallery lays its gateways through it.
     * decision eldritch-gateways-come-as-plain-tech-and-broken
     *
     * @param level    the level being built in
     * @param chunkBox the chunk being built
     * @param at       the span's cell on its building's ground
     * @param kind     the gateway
     * @param alongX   whether the arch runs along x
     * @param look     the look its alien blocks are cut in
     */
    public static void layGateway(WorldGenLevel level, BoundingBox chunkBox, BlockPos at,
            EldritchGateways.Kind kind, boolean alongX, BuildingLook look) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (EldritchBuildings.Block block : EldritchGateways.laid(kind, alongX)) {
            cell.set(at.getX() + block.dx(), at.getY() + block.dy(), at.getZ() + block.dz());
            if (!chunkBox.isInside(cell)) {
                continue;
            }
            BlockState state = EldritchBuildingPiece.stateOf(block.part(), look);
            if (EldritchBuildingPiece.isTech(block.part())) {
                AlienTech.stand(level, cell, state, PLACE_FLAGS);
            } else {
                level.setBlock(cell, state, PLACE_FLAGS);
            }
            if (block.dy() == 1) {
                fillDown(level, chunkBox, cell.mutable(), footingUnder(block.part(), look));
            }
        }
    }

    /**
     * What a gateway's block on its lowest course is filled down to the ground in: a pillar carries on as pillar, and
     * every other block stands on filler stone, so no tile or glyph stacks on another.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param part the block's part
     * @param look the look its alien blocks are cut in
     * @return the block filled under it
     */
    private static BlockState footingUnder(EldritchBuildings.Part part, BuildingLook look) {
        return EldritchBuildingPiece.stateOf(part == EldritchBuildings.Part.PILLAR ? part : EldritchBuildings.Part.WALL,
                look);
    }

    private static void fillDown(WorldGenLevel level, BoundingBox chunkBox, BlockPos.MutableBlockPos below,
            BlockState state) {
        for (int depth = 0; depth < EldritchGateways.LEG_TOP; depth++) {
            below.move(Direction.DOWN);
            if (!chunkBox.isInside(below) || !level.getBlockState(below).canBeReplaced()) {
                return;
            }
            level.setBlock(below, state, PLACE_FLAGS);
        }
    }

    /**
     * Whether a column of an area is road: its edge, or a path from its building's door.
     *
     * @param area  the area
     * @param paths its building's paths
     * @param x     the column's x
     * @param z     the column's z
     * @return true on the road
     */
    static boolean isRoad(Area area, List<Path> paths, int x, int z) {
        return area.onEdge(x, z) || paths.stream().anyMatch(path -> path.holds(x, z));
    }

    /**
     * How tall the wall stands on a column of the wall line: its stretch's roll leaves two stretches in three standing
     * one or two blocks high, the third broken away to nothing.
     *
     * @param seed the building's seed
     * @param x    the column's x
     * @param z    the column's z
     * @return the wall's height over the ground, zero where it lies broken away
     */
    static int wallHeight(long seed, int x, int z) {
        long roll = EldritchCityPlan.mix(seed ^ STRETCHES, Math.floorDiv(x, STRETCH), Math.floorDiv(z, STRETCH));
        if (Math.floorMod(roll, (long) STRETCH_ODDS) == 0) {
            return 0;
        }
        return 1 + (int) Math.floorMod(roll >>> Integer.SIZE, (long) TALLEST_WALL);
    }

    /**
     * The family a building's walls are cut from, drawn from its seed.
     *
     * @param seed the building's seed
     * @return the family
     */
    static AlienMaterial wallFamily(long seed) {
        AlienMaterial[] families = AlienMaterial.values();
        return families[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ WALL_FAMILY, 0, 0), (long) families.length)];
    }
}
