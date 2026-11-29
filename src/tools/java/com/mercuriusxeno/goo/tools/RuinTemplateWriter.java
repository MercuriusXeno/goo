package com.mercuriusxeno.goo.tools;

import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes the shadowed basins' ruin templates from the designs {@link RuinDesigns} draws, each a structure template
 * .nbt under the folder the first argument names, {@code src/main/resources/data/goo/structure} when none. Run by
 * {@code ./gradlew generateRuinTemplates}.
 * decision basin-ruin-is-rebuilt-from-alien-structure-blocks
 */
public final class RuinTemplateWriter {

    private static final String DEFAULT_TARGET = "src/main/resources/data/goo/structure";
    private static final String JSON_WORLD_VERSION = "world_version";
    private static final String NBT = ".nbt";

    private RuinTemplateWriter() {
    }

    /**
     * Writes every ruin template into the folder the first argument names.
     *
     * @param args the target folder, optional
     * @throws IOException when a file cannot be written
     */
    public static void main(String[] args) throws IOException {
        JsonObject gameVersion = LabTemplateWriter.readGameVersion();
        int dataVersion = gameVersion.get(JSON_WORLD_VERSION).getAsInt();
        Path target = Path.of(args.length > 0 ? args[0] : DEFAULT_TARGET);
        for (RuinDesign design : RuinDesigns.all()) {
            Path file = target.resolve(design.path() + NBT);
            Files.createDirectories(file.getParent());
            NbtIo.writeCompressed(template(design, dataVersion), file);
        }
    }

    /**
     * Builds a template's root compound: its size, the palette of every cell its legend uses, one block entry per
     * cell, a chest's loot table as its block entity, and no entities.
     *
     * @param design      the design
     * @param dataVersion the game's world data version
     * @return the template's root compound
     */
    static CompoundTag template(RuinDesign design, int dataVersion) {
        for (int y = 0; y < design.height(); y++) {
            String[] layer = design.layers()[y];
            for (int z = 0; z < layer.length; z++) {
                if (layer.length != design.depth() || layer[z].length() != design.width()) {
                    throw new IllegalArgumentException(design.path() + "'s layer " + y + " row " + z + " should be "
                            + design.width() + " cells in a layer of " + design.depth() + " rows");
                }
            }
        }
        Map<Character, Integer> paletteIndex = new LinkedHashMap<>();
        ListTag palette = new ListTag();
        ListTag blocks = new ListTag();
        for (int y = 0; y < design.height(); y++) {
            for (int z = 0; z < design.depth(); z++) {
                for (int x = 0; x < design.width(); x++) {
                    char symbol = design.at(x, y, z);
                    RuinDesign.Cell cell = design.legend().get(symbol);
                    if (cell == null) {
                        throw new IllegalArgumentException(design.path() + " draws '" + symbol + "' at " + x + ", " + y
                                + ", " + z + ", which its legend does not name");
                    }
                    int state = paletteIndex.computeIfAbsent(symbol, unused -> {
                        palette.add(paletteEntry(cell));
                        return palette.size() - 1;
                    });
                    blocks.add(blockEntry(x, y, z, state, cell));
                }
            }
        }
        CompoundTag root = new CompoundTag();
        root.putInt("DataVersion", dataVersion);
        root.put("size", position(design.width(), design.height(), design.depth()));
        root.put("palette", palette);
        root.put("blocks", blocks);
        root.put("entities", new ListTag());
        return root;
    }

    /** A palette entry in the keys this game's NbtUtils.readBlockState reads, since a current template is not fixed up. */
    private static CompoundTag paletteEntry(RuinDesign.Cell cell) {
        CompoundTag entry = new CompoundTag();
        entry.putString("id", cell.block());
        if (cell.properties().length > 0) {
            CompoundTag properties = new CompoundTag();
            for (int pair = 0; pair < cell.properties().length; pair += 2) {
                properties.putString(cell.properties()[pair], cell.properties()[pair + 1]);
            }
            entry.put("properties", properties);
        }
        return entry;
    }

    private static CompoundTag blockEntry(int x, int y, int z, int state, RuinDesign.Cell cell) {
        CompoundTag block = new CompoundTag();
        block.put("pos", position(x, y, z));
        block.putInt("state", state);
        if (cell.lootTable() != null) {
            CompoundTag entity = new CompoundTag();
            entity.putString("id", cell.block());
            entity.putString("LootTable", cell.lootTable());
            block.put("nbt", entity);
        }
        return block;
    }

    private static ListTag position(int x, int y, int z) {
        ListTag position = new ListTag();
        position.add(IntTag.valueOf(x));
        position.add(IntTag.valueOf(y));
        position.add(IntTag.valueOf(z));
        return position;
    }
}
