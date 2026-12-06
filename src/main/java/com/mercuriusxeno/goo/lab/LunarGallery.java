package com.mercuriusxeno.goo.lab;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.PillarStyle;
import com.mercuriusxeno.goo.lab.GalleryExhibit.BasinNest;
import com.mercuriusxeno.goo.lab.GalleryExhibit.BasinRuin;
import com.mercuriusxeno.goo.lab.GalleryExhibit.CityBuilding;
import com.mercuriusxeno.goo.lab.GalleryExhibit.Craft;
import com.mercuriusxeno.goo.lab.GalleryExhibit.Gateway;
import com.mercuriusxeno.goo.lab.GalleryExhibit.IceCavern;
import com.mercuriusxeno.goo.lab.GalleryExhibit.Landmark;
import com.mercuriusxeno.goo.lab.GalleryExhibit.RuinField;
import com.mercuriusxeno.goo.lab.GalleryExhibit.WarrenRuin;
import com.mercuriusxeno.goo.lunar.BasinNests;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.CrashedCraft;
import com.mercuriusxeno.goo.lunar.EldritchBuildings;
import com.mercuriusxeno.goo.lunar.EldritchGateways;
import com.mercuriusxeno.goo.lunar.IceCaverns;
import com.mercuriusxeno.goo.lunar.RuinFields;
import com.mercuriusxeno.goo.lunar.WarrenRuinShapes;
import com.mercuriusxeno.goo.lunar.WarrenRuinShapes.Shape;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Goo Lab's lunar gallery: one list of every lunar structure and varietal, and the rows of plots it is laid in on a
 * flat pad in goo:lunar, each plot spaced from the next so no two exhibits touch. A thread landing a new structure or
 * varietal adds its entry here, one line each, and the gallery guard fails the suite until it does.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 * decision thread-landing-a-structure-adds-it-to-the-gallery
 */
public final class LunarGallery {

    /**
     * The world position of the gallery's origin in goo:lunar: its pad's top, far from the lunar gametests' spots, low
     * enough that its cleared air ends under the lunar world's top at y 159.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     */
    public static final LabOffset WORLD_ORIGIN = new LabOffset(-3072, 90, 3072);
    /** How deep the pad stands under its top, deep enough for the deepest exhibit's footing. */
    static final int PAD_DEPTH = 12;
    /** How high over the pad's top the gallery clears the air, over the tallest exhibit, a cathedral's spire. */
    static final int AIR_HEIGHT = 66;
    /** The floored ring each plot keeps round its exhibit's reach. */
    static final int RIM = 1;
    /** The walkway between two plots side by side. */
    static final int PLOT_GAP = 1;
    /** The walkway between two rows, the signs standing in its first course. */
    static final int ROW_GAP = 2;
    /** The widest a row stands before the next row starts. */
    static final int ROW_WIDTH = 120;
    /** The walkway round the whole gallery. */
    static final int MARGIN = 4;
    /** The block the pad is laid in outside every plot. */
    static final String WALKWAY = "goo:anorthosite";

    private static final String BASIN_RUIN = "Basin ruin";
    private static final String WARREN_RUIN = "Warren ruin";
    private static final String BASIN_RUINS_ROW = "basin ruins";
    private static final String ICE_CAVERN = "Ice cavern";
    private static final String ICE_CAVERNS_ROW = "basin ice caverns";
    private static final String CRASHED_CRAFT = "Crashed craft";
    private static final String CRASHED_CRAFT_ROW = "basin crashed craft";
    private static final String BASIN_NEST = "Basin nest";
    private static final String BASIN_NESTS_ROW = "basin nests";
    private static final String LANDMARKS_ROW = "landmarks";
    /** A vault or a split ruin, 17 blocks across. */
    private static final int SMALL_RUIN_REACH = 8;
    /** A hall or a tower ruin, up to 31 blocks across. */
    private static final int LONG_RUIN_REACH = 15;
    /** A meteorite's crater radius. */
    private static final int METEORITE_REACH = 7;
    /** An eldritch nest's mound radius, rounded up. */
    private static final int NEST_REACH = 7;
    /** A monolith's slab, its footing apron and its pool ring. */
    private static final int MONOLITH_REACH = 4;
    /** A warrens ruin shape, up to five blocks across. */
    private static final int WARREN_RUIN_REACH = 2;
    /** A plot's two sides round its centre. */
    private static final int SIDES = 2;
    /** The basin ruin pool's template folder. */
    private static final String RUIN_TEMPLATES = "goo:lunar_ruin/";
    private static final String WORD_GAP = " ";
    private static final String ELDRITCH = "Eldritch ";
    private static final String ELDRITCH_ROW = "eldritch ";
    private static final String ROW_PLURAL = "s";
    /** A seed whose second bit sets an altar holding alien tech. */
    private static final long ALTAR_TECH_SEED = 2L;
    /** An odd seed builds a dome 7 across, the larger of its two sizes. */
    private static final long LARGE_DOME_SEED = 1L;
    /** The gallery's row of huts holds four. */
    private static final int GALLERY_ROW_HUTS = 4;
    /** The gallery's nave reaches 24 blocks east of its origin, 30 long; its other cathedrals keep to the least span. */
    private static final int NAVE_SPAN = 24;
    private static final int CATHEDRAL_SPAN = 19;
    private static final String RUIN_FIELD = "Ruin field";
    private static final String ELDRITCH_GATEWAY = "Eldritch gateway";
    private static final String ELDRITCH_GATEWAYS_ROW = "eldritch gateways";
    /** A gateway's road runs this far north and south of the plot's centre, past its arch's legs. */
    public static final int GATEWAY_ROAD_REACH = 3;
    private static final String RUIN_FIELDS_ROW = "eldritch ruin fields";

    /** Every structure the gallery shows one by one, a line each; the warrens ruins' grid follows them. */
    private static final List<GalleryEntry> STRUCTURES = List.of(
            basinRuin("vault", SMALL_RUIN_REACH),
            basinRuin("hall", LONG_RUIN_REACH),
            basinRuin("tower", LONG_RUIN_REACH),
            basinRuin("split", SMALL_RUIN_REACH),
            iceCavern(IceCaverns.Varietal.FROZEN_LAKE),
            iceCavern(IceCaverns.Varietal.SEALED_VAULT),
            iceCavern(IceCaverns.Varietal.ICE_FISSURE),
            craft(CrashedCraft.Varietal.NOSE_DOWN),
            craft(CrashedCraft.Varietal.SKID),
            craft(CrashedCraft.Varietal.BROKEN),
            craft(CrashedCraft.Varietal.POD),
            basinNest(BasinNests.Varietal.BURROW),
            basinNest(BasinNests.Varietal.BUILDING_NEST),
            basinNest(BasinNests.Varietal.HIVE),
            basinNest(BasinNests.Varietal.PIT),
            landmark("Meteorite", "goo:meteorite", GalleryGround.MARIA, METEORITE_REACH),
            landmark("Eldritch nest", "goo:eldritch_nest", GalleryGround.ELDRITCH_GROUND, NEST_REACH),
            landmark("Monolith", "goo:monolith", GalleryGround.ELDRITCH_GROUND, MONOLITH_REACH),
            building(BuildingVarietal.DOME, LARGE_DOME_SEED, 1),
            building(BuildingVarietal.STILT, 0L, 1),
            building(BuildingVarietal.RUINED, 0L, 1),
            building(BuildingVarietal.ROW, 0L, GALLERY_ROW_HUTS),
            building(BuildingVarietal.ALTAR, ALTAR_TECH_SEED, 1),
            building(BuildingVarietal.SUNKEN, 0L, 1),
            building(BuildingVarietal.MONOLITH, 0L, 1),
            building(BuildingVarietal.ROOFED, 0L, 1),
            building(BuildingVarietal.NEEDLE, 0L, 1),
            building(BuildingVarietal.BROKEN, 0L, 1),
            building(BuildingVarietal.RING, 0L, 1),
            building(BuildingVarietal.HUMMING, 0L, 1),
            building(BuildingVarietal.BURIED, 0L, 1),
            building(BuildingVarietal.SHAFT, 0L, 1),
            building(BuildingVarietal.BREACHED, 0L, 1),
            building(BuildingVarietal.CLUSTER, 0L, 1),
            building(BuildingVarietal.HOLLOW, 0L, 1),
            building(BuildingVarietal.THORN, 0L, 1),
            building(BuildingVarietal.SPLIT, 0L, 1),
            building(BuildingVarietal.FALLEN, 0L, 1),
            building(BuildingVarietal.HALL, 0L, 1),
            building(BuildingVarietal.COLLAPSED, 0L, 1),
            building(BuildingVarietal.DEPOT, 0L, 1),
            building(BuildingVarietal.YARD, 0L, 1),
            building(BuildingVarietal.NAVE, 0L, NAVE_SPAN),
            building(BuildingVarietal.DOMED, 0L, CATHEDRAL_SPAN),
            building(BuildingVarietal.TWISTED, 0L, CATHEDRAL_SPAN),
            building(BuildingVarietal.WATCH, 0L, 1),
            building(BuildingVarietal.RUINED_TOWER, 0L, 1),
            building(BuildingVarietal.BEACON_TOWER, 0L, 1),
            building(BuildingVarietal.TWIN, 0L, 1),
            building(BuildingVarietal.RING_PLAZA, 0L, 1),
            building(BuildingVarietal.MACHINE_PLAZA, 0L, 1),
            building(BuildingVarietal.FOUNTAIN_PLAZA, 0L, 1),
            building(BuildingVarietal.SLAB, 0L, 1),
            building(BuildingVarietal.PAIR, 0L, 1),
            building(BuildingVarietal.FLOATING, 0L, 1),
            building(BuildingVarietal.TOPPLED, 0L, 1),
            building(BuildingVarietal.BURROW, 0L, 1),
            building(BuildingVarietal.BUILDING_NEST, 0L, 1),
            building(BuildingVarietal.HIVE, 0L, 1),
            building(BuildingVarietal.PIT, 0L, 1),
            gateway(EldritchGateways.Kind.PLAIN),
            gateway(EldritchGateways.Kind.TECH),
            gateway(EldritchGateways.Kind.BROKEN));

    private LunarGallery() {
    }

    /**
     * Answers every entry the gallery shows, in the order it lays them: the basin ruins, the basin ice caverns, the
     * basin crashed craft, the basin nests, the landmarks, the eldritch
     * huts, eldritch ground's ruin fields, then the warrens ruins as one row per shape and pillar style across every
     * material.
     *
     * @return the entries
     */
    public static List<GalleryEntry> entries() {
        List<GalleryEntry> entries = new ArrayList<>(STRUCTURES);
        for (RuinFields.Varietal varietal : RuinFields.Varietal.values()) {
            entries.add(ruinField(varietal));
        }
        for (Shape shape : WarrenRuinShapes.ALL) {
            for (PillarStyle style : PillarStyle.values()) {
                for (AlienMaterial material : AlienMaterial.values()) {
                    entries.add(warrenRuin(shape, material, style));
                }
            }
        }
        return List.copyOf(entries);
    }

    /**
     * Lays entries in rows: each row runs along x until it would pass {@link #ROW_WIDTH} or the next entry names
     * another row, each plot a square round its exhibit's reach and rim, with its sign in the walkway at its front.
     *
     * @param entries the entries, in order
     * @return each entry's plot
     */
    public static List<GalleryPlot> plots(List<GalleryEntry> entries) {
        List<GalleryPlot> plots = new ArrayList<>();
        int x = 0;
        int rowZ = 0;
        int rowDepth = 0;
        String row = null;
        for (GalleryEntry entry : entries) {
            int size = plotSize(entry);
            if (row != null && (!entry.row().equals(row) || x + size > ROW_WIDTH)) {
                rowZ += rowDepth + ROW_GAP;
                x = 0;
                rowDepth = 0;
            }
            row = entry.row();
            int middle = entry.reach() + RIM;
            LabBox plot = new LabBox(new LabOffset(x, 1 - PAD_DEPTH, rowZ),
                    new LabOffset(x + size - 1, AIR_HEIGHT, rowZ + size - 1));
            plots.add(new GalleryPlot(entry, new LabOffset(x + middle, 0, rowZ + middle), plot,
                    new LabOffset(x + middle, 1, rowZ + size)));
            x += size + PLOT_GAP;
            rowDepth = Math.max(rowDepth, size);
        }
        return List.copyOf(plots);
    }

    /**
     * Answers the gallery's whole footprint: every plot and the walkway round them, from the pad's bottom to the top of
     * the cleared air.
     *
     * @param plots the plots
     * @return the footprint, in offsets from the gallery's origin
     */
    public static LabBox bounds(List<GalleryPlot> plots) {
        int maxX = plots.stream().mapToInt(plot -> plot.plot().max().x()).max().orElse(0);
        int maxZ = plots.stream().mapToInt(plot -> plot.plot().max().z()).max().orElse(0);
        return new LabBox(new LabOffset(-MARGIN, 1 - PAD_DEPTH, -MARGIN),
                new LabOffset(maxX + MARGIN, AIR_HEIGHT, maxZ + ROW_GAP + MARGIN));
    }

    private static int plotSize(GalleryEntry entry) {
        return SIDES * (entry.reach() + RIM) + 1;
    }

    private static GalleryEntry basinRuin(String template, int reach) {
        return new GalleryEntry(List.of(BASIN_RUIN, template), GalleryGround.SHADOWED_BASINS,
                new BasinRuin(RUIN_TEMPLATES + template), reach, BASIN_RUINS_ROW);
    }

    /**
     * An ice cavern's entry in the shadowed basins, reaching as far as its varietal does round the plot's centre.
     * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
     *
     * @param varietal the ice cavern
     * @return the entry
     */
    private static GalleryEntry iceCavern(IceCaverns.Varietal varietal) {
        return new GalleryEntry(List.of(ICE_CAVERN, varietal.spoken()), GalleryGround.SHADOWED_BASINS,
                new IceCavern(varietal), IceCaverns.reach(varietal), ICE_CAVERNS_ROW);
    }

    /**
     * A crashed craft's entry in the shadowed basins, lying wrecked and facing east, reaching as far as its parts do
     * round the plot's centre.
     * decision basin-craft-come-as-nose-down-skid-broken-and-pod
     *
     * @param varietal the craft
     * @return the entry
     */
    private static GalleryEntry craft(CrashedCraft.Varietal varietal) {
        int reach = CrashedCraft.design(varietal, true).keySet().stream()
                .mapToInt(spot -> Math.max(Math.abs(spot.dx()), Math.abs(spot.dz()))).max().orElse(0);
        return new GalleryEntry(List.of(CRASHED_CRAFT, varietal.spoken()), GalleryGround.SHADOWED_BASINS,
                new Craft(varietal), reach, CRASHED_CRAFT_ROW);
    }

    /**
     * A basin nest's entry in the shadowed basins, reaching as far as its eldritch ground design does from the plot's
     * centre.
     * decision eldritch-nests-come-as-burrow-building-hive-and-pit
     *
     * @param varietal the nest
     * @return the entry
     */
    private static GalleryEntry basinNest(BasinNests.Varietal varietal) {
        BasinNest nest = new BasinNest(varietal);
        int reach = centredDesign(nest.building()).stream()
                .mapToInt(block -> Math.max(Math.abs(block.dx()), Math.abs(block.dz()))).max().orElse(0);
        return new GalleryEntry(List.of(BASIN_NEST, varietal.spoken()), GalleryGround.SHADOWED_BASINS, nest, reach,
                BASIN_NESTS_ROW);
    }

    private static GalleryEntry landmark(String name, String structure, GalleryGround ground, int reach) {
        return new GalleryEntry(List.of(name, ground.signName()), ground, new Landmark(structure), reach,
                LANDMARKS_ROW);
    }

    /**
     * An eldritch building's entry, signed with its family and varietal and set in its family's row, reaching as far as
     * its design does from the plot's centre once the gallery centres it.
     * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
     * decision eldritch-shrines-come-as-altar-sunken-monolith-and-roofed
     * decision eldritch-obelisks-come-as-needle-broken-ring-and-humming
     * decision eldritch-bunkers-come-as-buried-shaft-breached-and-cluster
     * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
     * decision eldritch-warehouses-come-as-hall-collapsed-depot-and-yard
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     * decision eldritch-towers-come-as-watch-ruined-beacon-and-twin
     * decision eldritch-plazas-center-an-obelisk-ring-a-machine-or-a-goo-fountain
     * decision lunar-monoliths-come-as-slab-pair-floating-and-toppled
     * decision eldritch-nests-come-as-burrow-building-hive-and-pit
     *
     * @param varietal the building
     * @param seed     the building's seed, which sizes and dresses it
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     * @return the entry
     */
    private static GalleryEntry building(BuildingVarietal varietal, long seed, int span) {
        CityBuilding building = new CityBuilding(varietal, seed, span);
        int reach = centredDesign(building).stream()
                .mapToInt(block -> Math.max(Math.abs(block.dx()), Math.abs(block.dz()))).max().orElse(0);
        String family = varietal.family().name().toLowerCase(Locale.ROOT);
        return new GalleryEntry(List.of(ELDRITCH + family, varietal.spoken()), GalleryGround.ELDRITCH_GROUND, building,
                reach, ELDRITCH_ROW + family + ROW_PLURAL);
    }

    /**
     * How far west of its plot's centre an eldritch building's origin stands, so its design centres there: a row's
     * first hut stands at its origin and the rest east of it.
     *
     * @param building the building
     * @return the distance west
     */
    public static int originWestOfCentre(CityBuilding building) {
        List<EldritchBuildings.Block> blocks = EldritchBuildings.design(building.varietal(), building.seed(), building.span());
        int west = blocks.stream().mapToInt(EldritchBuildings.Block::dx).min().orElse(0);
        int east = blocks.stream().mapToInt(EldritchBuildings.Block::dx).max().orElse(0);
        return (west + east) / SIDES;
    }

    private static List<EldritchBuildings.Block> centredDesign(CityBuilding building) {
        int shift = originWestOfCentre(building);
        return EldritchBuildings.design(building.varietal(), building.seed(), building.span()).stream()
                .map(block -> new EldritchBuildings.Block(block.dx() - shift, block.dy(), block.dz(), block.part(),
                        block.wiring()))
                .toList();
    }

    /**
     * A ruin field shape's entry on eldritch ground, reaching as far as its blocks do from the plot's centre.
     * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
     *
     * @param varietal the shape
     * @return the entry
     */
    private static GalleryEntry ruinField(RuinFields.Varietal varietal) {
        int reach = RuinFields.laid(varietal, false).stream()
                .mapToInt(block -> Math.max(Math.abs(block.dx()), Math.abs(block.dz()))).max().orElse(0);
        return new GalleryEntry(List.of(RUIN_FIELD, varietal.spoken()), GalleryGround.ELDRITCH_GROUND,
                new RuinField(varietal), reach, RUIN_FIELDS_ROW);
    }

    /**
     * A gateway's entry on eldritch ground, its arch over a short road through the plot's centre.
     * decision eldritch-gateways-come-as-plain-tech-and-broken
     *
     * @param kind the gateway
     * @return the entry
     */
    private static GalleryEntry gateway(EldritchGateways.Kind kind) {
        return new GalleryEntry(List.of(ELDRITCH_GATEWAY, kind.spoken()), GalleryGround.ELDRITCH_GROUND, new Gateway(kind),
                GATEWAY_ROAD_REACH, ELDRITCH_GATEWAYS_ROW);
    }

    private static GalleryEntry warrenRuin(Shape shape, AlienMaterial material, PillarStyle style) {
        return new GalleryEntry(List.of(WARREN_RUIN, spoken(shape.name()), spoken(material.getSerializedName()),
                spoken(style.getSerializedName())), GalleryGround.WARRENS, new WarrenRuin(shape, material, style),
                WARREN_RUIN_REACH, WARREN_RUIN + WORD_GAP + shape.name() + WORD_GAP + style.getSerializedName());
    }

    private static String spoken(String key) {
        return key.replace('_', ' ').toLowerCase(Locale.ROOT);
    }
}
