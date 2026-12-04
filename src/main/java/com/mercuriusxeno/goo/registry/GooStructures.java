package com.mercuriusxeno.goo.registry;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.lunar.AnorthositeUnderRegolithProcessor;
import com.mercuriusxeno.goo.lunar.BasinSitesStructure;
import com.mercuriusxeno.goo.lunar.CraftPiece;
import com.mercuriusxeno.goo.lunar.DarkSideSpread;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchCityStructure;
import com.mercuriusxeno.goo.lunar.EldritchLotPiece;
import com.mercuriusxeno.goo.lunar.IceCavernPiece;
import com.mercuriusxeno.goo.lunar.LandmarkStructure;
import com.mercuriusxeno.goo.lunar.MeteoritePiece;
import com.mercuriusxeno.goo.lunar.MonolithPiece;
import com.mercuriusxeno.goo.lunar.NestPiece;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

/**
 * Registers the structure types and structure piece types goo's worldgen JSON names.
 */
public final class GooStructures {

    /**
     * Deferred register for structure types.
     */
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Goo.MODID);
    /**
     * Deferred register for structure piece types.
     */
    public static final DeferredRegister<StructurePieceType> PIECE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Goo.MODID);

    /**
     * {@code goo:meteorite}, a fallen meteorite in its scorched crater on lunar's surface.
     * decision lunar-holds-meteorites-eldritch-nests-monoliths-and-ruins
     */
    public static final DeferredHolder<StructureType<?>, StructureType<LandmarkStructure>> METEORITE =
            STRUCTURE_TYPES.register("meteorite", () -> landmark(MeteoritePiece::new, GooStructures::meteorite));
    /** The meteorite's one piece. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> METEORITE_PIECE =
            PIECE_TYPES.register("meteorite", () -> (StructurePieceType.ContextlessType) MeteoritePiece::new);

    /**
     * {@code goo:eldritch_nest}, a hollow sculk mound where the eldritch gather on lunar's surface.
     * decision lunar-holds-meteorites-eldritch-nests-monoliths-and-ruins
     */
    public static final DeferredHolder<StructureType<?>, StructureType<LandmarkStructure>> ELDRITCH_NEST =
            STRUCTURE_TYPES.register("eldritch_nest", () -> landmark(NestPiece::new, GooStructures::eldritchNest));
    /** The nest's one piece. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> NEST_PIECE =
            PIECE_TYPES.register("eldritch_nest", () -> (StructurePieceType.ContextlessType) NestPiece::new);

    /**
     * {@code goo:monolith}, a tall, alien standing stone on lunar's open ground.
     * decision lunar-holds-meteorites-eldritch-nests-monoliths-and-ruins
     */
    public static final DeferredHolder<StructureType<?>, StructureType<LandmarkStructure>> MONOLITH =
            STRUCTURE_TYPES.register("monolith", () -> landmark(MonolithPiece::new, GooStructures::monolith));
    /** The monolith's one piece. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> MONOLITH_PIECE =
            PIECE_TYPES.register("monolith", () -> (StructurePieceType.ContextlessType) MonolithPiece::new);

    /**
     * {@code goo:eldritch_city}, eldritch ground's field of alien buildings, linked by roads and walls.
     * decision eldritch-ground-is-a-massive-field-of-alien-buildings
     */
    public static final DeferredHolder<StructureType<?>, StructureType<EldritchCityStructure>> ELDRITCH_CITY =
            STRUCTURE_TYPES.register("eldritch_city", GooStructures::eldritchCityType);
    /** One building of the city. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ELDRITCH_BUILDING_PIECE =
            PIECE_TYPES.register("eldritch_building", () -> (StructurePieceType.ContextlessType) EldritchBuildingPiece::new);
    /** The street round one building of the city. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ELDRITCH_LOT_PIECE =
            PIECE_TYPES.register("eldritch_lot", () -> (StructurePieceType.ContextlessType) EldritchLotPiece::new);

    /**
     * {@code goo:basin_sites}, the shadowed basins' sites, 30 to 50 blocks apart.
     * decision shadowed-basins-hold-void-ruins-ice-caverns-crashed-craft-and-nests
     */
    public static final DeferredHolder<StructureType<?>, StructureType<BasinSitesStructure>> BASIN_SITES =
            STRUCTURE_TYPES.register("basin_sites", GooStructures::basinSitesType);
    /**
     * A basin site's ice cavern.
     * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
     */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ICE_CAVERN_PIECE =
            PIECE_TYPES.register("ice_cavern", () -> (StructurePieceType.ContextlessType) IceCavernPiece::new);
    /**
     * A crashed alien craft, a basin site's or a hangar's.
     * decision basin-craft-come-as-nose-down-skid-broken-and-pod
     */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CRAFT_PIECE =
            PIECE_TYPES.register("crashed_craft", () -> (StructurePieceType.ContextlessType) CraftPiece::new);

    /**
     * Deferred register for structure placement types.
     */
    public static final DeferredRegister<MapCodec<? extends StructurePlacement>> PLACEMENT_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, Goo.MODID);

    /**
     * {@code goo:dark_side_spread}, a random spread at a spacing for each side of the moon.
     * decision dark-side-is-an-endless-night-of-eldritch-rich-in-void-and-xeno
     */
    public static final DeferredHolder<MapCodec<? extends StructurePlacement>, MapCodec<DarkSideSpread>>
            DARK_SIDE_SPREAD = PLACEMENT_TYPES.register("dark_side_spread", () -> DarkSideSpread.CODEC);

    /**
     * Deferred register for structure processor types.
     */
    public static final DeferredRegister<MapCodec<? extends StructureProcessor>> PROCESSOR_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, Goo.MODID);

    /**
     * {@code goo:anorthosite_under_regolith}, anorthosite under the regolith a ruin would leave over its open rooms.
     * decision regolith-falls-like-sand-and-generates-on-solid-ground
     */
    public static final DeferredHolder<MapCodec<? extends StructureProcessor>,
            MapCodec<AnorthositeUnderRegolithProcessor>> ANORTHOSITE_UNDER_REGOLITH =
            PROCESSOR_TYPES.register("anorthosite_under_regolith", () -> AnorthositeUnderRegolithProcessor.CODEC);

    private GooStructures() {
    }

    private static StructureType<LandmarkStructure> landmark(LandmarkStructure.PieceFactory pieces,
            Supplier<StructureType<?>> type) {
        MapCodec<LandmarkStructure> codec = LandmarkStructure.codec(pieces, type);
        return () -> codec;
    }

    private static StructureType<EldritchCityStructure> eldritchCityType() {
        return () -> EldritchCityStructure.CODEC;
    }

    private static StructureType<BasinSitesStructure> basinSitesType() {
        return () -> BasinSitesStructure.CODEC;
    }

    private static StructureType<?> meteorite() {
        return METEORITE.get();
    }

    private static StructureType<?> eldritchNest() {
        return ELDRITCH_NEST.get();
    }

    private static StructureType<?> monolith() {
        return MONOLITH.get();
    }
}
