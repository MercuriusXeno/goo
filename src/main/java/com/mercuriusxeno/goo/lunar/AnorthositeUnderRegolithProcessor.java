package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Lays anorthosite under the regolith a template would leave over air: where a cell the template opens to air
 * stands under a cell it leaves to the world, and the world holds regolith there, that regolith becomes anorthosite,
 * as lunar's surface rule lays anorthosite under the regolith a cave leaves over air. A ruin sunk into a slope opens
 * its rooms under ground the surface rule laid before the ruin carved them, so this runs last in a ruin's list, over
 * the cells every other processor settled.
 * decision regolith-falls-like-sand-and-generates-on-solid-ground
 */
public final class AnorthositeUnderRegolithProcessor implements StructureProcessor {

    /** The one processor, which holds no settings. */
    public static final AnorthositeUnderRegolithProcessor INSTANCE = new AnorthositeUnderRegolithProcessor();
    /** goo:anorthosite_under_regolith's codec. */
    public static final MapCodec<AnorthositeUnderRegolithProcessor> CODEC = MapCodec.unit(INSTANCE);

    private AnorthositeUnderRegolithProcessor() {
    }

    @Override
    public MapCodec<? extends StructureProcessor> codec() {
        return CODEC;
    }

    @Override
    public List<StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position,
            BlockPos referencePos, List<StructureBlockInfo> originalBlockInfoList,
            List<StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
        List<BlockPos> regolith = regolithOverOpenCells(processedBlockInfoList,
                above -> level.getBlockState(above).is(GooBlocks.REGOLITH.get()));
        if (regolith.isEmpty()) {
            return processedBlockInfoList;
        }
        List<StructureBlockInfo> settled = new ArrayList<>(processedBlockInfoList);
        for (BlockPos above : regolith) {
            settled.add(new StructureBlockInfo(above, GooBlocks.ANORTHOSITE.get().defaultBlockState(), null));
        }
        return settled;
    }

    /**
     * Each spot over a cell the template opens to air that the template leaves to the world and the world holds
     * regolith at.
     *
     * @param cells     the template's settled cells, each at its world position
     * @param regolith  whether the world holds regolith at a spot
     * @return the spots whose regolith would stand over the template's air
     */
    static List<BlockPos> regolithOverOpenCells(List<StructureBlockInfo> cells, Predicate<BlockPos> regolith) {
        Set<BlockPos> placed = cells.stream().map(StructureBlockInfo::pos).collect(Collectors.toSet());
        List<BlockPos> over = new ArrayList<>();
        for (StructureBlockInfo cell : cells) {
            BlockPos above = cell.pos().above();
            if (cell.state().isAir() && !placed.contains(above) && regolith.test(above)) {
                over.add(above);
            }
        }
        return over;
    }
}
