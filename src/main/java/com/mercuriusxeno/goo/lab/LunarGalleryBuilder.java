package com.mercuriusxeno.goo.lab;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.lab.GalleryExhibit.BasinRuin;
import com.mercuriusxeno.goo.lab.GalleryExhibit.CityBuilding;
import com.mercuriusxeno.goo.lab.GalleryExhibit.Gateway;
import com.mercuriusxeno.goo.lab.GalleryExhibit.Landmark;
import com.mercuriusxeno.goo.lab.GalleryExhibit.MariaFormation;
import com.mercuriusxeno.goo.lab.GalleryExhibit.OnMaria;
import com.mercuriusxeno.goo.lab.GalleryExhibit.RuinField;
import com.mercuriusxeno.goo.lab.GalleryExhibit.WarrenRuin;
import com.mercuriusxeno.goo.lunar.BuildingLook;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchBuildings;
import com.mercuriusxeno.goo.lunar.EldritchGateways;
import com.mercuriusxeno.goo.lunar.EldritchLotPiece;
import com.mercuriusxeno.goo.lunar.EldritchRuinFieldFeature;
import com.mercuriusxeno.goo.lunar.LandmarkStructure;
import com.mercuriusxeno.goo.lunar.MariaFormationFeature;
import com.mercuriusxeno.goo.lunar.MariaFormations;
import com.mercuriusxeno.goo.lunar.MariaSitePlan;
import com.mercuriusxeno.goo.lunar.MariaSiteStructure;
import com.mercuriusxeno.goo.lunar.RuinFields;
import com.mercuriusxeno.goo.lunar.RuinLook;
import com.mercuriusxeno.goo.lunar.WarrenRuinFeature;
import com.mercuriusxeno.goo.lunar.WarrenRuinShapes.Part;
import com.mercuriusxeno.goo.lunar.WarrenRuinShapes.Placement;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the lunar gallery in goo:lunar: clears its footprint, lays its pad with each plot floored in its entry's
 * ground, places each entry's exhibit the way generation places it, and stands each plot's sign. A build clears what
 * stood first, so {@code /goo lab rebuild} rebuilds the gallery from the current list through it.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 */
public final class LunarGalleryBuilder {

    /** Pad and sign flags: tell clients, wake no neighbour. */
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS;
    /** A maria ruin in the gallery faces south, a road marker's road running down its plot. */
    private static final Direction GALLERY_FRONT = Direction.SOUTH;
    /** The sign, its text facing the walkway south of its plot. */
    private static final String SIGN_BLOCK = "minecraft:oak_sign[rotation=0]";
    /** How far the basin ruin's jigsaw start sinks its piece under the surface: lunar_ruin.json's start_height. */
    private static final int RUIN_SINK = 4;
    /** A ruin's size halved finds its centre. */
    private static final int HALVES = 2;
    private static final ResourceKey<StructureTemplatePool> RUIN_POOL = ResourceKey.create(Registries.TEMPLATE_POOL,
            Identifier.parse(BasinRuin.STRUCTURE));
    private static final String NO_RUIN_TEMPLATE = "Pool goo:lunar_ruin holds no element for ";
    private static final String NOT_ELDRITCH = "The lunar gallery places no eldritch exhibit as ";
    private static final String NOT_A_LANDMARK = "The lunar gallery places landmark structures alone, not ";

    private LunarGalleryBuilder() {
    }

    /**
     * Answers the world position of the gallery's origin, its pad's top at the first plot's corner.
     *
     * @return the origin
     */
    public static BlockPos worldOrigin() {
        LabOffset origin = LunarGallery.WORLD_ORIGIN;
        return new BlockPos(origin.x(), origin.y(), origin.z());
    }

    /**
     * Answers the gallery's plots, laid from the current list.
     *
     * @return the plots
     */
    public static List<GalleryPlot> plots() {
        return LunarGallery.plots(LunarGallery.entries());
    }

    /**
     * Answers whether a gallery stands: its first plot's sign holds a sign block.
     *
     * @param lunar goo:lunar
     * @return true when the first plot's sign stands
     */
    public static boolean stands(ServerLevel lunar) {
        return lunar.getBlockState(LabBuilder.worldPos(worldOrigin(), plots().getFirst().sign())).getBlock()
                instanceof SignBlock;
    }

    /**
     * Clears the gallery's footprint and builds the gallery from the current list.
     *
     * @param lunar goo:lunar
     * @return the plots built
     * @throws CommandSyntaxException when a floor or sign state does not parse
     */
    public static List<GalleryPlot> build(ServerLevel lunar) throws CommandSyntaxException {
        BlockPos origin = worldOrigin();
        List<GalleryPlot> plots = plots();
        LabBuilder.clear(lunar, origin, LunarGallery.bounds(plots));
        HolderLookup<Block> blocks = lunar.registryAccess().lookupOrThrow(Registries.BLOCK);
        layPad(lunar, origin, plots, blocks);
        for (int index = 0; index < plots.size(); index++) {
            GalleryPlot plot = plots.get(index);
            place(lunar, origin, plot, RandomSource.create(index));
            standSign(lunar, LabBuilder.worldPos(origin, plot.sign()), plot.entry().sign(), blocks);
        }
        layLabPad(lunar, blocks);
        holdUntilLit(lunar, origin, LunarGallery.bounds(plots));
        return plots;
    }

    /**
     * Holds every chunk of the gallery's footprint loaded until the light engine has worked through the blocks the build
     * set there, then marks it unsaved, so its next save stores that light, and lets it go. The pad alone sets hundreds
     * of thousands of blocks, whose relight runs well past the moment a chunk built with no player in goo:lunar
     * unloads; a chunk saved before its relight keeps the gallery's sections unlit, and they draw pitch black once a
     * player arrives.
     * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
     *
     * @param lunar  goo:lunar
     * @param origin the gallery's origin
     * @param bounds the gallery's footprint, in offsets from its origin
     */
    private static void holdUntilLit(ServerLevel lunar, BlockPos origin, LabBox bounds) {
        ChunkPos.rangeClosed(ChunkPos.containing(LabBuilder.worldPos(origin, bounds.min())),
                ChunkPos.containing(LabBuilder.worldPos(origin, bounds.max()))).forEach(chunk -> {
                    lunar.getChunkSource().addTicketWithRadius(TicketType.FORCED, chunk, 0);
                    lunar.getChunkSource().getLightEngine().waitForPendingTasks(chunk.x(), chunk.z())
                            .thenRunAsync(() -> releaseLit(lunar, chunk), lunar.getServer());
                });
    }

    /**
     * Marks a gallery chunk whose relight has run unsaved, so its next save stores the light, sends that light to every
     * player who holds the chunk, who would otherwise keep it black until they left and came back, and drops the ticket
     * that held it. A server stopping drops every ticket itself while it runs its queued tasks, and a ticket this
     * release dropped in that loop broke the stop's walk over the tickets, so a stopping server keeps its tickets.
     *
     * @param lunar goo:lunar
     * @param chunk the chunk
     */
    private static void releaseLit(ServerLevel lunar, ChunkPos chunk) {
        LevelChunk lit = lunar.getChunkSource().getChunkNow(chunk.x(), chunk.z());
        if (lit != null) {
            lit.markUnsaved();
            ClientboundLightUpdatePacket relit = new ClientboundLightUpdatePacket(chunk, lunar.getLightEngine(), null,
                    null);
            lunar.getChunkSource().chunkMap.getPlayers(chunk, false).forEach(player -> player.connection.send(relit));
        }
        if (lunar.getServer().isRunning()) {
            lunar.getChunkSource().removeTicketWithRadius(TicketType.FORCED, chunk, 0);
        }
    }

    /**
     * Lays the pad back to the lab in the walkway before the first row, its sign naming the lab.
     * decision lab-pad-takes-you-to-the-lunar-gallery
     *
     * @param lunar  goo:lunar
     * @param blocks the block lookup the states resolve against
     * @throws CommandSyntaxException when the pad or sign state does not parse
     */
    private static void layLabPad(ServerLevel lunar, HolderLookup<Block> blocks) throws CommandSyntaxException {
        LabOffset pad = LabPads.galleryPad();
        lunar.setBlock(new BlockPos(pad.x(), pad.y(), pad.z()), LabBuilder.parseState(blocks, LabPads.PAD_BLOCK),
                PLACE_FLAGS);
        LabOffset sign = LabPads.gallerySign();
        standSign(lunar, new BlockPos(sign.x(), sign.y(), sign.z()), List.of(LabPads.GALLERY_SIGN_TEXT), blocks);
    }

    /**
     * Answers the box a plot's exhibit is placed in, without placing it.
     *
     * @param lunar  goo:lunar
     * @param origin the gallery's origin
     * @param plot   the plot
     * @return the exhibit's box
     */
    public static BoundingBox exhibitBox(ServerLevel lunar, BlockPos origin, GalleryPlot plot) {
        BlockPos centre = LabBuilder.worldPos(origin, plot.centre());
        return switch (plot.entry().exhibit()) {
            case BasinRuin ruin -> {
                StructurePoolElement element = ruinElement(lunar, ruin);
                yield element.getBoundingBox(templates(lunar), ruinCorner(lunar, element, centre), Rotation.NONE);
            }
            case Landmark landmark -> landmarkPiece(lunar, landmark, centre).getBoundingBox();
            case OnMaria maria -> mariaPiece(maria, centre).getBoundingBox();
            case MariaFormation formation -> formationBox(formation, centre);
            case WarrenRuin warren -> warrenBox(warren, centre.above());
            default -> eldritchBox(plot.entry().exhibit(), centre);
        };
    }

    /**
     * Answers the box one of eldritch ground's exhibits is placed in: a city building's piece, a ruin field's blocks, or
     * a gateway over its road.
     *
     * @param exhibit the exhibit
     * @param centre  the pad-top block it centres over
     * @return the exhibit's box
     */
    private static BoundingBox eldritchBox(GalleryExhibit exhibit, BlockPos centre) {
        return switch (exhibit) {
            case CityBuilding building -> cityPiece(building, centre).getBoundingBox();
            case RuinField field -> ruinFieldBox(field, centre);
            default -> new BoundingBox(centre.getX() - EldritchGateways.LEG_OUT, centre.getY(),
                    centre.getZ() - LunarGallery.GATEWAY_ROAD_REACH, centre.getX() + EldritchGateways.LEG_OUT,
                    centre.getY() + EldritchGateways.SPAN_COURSE + 1, centre.getZ() + LunarGallery.GATEWAY_ROAD_REACH);
        };
    }

    /**
     * Places a plot's exhibit centred over its pad.
     *
     * @param lunar  goo:lunar
     * @param origin the gallery's origin
     * @param plot   the plot
     * @param random the exhibit's random
     */
    private static void place(ServerLevel lunar, BlockPos origin, GalleryPlot plot, RandomSource random) {
        BlockPos centre = LabBuilder.worldPos(origin, plot.centre());
        switch (plot.entry().exhibit()) {
            case BasinRuin ruin -> placeRuin(lunar, ruin, centre, random);
            case Landmark landmark -> placePiece(lunar, landmark.structure(), landmarkPiece(lunar, landmark, centre),
                    random);
            case OnMaria maria -> placePiece(lunar, OnMaria.STRUCTURE, mariaPiece(maria, centre), random);
            case MariaFormation formation -> MariaFormationFeature.lay(lunar, List.of(formationAt(formation, centre)),
                    List.of(), (x, z) -> true, areaOf(formationBox(formation, centre)), Heightmap.Types.WORLD_SURFACE);
            case WarrenRuin warren -> WarrenRuinFeature.lay(lunar, centre.above(), warren.shape(), lookOf(warren),
                    random);
            default -> placeEldritch(lunar, plot.entry().exhibit(), centre, random);
        }
    }

    /**
     * Places one of eldritch ground's exhibits centred over the pad: a city building's piece, a ruin field, or a gateway
     * over its road.
     *
     * @param lunar   goo:lunar
     * @param exhibit the exhibit
     * @param centre  the pad-top block it centres over
     * @param random  the exhibit's random
     */
    private static void placeEldritch(ServerLevel lunar, GalleryExhibit exhibit, BlockPos centre, RandomSource random) {
        switch (exhibit) {
            case CityBuilding building -> placePiece(lunar, CityBuilding.STRUCTURE, cityPiece(building, centre),
                    random);
            case RuinField field -> EldritchRuinFieldFeature.lay(lunar, centre, RuinFields.laid(field.varietal(), false),
                    random, Heightmap.Types.WORLD_SURFACE);
            case Gateway gateway -> placeGateway(lunar, gateway, centre);
            default -> throw new IllegalStateException(NOT_ELDRITCH + exhibit);
        }
    }

    /**
     * Places one basin ruin template through its pool element, so its processor list runs, sunk into the pad as the
     * ruin's jigsaw start sinks it under the surface.
     *
     * @param lunar  goo:lunar
     * @param ruin   the ruin
     * @param centre the pad-top block it centres over
     * @param random the processors' random
     */
    private static void placeRuin(ServerLevel lunar, BasinRuin ruin, BlockPos centre, RandomSource random) {
        StructurePoolElement element = ruinElement(lunar, ruin);
        StructureTemplateManager templates = templates(lunar);
        BlockPos corner = ruinCorner(lunar, element, centre);
        BoundingBox box = element.getBoundingBox(templates, corner, Rotation.NONE);
        element.place(templates, lunar, lunar.structureManager(), lunar.getChunkSource().getGenerator(), corner, corner,
                Rotation.NONE, box, random, LiquidSettings.APPLY_WATERLOGGING, false);
    }

    /**
     * Places a structure's one piece stood on the pad, through a start placed chunk by chunk as the place command
     * places a structure.
     *
     * @param lunar       goo:lunar
     * @param structureId the structure's id, such as {@code goo:meteorite}
     * @param piece       the piece
     * @param random      the piece's random
     */
    private static void placePiece(ServerLevel lunar, String structureId, StructurePiece piece, RandomSource random) {
        Structure structure = lunar.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getValueOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(structureId)));
        StructureStart start = new StructureStart(structure, ChunkPos.containing(piece.getBoundingBox().getCenter()), 0,
                new PiecesContainer(List.of(piece)));
        BoundingBox box = start.getBoundingBox();
        ChunkGenerator generator = lunar.getChunkSource().getGenerator();
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())),
                ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(chunk ->
                start.placeInChunk(lunar, lunar.structureManager(), generator, random,
                        new BoundingBox(chunk.getMinBlockX(), lunar.getMinY(), chunk.getMinBlockZ(),
                                chunk.getMaxBlockX(), lunar.getMaxY(), chunk.getMaxBlockZ()), chunk));
    }

    /**
     * An eldritch building's piece stood on the pad, its door facing south and its design centred over the pad's
     * centre.
     * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
     *
     * @param building the building
     * @param centre   the pad-top block it centres over
     * @return the piece
     */
    private static StructurePiece cityPiece(CityBuilding building, BlockPos centre) {
        return new EldritchBuildingPiece(building.varietal(), centre.west(LunarGallery.originWestOfCentre(building)),
                Direction.SOUTH, building.seed(), building.span());
    }

    /**
     * The box a ruin field lays in over the pad's centre: its blocks' reach across, from a block under the pad's top to
     * the top of its tallest stub.
     *
     * @param field  the ruin field
     * @param centre the pad-top block it centres over
     * @return the box
     */
    private static BoundingBox ruinFieldBox(RuinField field, BlockPos centre) {
        List<RuinFields.Laid> blocks = RuinFields.laid(field.varietal(), false);
        return new BoundingBox(centre.getX() + blocks.stream().mapToInt(RuinFields.Laid::dx).min().orElse(0),
                centre.getY() + blocks.stream().mapToInt(RuinFields.Laid::dy).min().orElse(0),
                centre.getZ() + blocks.stream().mapToInt(RuinFields.Laid::dz).min().orElse(0),
                centre.getX() + blocks.stream().mapToInt(RuinFields.Laid::dx).max().orElse(0),
                centre.getY() + blocks.stream().mapToInt(RuinFields.Laid::dy).max().orElse(0),
                centre.getZ() + blocks.stream().mapToInt(RuinFields.Laid::dz).max().orElse(0));
    }

    /**
     * Lays a gateway's road of alien tile in the pad north and south through its centre, and the gateway over it.
     * decision eldritch-gateways-come-as-plain-tech-and-broken
     *
     * @param lunar   goo:lunar
     * @param gateway the gateway
     * @param centre  the pad-top block it centres over
     */
    private static void placeGateway(ServerLevel lunar, Gateway gateway, BlockPos centre) {
        BuildingLook look = BuildingLook.of(0L);
        BlockState road = EldritchBuildingPiece.stateOf(EldritchBuildings.Part.FLOOR, look);
        for (int dz = -LunarGallery.GATEWAY_ROAD_REACH; dz <= LunarGallery.GATEWAY_ROAD_REACH; dz++) {
            lunar.setBlock(centre.offset(0, 0, dz), road, PLACE_FLAGS);
        }
        BoundingBox everywhere = BoundingBox.infinite();
        EldritchLotPiece.layGateway(lunar, everywhere, centre, gateway.kind(), true, 0L);
    }

    /**
     * A maria site's piece stood on the pad, its tube running along x under the pad's centre.
     * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
     *
     * @param maria  the site
     * @param centre the pad-top block it centres on
     * @return the piece
     */
    private static StructurePiece mariaPiece(OnMaria maria, BlockPos centre) {
        return MariaSiteStructure.pieceOf(new MariaSitePlan.Site(maria.site(), centre.getX(), centre.getZ(), true,
                maria.seed()), centre.getY(), GALLERY_FRONT);
    }

    /**
     * The formation an exhibit lays, anchored at the plot's centre.
     * decision maria-basalt-forms-ridges-columns-flow-fronts-and-domes
     *
     * @param formation the exhibit
     * @param centre    the pad-top block it centres on
     * @return the formation's anchor
     */
    public static MariaFormations.Anchor formationAt(MariaFormation formation, BlockPos centre) {
        return new MariaFormations.Anchor(formation.kind(), centre.getX(), centre.getZ(), formation.seed());
    }

    private static BoundingBox formationBox(MariaFormation formation, BlockPos centre) {
        int reach = MariaFormations.reach(formation.kind());
        return new BoundingBox(centre.getX() - reach, centre.getY() + 1, centre.getZ() - reach, centre.getX() + reach,
                centre.getY() + MariaFormations.MOST_RAISE, centre.getZ() + reach);
    }

    private static MariaFormationFeature.Area areaOf(BoundingBox box) {
        return new MariaFormationFeature.Area(box.minX(), box.minZ(), box.maxX(), box.maxZ());
    }

    private static StructurePiece landmarkPiece(ServerLevel lunar, Landmark landmark, BlockPos centre) {
        Structure structure = lunar.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getValueOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(landmark.structure())));
        if (!(structure instanceof LandmarkStructure standing)) {
            throw new IllegalStateException(NOT_A_LANDMARK + landmark.structure());
        }
        return standing.pieceAt(centre.getX(), centre.getY(), centre.getZ());
    }

    private static StructurePoolElement ruinElement(ServerLevel lunar, BasinRuin ruin) {
        Identifier template = Identifier.parse(ruin.template());
        return lunar.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL).getValueOrThrow(RUIN_POOL).getTemplates()
                .stream().map(Pair::getFirst)
                .filter(element -> element instanceof SinglePoolElement single
                        && single.getTemplateLocation().equals(template))
                .findFirst().orElseThrow(() -> new IllegalStateException(NO_RUIN_TEMPLATE + template));
    }

    /**
     * Answers the corner a ruin template is placed from: centred over the pad, its bottom sunk under the pad's top.
     *
     * @param lunar   goo:lunar
     * @param element the ruin's pool element
     * @param centre  the pad-top block it centres over
     * @return the corner
     */
    private static BlockPos ruinCorner(ServerLevel lunar, StructurePoolElement element, BlockPos centre) {
        var size = element.getSize(templates(lunar), Rotation.NONE);
        return new BlockPos(centre.getX() - size.getX() / HALVES, centre.getY() + 1 - RUIN_SINK,
                centre.getZ() - size.getZ() / HALVES);
    }

    private static StructureTemplateManager templates(ServerLevel lunar) {
        return lunar.getServer().getStructureTemplateManager();
    }

    /**
     * Answers a warren ruin's look: its one material on every part, its pillar style, unturned.
     *
     * @param warren the warren ruin
     * @return the look
     */
    public static RuinLook lookOf(WarrenRuin warren) {
        Map<Part, AlienMaterial> materials = new EnumMap<>(Part.class);
        for (Part part : Part.values()) {
            if (part.member() == part) {
                materials.put(part, warren.material());
            }
        }
        return new RuinLook(materials, warren.style(), Rotation.NONE);
    }

    private static BoundingBox warrenBox(WarrenRuin warren, BlockPos spot) {
        List<Placement> blocks = warren.shape().blocks();
        return new BoundingBox(spot.getX() + blocks.stream().mapToInt(Placement::dx).min().orElse(0),
                spot.getY() + warren.shape().lowest(),
                spot.getZ() + blocks.stream().mapToInt(Placement::dz).min().orElse(0),
                spot.getX() + blocks.stream().mapToInt(Placement::dx).max().orElse(0),
                spot.getY() + warren.shape().highest(),
                spot.getZ() + blocks.stream().mapToInt(Placement::dz).max().orElse(0));
    }

    /**
     * Lays the pad: each plot's columns in its ground's floor block, the walkway round them in anorthosite.
     *
     * @param lunar  goo:lunar
     * @param origin the gallery's origin
     * @param plots  the plots
     * @param blocks the block lookup the states resolve against
     * @throws CommandSyntaxException when a floor state does not parse
     */
    private static void layPad(ServerLevel lunar, BlockPos origin, List<GalleryPlot> plots, HolderLookup<Block> blocks)
            throws CommandSyntaxException {
        LabBox bounds = LunarGallery.bounds(plots);
        BlockState walkway = LabBuilder.parseState(blocks, LunarGallery.WALKWAY);
        for (int x = bounds.min().x(); x <= bounds.max().x(); x++) {
            for (int z = bounds.min().z(); z <= bounds.max().z(); z++) {
                layColumn(lunar, origin, x, z, walkway);
            }
        }
        for (GalleryPlot plot : plots) {
            BlockState floor = LabBuilder.parseState(blocks, plot.entry().ground().floor());
            for (int x = plot.plot().min().x(); x <= plot.plot().max().x(); x++) {
                for (int z = plot.plot().min().z(); z <= plot.plot().max().z(); z++) {
                    layColumn(lunar, origin, x, z, floor);
                }
            }
        }
    }

    private static void layColumn(ServerLevel lunar, BlockPos origin, int x, int z, BlockState block) {
        for (int y = 1 - LunarGallery.PAD_DEPTH; y <= 0; y++) {
            lunar.setBlock(origin.offset(x, y, z), block, PLACE_FLAGS);
        }
    }

    /**
     * Stands a sign reading its lines from the top, such as a plot's naming its entry and its varietal.
     *
     * @param lunar  goo:lunar
     * @param at     where the sign stands
     * @param lines  the lines it reads
     * @param blocks the block lookup the sign state resolves against
     * @throws CommandSyntaxException when the sign state does not parse
     */
    private static void standSign(ServerLevel lunar, BlockPos at, List<String> lines, HolderLookup<Block> blocks)
            throws CommandSyntaxException {
        lunar.setBlock(at, LabBuilder.parseState(blocks, SIGN_BLOCK), PLACE_FLAGS);
        if (lunar.getBlockEntity(at) instanceof SignBlockEntity sign) {
            sign.updateText(text -> {
                var lettered = text.asMutable();
                for (int line = 0; line < lines.size(); line++) {
                    lettered.setLine(line, Component.literal(lines.get(line)));
                }
                return lettered.asImmutable();
            }, SignTextSlot.FRONT);
        }
    }
}
