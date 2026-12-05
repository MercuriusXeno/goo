package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterialBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienPillarBlock;
import com.mercuriusxeno.goo.lab.GalleryExhibit.BasinRuin;
import com.mercuriusxeno.goo.lab.GalleryExhibit.CityBuilding;
import com.mercuriusxeno.goo.lab.GalleryExhibit.Gateway;
import com.mercuriusxeno.goo.lab.GalleryExhibit.Landmark;
import com.mercuriusxeno.goo.lab.GalleryExhibit.MariaFormation;
import com.mercuriusxeno.goo.lab.GalleryExhibit.OnMaria;
import com.mercuriusxeno.goo.lab.GalleryExhibit.RuinField;
import com.mercuriusxeno.goo.lab.GalleryExhibit.WarrenRuin;
import com.mercuriusxeno.goo.lab.GalleryExhibit;
import com.mercuriusxeno.goo.lab.GalleryPlot;
import com.mercuriusxeno.goo.lab.LabBox;
import com.mercuriusxeno.goo.lab.LabBuilder;
import com.mercuriusxeno.goo.lab.LabFirstJoinMarker;
import com.mercuriusxeno.goo.lab.LabOffset;
import com.mercuriusxeno.goo.lab.LabPlan;
import com.mercuriusxeno.goo.lab.LunarGallery;
import com.mercuriusxeno.goo.lab.LunarGalleryBuilder;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.MariaFormations;
import com.mercuriusxeno.goo.lunar.RuinLook.LaidBlock;
import com.mercuriusxeno.goo.lunar.Skylights;
import com.mercuriusxeno.goo.lunar.WarrenRuinShapes.Part;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.world.entity.Relative;
import com.mercuriusxeno.goo.lab.LabPads;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Gametests for the Goo Lab's lunar gallery in goo:lunar after the first join's fit-out: every entry placed in its
 * own plot, each plot floored with its ground and apart from the next, each signed with its name and varietal, the
 * gallery rebuilt by {@code /goo lab rebuild}, and every goo structure held to an entry. The gallery stands
 * at one fixed spot, so every test reads the one the first fit-out of the run built.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 * decision thread-landing-a-structure-adds-it-to-the-gallery
 */
@RegistersGameTests
public final class LunarGalleryTests {
    private static final String GALLERY_HOLDS_EVERY_ENTRY = "gallery_holds_every_entry";
    private static final String GALLERY_PLOTS_STAND_APART_ON_THEIR_GROUND = "gallery_plots_stand_apart_on_their_ground";
    private static final String GALLERY_SIGNS_NAME_EVERY_PLOT = "gallery_signs_name_every_plot";
    private static final String LAB_REBUILD_REBUILDS_THE_GALLERY = "lab_rebuild_rebuilds_the_gallery";
    private static final String GALLERY_HOLDS_EVERY_STRUCTURE = "gallery_holds_every_structure";
    private static final String GALLERY_SAVES_ITS_LIGHT = "gallery_saves_its_light";
    private static final String SECTIONS = "sections";
    private static final String SECTION_Y = "Y";
    private static final String SKY_LIGHT = "SkyLight";
    private static final String UNLIT = "Every gallery chunk should save sky light in section %d, these save none: %s";
    private static final String GALLERY_RELIGHT_REACHES_A_PLAYER_THERE = "gallery_relight_reaches_a_player_there";
    /** A block's centre across, where the player is stood. */
    private static final double HALF_BLOCK = 0.5;
    /** Light data counts one section under the world's lowest before the world's own. */
    private static final int LIGHT_SECTION_BELOW_WORLD = 1;
    private static final String NO_RELIGHT_SENT = "The player at the gallery's entrance should be sent the sky light of "
            + "chunk %s's section %d once the rebuild relights it";
    /** The server thread's wait each tick a gallery chunk stays loaded, so the light thread relights in real time. */
    private static final long LIGHT_WAIT_PER_TICK_NANOS = 1_000_000L;
    private static final String STILL_LOADED ="Every gallery chunk should unload with no player in goo:lunar, these "
            + "stay loaded: %s";

    private static final String REMOVAL = "removal";
    private static final String FIT_OUT_FAILED = "First join failed: ";
    private static final String BUILD_FAILED = "Gallery build failed: ";
    private static final String REBUILD_COMMAND = "goo lab rebuild";
    /** The sign lines a sign holds, the entry's lines and blank lines under them. */
    private static final int SIGN_LINES = 4;
    /** The stray block sits this high over its plot's rim, in the cleared air. */
    private static final int STRAY_HEIGHT = 3;
    private static final Map<String, Block> LANDMARK_MARKS = Map.of(
            "goo:meteorite", GooBlocks.METEORIC_IRON.get(),
            "goo:eldritch_nest", Blocks.SCULK,
            "goo:monolith", GooBlocks.IMPACT_GLASS.get());
    private static final String RUIN_BLOCK = "The %s ruin at %s should stand %s from its template, stands %s";
    private static final String LANDMARK_MARK = "The %s at %s should hold %s in its box %s";
    private static final String HUT_BUILT = "The eldritch %s hut should build alien structure blocks in its box %s";
    private static final String HUT_CACHE = "The eldritch dome hut should hold its cache in its box %s";
    private static final String GATEWAY_LEG = "The %s gateway should stand its west leg in its box %s";
    private static final String MARIA_TUBE = "The %s skylight's tube should run open under the pad at %s, holds %s";
    private static final String MARIA_METEORITE = "The %s impact site should hold its meteorite's meteoric iron in "
            + "its box %s";
    private static final String MARIA_FORMATION = "The %s should raise basalt %d high to %s, holds %s";
    private static final String MARIA_RUIN = "The %s ruin should stand in alien structure blocks in its box %s";
    private static final String MARIA_LODE = "The %s skylight's tube floor should hold native iron in its box %s";
    private static final String RUIN_FIELD_MARK ="The %s ruin field should lay its mark in its box %s";
    private static final String NEST_CACHE = "The eldritch nest at %s should hold its cache in its box %s";
    private static final String WARREN_BLOCK = "The warren ruin %s at %s should lay %s, lays %s";
    private static final String WARREN_LOOK = "The warren ruin %s at %s should lay every alien block in %s %s, lays %s";
    private static final String FLOOR = "The plot of %s at %s should be floored with %s, is floored with %s";
    private static final String APART = "The plots of %s at %s and %s at %s should stand a block apart";
    private static final String SIGN_TEXT = "The sign of %s at %s should read %s, reads %s";
    private static final String SIGNS_UNIQUE = "Every gallery sign should read its own text; %s repeats";
    private static final String STRAY_KEPT = "Rebuild should clear the stray block at %s";
    private static final String UNSHOWN = "The gallery list should hold an entry showing %s";

    private LunarGalleryTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, GALLERY_HOLDS_EVERY_ENTRY, LunarGalleryTests::galleryHoldsEveryEntry);
        GooTestFunctions.registerTest(registrar, GALLERY_PLOTS_STAND_APART_ON_THEIR_GROUND,
                LunarGalleryTests::galleryPlotsStandApartOnTheirGround);
        GooTestFunctions.registerTest(registrar, GALLERY_SIGNS_NAME_EVERY_PLOT,
                LunarGalleryTests::gallerySignsNameEveryPlot);
        GooTestFunctions.registerTest(registrar, LAB_REBUILD_REBUILDS_THE_GALLERY,
                LunarGalleryTests::labRebuildRebuildsTheGallery);
        GooTestFunctions.registerTest(registrar, GALLERY_HOLDS_EVERY_STRUCTURE, LunarGalleryTests::galleryHoldsEveryStructure);
        GooTestFunctions.registerTest(registrar, GALLERY_SAVES_ITS_LIGHT, LunarGalleryTests::gallerySavesItsLight);
        GooTestFunctions.registerTest(registrar, GALLERY_RELIGHT_REACHES_A_PLAYER_THERE,
                LunarGalleryTests::galleryRelightReachesAPlayerThere);
    }

    /**
     * After the first join's fit-out, every gallery plot's box in goo:lunar holds what its entry places: each basin
     * ruin's template blocks, each landmark's mark, and each warren ruin's laid blocks all in its material and style.
     *
     * @param helper the gametest helper
     */
    public static void galleryHoldsEveryEntry(GameTestHelper helper) {
        ServerLevel lunar = fitOut(helper);
        for (GalleryPlot plot : LunarGalleryBuilder.plots()) {
            assertHoldsItsExhibit(helper, lunar, plot);
        }
        helper.succeed();
    }

    /**
     * After the first join's fit-out, each plot's rim is floored with its ground's block, and no two exhibits' boxes
     * come within a block of each other.
     *
     * @param helper the gametest helper
     */
    public static void galleryPlotsStandApartOnTheirGround(GameTestHelper helper) {
        ServerLevel lunar = fitOut(helper);
        BlockPos origin = LunarGalleryBuilder.worldOrigin();
        List<GalleryPlot> plots = LunarGalleryBuilder.plots();
        for (GalleryPlot plot : plots) {
            Block floor = parse(lunar, plot.entry().ground().floor()).getBlock();
            for (LabOffset corner : rimCorners(plot.plot())) {
                BlockState laid = lunar.getBlockState(LabBuilder.worldPos(origin, corner));
                helper.assertTrue(laid.is(floor), String.format(FLOOR, plot.entry().sign(), corner, floor, laid));
            }
        }
        List<BoundingBox> boxes = plots.stream().map(plot -> LunarGalleryBuilder.exhibitBox(lunar, origin, plot))
                .toList();
        for (int first = 0; first < boxes.size(); first++) {
            BoundingBox grown = boxes.get(first).inflatedBy(1);
            for (int second = first + 1; second < boxes.size(); second++) {
                helper.assertFalse(grown.intersects(boxes.get(second)), String.format(APART,
                        plots.get(first).entry().sign(), boxes.get(first), plots.get(second).entry().sign(),
                        boxes.get(second)));
            }
        }
        helper.succeed();
    }

    /**
     * After the first join's fit-out, the sign at each plot's front reads its entry's name and varietal, and no two
     * signs read the same.
     *
     * @param helper the gametest helper
     */
    public static void gallerySignsNameEveryPlot(GameTestHelper helper) {
        ServerLevel lunar = fitOut(helper);
        Set<List<String>> read = new HashSet<>();
        for (GalleryPlot plot : LunarGalleryBuilder.plots()) {
            BlockPos at = LabBuilder.worldPos(LunarGalleryBuilder.worldOrigin(), plot.sign());
            List<String> expected = new ArrayList<>(plot.entry().sign());
            while (expected.size() < SIGN_LINES) {
                expected.add("");
            }
            List<String> lines = signLines(lunar, at);
            helper.assertTrue(lines.equals(expected), String.format(SIGN_TEXT, plot.entry().sign(), at, expected,
                    lines));
            helper.assertTrue(read.add(lines), String.format(SIGNS_UNIQUE, lines));
        }
        helper.succeed();
    }

    /**
     * Builds the gallery, sets a stray block inside one plot and breaks a laid block of another, runs {@code /goo lab
     * rebuild} through the command dispatcher, and asserts the stray block gone and both plots holding their exhibits.
     *
     * @param helper the gametest helper
     */
    public static void labRebuildRebuildsTheGallery(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        try {
            LunarGalleryBuilder.build(lunar);
        } catch (CommandSyntaxException e) {
            helper.fail(BUILD_FAILED + e.getMessage());
        }
        BlockPos origin = LunarGalleryBuilder.worldOrigin();
        List<GalleryPlot> plots = LunarGalleryBuilder.plots();
        GalleryPlot strayed = plots.getFirst();
        GalleryPlot broken = plots.getLast();
        BlockPos stray = LabBuilder.worldPos(origin, strayed.plot().min()).atY(origin.getY() + STRAY_HEIGHT);
        lunar.setBlock(stray, Blocks.DIAMOND_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        LaidBlock firstLaid = laidBlocks((WarrenRuin) broken.entry().exhibit()).getFirst();
        lunar.setBlock(laidPos(origin, broken, firstLaid), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        lunar.getServer().getCommands().performPrefixedCommand(
                lunar.getServer().createCommandSourceStack().withSuppressedOutput(), REBUILD_COMMAND);
        helper.assertTrue(lunar.getBlockState(stray).isAir(), String.format(STRAY_KEPT, stray));
        assertHoldsItsExhibit(helper, lunar, strayed);
        assertHoldsItsExhibit(helper, lunar, broken);
        helper.succeed();
    }

    /**
     * Builds the gallery with no player in goo:lunar, waits until every chunk under a plot's centre has unloaded, as
     * such chunks do, and asserts each one saved sky light in the section the gallery fills, so the gallery loads lit
     * rather than pitch black (operator UAT 2026-11-29: the gallery stood pitch black). The light engine relights on
     * its own thread in wall-clock time while the game test server ticks without sleeping, so each tick a chunk stays
     * loaded parks the server thread a millisecond, and the budget spans about a minute however fast ticks run.
     *
     * @param helper the gametest helper
     */
    public static void gallerySavesItsLight(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        try {
            LunarGalleryBuilder.build(lunar);
        } catch (CommandSyntaxException e) {
            helper.fail(BUILD_FAILED + e.getMessage());
        }
        BlockPos origin = LunarGalleryBuilder.worldOrigin();
        Set<ChunkPos> chunks = LunarGalleryBuilder.plots().stream()
                .map(plot -> ChunkPos.containing(LabBuilder.worldPos(origin, plot.centre()))).collect(Collectors.toSet());
        int section = SectionPos.blockToSectionCoord(origin.getY());
        helper.succeedWhen(() -> {
            List<ChunkPos> loaded = chunks.stream().filter(chunk -> lunar.getChunkSource().hasChunk(chunk.x(),
                    chunk.z())).toList();
            if (!loaded.isEmpty()) {
                LockSupport.parkNanos(LIGHT_WAIT_PER_TICK_NANOS);
            }
            helper.assertTrue(loaded.isEmpty(), String.format(STILL_LOADED, loaded));
            List<ChunkPos> unlit = chunks.stream().filter(chunk -> !storesSkyLight(lunar, chunk, section)).toList();
            helper.assertTrue(unlit.isEmpty(), String.format(UNLIT, section, unlit));
        });
    }

    /**
     * Stands a mock player at the gallery's entrance in goo:lunar, rebuilds the gallery, and waits until the player is
     * sent the relit sky light of the entrance's chunk in the section the gallery fills, so a gallery rebuilt around a
     * player lights up where they stand rather than staying black until they leave and come back (operator UAT
     * 2026-11-29: lit only after leaving and re-entering).
     *
     * @param helper the gametest helper
     */
    @SuppressWarnings(REMOVAL) // vanilla marks the mock server player helper for removal and names no replacement
    public static void galleryRelightReachesAPlayerThere(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        LabOffset entrance = LabPads.galleryArrival();
        player.teleportTo(lunar, entrance.x() + HALF_BLOCK, entrance.y(), entrance.z() + HALF_BLOCK,
                Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        PacketRecorder recorder = PacketRecorder.attachTo(player);
        try {
            LunarGalleryBuilder.build(lunar);
        } catch (CommandSyntaxException e) {
            helper.fail(BUILD_FAILED + e.getMessage());
        }
        ChunkPos chunk = ChunkPos.containing(new BlockPos(entrance.x(), entrance.y(), entrance.z()));
        int sectionIndex = lunar.getSectionIndexFromSectionY(SectionPos.blockToSectionCoord(entrance.y()));
        helper.succeedWhen(() -> {
            helper.assertTrue(recorder.sentOf(ClientboundLightUpdatePacket.class).stream()
                    .anyMatch(sent -> sent.x() == chunk.x() && sent.z() == chunk.z()
                            && sent.lightData().skyYMask().get(sectionIndex + LIGHT_SECTION_BELOW_WORLD)),
                    String.format(NO_RELIGHT_SENT, chunk, sectionIndex));
            lunar.getServer().getPlayerList().remove(player);
        });
    }

    /** Whether a chunk's saved data holds sky light for one of its sections. */
    private static boolean storesSkyLight(ServerLevel lunar, ChunkPos chunk, int sectionY) {
        ListTag sections = lunar.getChunkSource().chunkMap.read(chunk).join()
                .map(tag -> tag.getListOrEmpty(SECTIONS)).orElse(new ListTag());
        for (int index = 0; index < sections.size(); index++) {
            CompoundTag stored = sections.getCompoundOrEmpty(index);
            if (stored.getByteOr(SECTION_Y, Byte.MIN_VALUE) == sectionY) {
                return stored.contains(SKY_LIGHT);
            }
        }
        return false;
    }

    /**
     * Every goo structure key the structure registry holds is shown by an entry in the gallery list.
     *
     * @param helper the gametest helper
     */
    public static void galleryHoldsEveryStructure(GameTestHelper helper) {
        Set<String> shown = LunarGallery.entries().stream()
                .map(entry -> entry.exhibit().shows()).collect(Collectors.toSet());
        helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE).listElementIds()
                .map(ResourceKey::identifier).filter(id -> id.getNamespace().equals(Goo.MODID))
                .map(Identifier::toString)
                .forEach(key -> helper.assertTrue(shown.contains(key), String.format(UNSHOWN, key)));
        helper.succeed();
    }

    /**
     * Runs the Goo Lab first join's fit-out on an unbuilt marker for a mock player, building the lab at the test's
     * origin and the gallery in goo:lunar where none stands, and answers goo:lunar.
     */
    @SuppressWarnings(REMOVAL) // vanilla marks the mock server player helper for removal and names no replacement
    static ServerLevel fitOut(GameTestHelper helper) {
        LabPlan plan = LabBuilder.planFor(helper.getLevel());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        LabFirstJoinTests.fitOut(helper, LabTests.centredOrigin(helper, plan.bounds()), player,
                new LabFirstJoinMarker());
        helper.getLevel().getServer().getPlayerList().remove(player);
        return LunarRuinTests.lunar(helper);
    }

    private static void assertHoldsItsExhibit(GameTestHelper helper, ServerLevel lunar, GalleryPlot plot) {
        BlockPos origin = LunarGalleryBuilder.worldOrigin();
        BoundingBox box = LunarGalleryBuilder.exhibitBox(lunar, origin, plot);
        GalleryExhibit exhibit = plot.entry().exhibit();
        switch (exhibit) {
            case BasinRuin ruin -> assertHoldsTheTemplate(helper, lunar, ruin, box);
            case Landmark landmark -> assertHoldsTheMark(helper, lunar, landmark, box);
            case OnMaria maria -> assertHoldsItsMariaSite(helper, lunar, maria, box);
            case MariaFormation formation -> assertRaisesItsFormation(helper, lunar, formation, box);
            case CityBuilding building -> assertBuildsTheHut(helper, lunar, building, box);
            case RuinField field -> assertLaysTheRuinField(helper, lunar, field, box);
            case Gateway gateway -> helper.assertTrue(lunar.getBlockState(new BlockPos(box.minX(), box.minY() + 1,
                    box.getCenter().getZ())).is(GooBlocks.ALIEN_STONE.get()), String.format(GATEWAY_LEG,
                    gateway.kind().spoken(), box));
            case WarrenRuin warren -> assertLaysTheRuin(helper, lunar, origin, plot, warren, box);
        }
    }

    /**
     * Asserts a maria formation's box holds basalt over the pad at its tallest column, as high as its design raises
     * it.
     * decision maria-basalt-forms-ridges-columns-flow-fronts-and-domes
     */
    private static void assertRaisesItsFormation(GameTestHelper helper, ServerLevel lunar, MariaFormation formation,
            BoundingBox box) {
        BlockPos centre = new BlockPos(box.getCenter().getX(), box.minY() - 1, box.getCenter().getZ());
        MariaFormations.Anchor anchor = LunarGalleryBuilder.formationAt(formation, centre);
        BlockPos tallest = centre;
        int most = 0;
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                int raise = MariaFormations.raise(anchor, x, z);
                if (raise > most) {
                    most = raise;
                    tallest = new BlockPos(x, centre.getY() + raise, z);
                }
            }
        }
        helper.assertTrue(most > 0 && lunar.getBlockState(tallest).is(Blocks.BASALT), String.format(MARIA_FORMATION,
                formation.kind().spoken(), most, tallest, lunar.getBlockState(tallest)));
    }

    /**
     * Asserts a maria site's box holds its family's mark: a skylight's tube, an impact site's meteoric iron, or a
     * ruin's alien structure blocks.
     * decision maria-impact-sites-come-as-fresh-buried-shattered-and-crystal
     * decision maria-ruins-come-as-outpost-lone-building-buried-and-road-marker
     */
    private static void assertHoldsItsMariaSite(GameTestHelper helper, ServerLevel lunar, OnMaria maria,
            BoundingBox box) {
        switch (maria.site().family()) {
            case SKYLIGHT -> assertCarvesItsTube(helper, lunar, maria, box);
            case IMPACT -> {
                boolean meteorite = false;
                for (BlockPos at : LunarRuinTests.blocksIn(box)) {
                    meteorite |= lunar.getBlockState(at).is(GooBlocks.METEORIC_IRON.get());
                }
                helper.assertTrue(meteorite, String.format(MARIA_METEORITE, maria.site().spoken(), box));
            }
            case RUIN -> {
                boolean alien = false;
                for (BlockPos at : LunarRuinTests.blocksIn(box)) {
                    alien |= MariaRuinTests.isAlien(lunar.getBlockState(at));
                }
                helper.assertTrue(alien, String.format(MARIA_RUIN, maria.site().spoken(), box));
            }
        }
    }

    /**
     * Asserts a maria skylight's box holds its tube's air along the axis's course under the pad and a native iron lode
     * in its floor's course.
     * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
     */
    private static void assertCarvesItsTube(GameTestHelper helper, ServerLevel lunar, OnMaria maria, BoundingBox box) {
        int padTop = LunarGalleryBuilder.worldOrigin().getY();
        BlockPos axisEnd = new BlockPos(box.getCenter().getX() + Skylights.TUBE_HALF_LENGTH,
                padTop - Skylights.AXIS_DEPTH, box.getCenter().getZ());
        helper.assertTrue(lunar.getBlockState(axisEnd).isAir(), String.format(MARIA_TUBE, maria.site().spoken(),
                axisEnd, lunar.getBlockState(axisEnd)));
        boolean lode = false;
        for (BlockPos at : BlockPos.betweenClosed(box.minX(), padTop + Skylights.FLOOR, box.minZ(), box.maxX(),
                padTop + Skylights.FLOOR, box.maxZ())) {
            lode |= lunar.getBlockState(at).is(GooBlocks.NATIVE_IRON.get());
        }
        helper.assertTrue(lode, String.format(MARIA_LODE, maria.site().spoken(), box));
    }

    /** Asserts a ruin field's box holds the block that marks its shape. */
    private static void assertLaysTheRuinField(GameTestHelper helper, ServerLevel lunar, RuinField field,
            BoundingBox box) {
        boolean marked = false;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            marked |= EldritchRuinFieldTests.marks(field.varietal(), lunar.getBlockState(at));
        }
        helper.assertTrue(marked, String.format(RUIN_FIELD_MARK, field.varietal().spoken(), box));
    }

    /** Asserts an eldritch hut's box holds alien structure blocks, and a dome's its cache. */
    private static void assertBuildsTheHut(GameTestHelper helper, ServerLevel lunar, CityBuilding building,
            BoundingBox box) {
        boolean alien = false;
        boolean cache = false;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            alien |= EldritchCityTests.isCityBlock(lunar.getBlockState(at));
            cache |= lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity;
        }
        helper.assertTrue(alien, String.format(HUT_BUILT, building.varietal().spoken(), box));
        if (building.varietal() == BuildingVarietal.DOME) {
            helper.assertTrue(cache, String.format(HUT_CACHE, box));
        }
    }

    /** Asserts every non-air block of a basin ruin's template stands at its place in the ruin's box. */
    private static void assertHoldsTheTemplate(GameTestHelper helper, ServerLevel lunar, BasinRuin ruin,
            BoundingBox box) {
        StructureTemplate template = lunar.getServer().getStructureTemplateManager()
                .getOrCreate(Identifier.parse(ruin.template()));
        CompoundTag saved = template.save(new CompoundTag());
        HolderGetter<Block> blocks = lunar.registryAccess().lookupOrThrow(Registries.BLOCK);
        ListTag palette = saved.getListOrEmpty("palette");
        List<BlockState> states = new ArrayList<>();
        for (int index = 0; index < palette.size(); index++) {
            states.add(NbtUtils.readBlockState(blocks, palette.getCompoundOrEmpty(index)));
        }
        ListTag laid = saved.getListOrEmpty("blocks");
        for (int index = 0; index < laid.size(); index++) {
            CompoundTag block = laid.getCompoundOrEmpty(index);
            BlockState expected = states.get(block.getIntOr("state", 0));
            if (expected.isAir() || expected.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            ListTag pos = block.getListOrEmpty("pos");
            BlockPos at = new BlockPos(box.minX() + pos.getIntOr(0, 0), box.minY() + pos.getIntOr(1, 0),
                    box.minZ() + pos.getIntOr(2, 0));
            BlockState stands = lunar.getBlockState(at);
            helper.assertTrue(stands.is(expected.getBlock()), String.format(RUIN_BLOCK, ruin.template(), at,
                    expected.getBlock(), stands));
        }
    }

    /** Asserts a landmark's box holds its mark, and a nest's its cache. */
    private static void assertHoldsTheMark(GameTestHelper helper, ServerLevel lunar, Landmark landmark,
            BoundingBox box) {
        Block mark = LANDMARK_MARKS.get(landmark.structure());
        boolean marked = false;
        boolean cache = false;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            marked |= lunar.getBlockState(at).is(mark);
            cache |= lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity;
        }
        helper.assertTrue(marked, String.format(LANDMARK_MARK, landmark.structure(), box.getCenter(), mark, box));
        if ("goo:eldritch_nest".equals(landmark.structure())) {
            helper.assertTrue(cache, String.format(NEST_CACHE, box.getCenter(), box));
        }
    }

    /**
     * Asserts a warren ruin lays each block of its shape as its part in its material and style, and that every alien
     * block in its box carries that material and every pillar that style.
     */
    private static void assertLaysTheRuin(GameTestHelper helper, ServerLevel lunar, BlockPos origin, GalleryPlot plot,
            WarrenRuin warren, BoundingBox box) {
        for (LaidBlock laid : laidBlocks(warren)) {
            BlockPos at = laidPos(origin, plot, laid);
            BlockState stands = lunar.getBlockState(at);
            Block expected = partBlock(laid.placement().part());
            helper.assertTrue(stands.is(expected), String.format(WARREN_BLOCK, plot.entry().sign(), at, expected,
                    stands));
        }
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            BlockState stands = lunar.getBlockState(at);
            boolean wrongMaterial = stands.hasProperty(AlienMaterialBlock.MATERIAL)
                    && stands.getValue(AlienMaterialBlock.MATERIAL) != warren.material();
            boolean wrongStyle = stands.hasProperty(AlienPillarBlock.STYLE)
                    && stands.getValue(AlienPillarBlock.STYLE) != warren.style();
            helper.assertFalse(wrongMaterial || wrongStyle, String.format(WARREN_LOOK, plot.entry().sign(),
                    at.immutable(), warren.material(), warren.style(), stands));
        }
    }

    private static List<LaidBlock> laidBlocks(WarrenRuin warren) {
        return LunarGalleryBuilder.lookOf(warren).lay(warren.shape());
    }

    /** Where a warren ruin's block is laid: its offset from the first open block over the plot's centre. */
    private static BlockPos laidPos(BlockPos origin, GalleryPlot plot, LaidBlock laid) {
        return LabBuilder.worldPos(origin, plot.centre()).above()
                .offset(laid.placement().dx(), laid.placement().dy(), laid.placement().dz());
    }

    private static Block partBlock(Part part) {
        return switch (part) {
            case PLAIN -> GooBlocks.ALIEN_STONE.get();
            case PILLAR, PILLAR_LYING -> GooBlocks.ALIEN_PILLAR.get();
            case GLYPH -> GooBlocks.ALIEN_GLYPH.get();
            case TILE -> GooBlocks.ALIEN_TILE.get();
            case MARKER -> GooBlocks.MONOLITH_MARKER.get();
        };
    }

    private static List<LabOffset> rimCorners(LabBox plot) {
        LabOffset min = plot.min();
        LabOffset max = plot.max();
        return List.of(new LabOffset(min.x(), 0, min.z()), new LabOffset(max.x(), 0, min.z()),
                new LabOffset(min.x(), 0, max.z()), new LabOffset(max.x(), 0, max.z()));
    }

    private static List<String> signLines(ServerLevel lunar, BlockPos at) {
        List<String> lines = new ArrayList<>();
        if (lunar.getBlockEntity(at) instanceof SignBlockEntity sign) {
            sign.getText(SignTextSlot.FRONT).getMessages(false).forEach(line -> lines.add(line.getString()));
        }
        return lines;
    }

    private static BlockState parse(ServerLevel lunar, String state) {
        try {
            return BlockStateParser.parseForBlock(lunar.registryAccess().lookupOrThrow(Registries.BLOCK), state, false)
                    .blockState();
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(state, e);
        }
    }
}
