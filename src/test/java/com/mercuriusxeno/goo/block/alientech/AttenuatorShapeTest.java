package com.mercuriusxeno.goo.block.alientech;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The attenuator's shape is the boxes its blockstate draws, the plate, the switch torch at its amount's step and the
 * button, turned as the blockstate turns them, for every back, amount, mode and lit state, so a click lands on the
 * part it aims at (operator ruling 2026-11-28: the model is what a click hits).
 * decision attenuator-works-like-the-metronome
 */
class AttenuatorShapeTest {

    private static final double CELL = 16;
    private static final double INSET = 0.05;
    private static final double SAME = 1e-6;
    private static final int QUARTER = 90;
    /** The plate, the switch torch and the button: the solid boxes every state draws. */
    private static final int SOLID_PARTS = 3;

    @Test
    void everyStatesShapeIsTheSolidBoxesItsModelsDraw() {
        for (Direction back : AttenuatorBlockstate.BACKS) {
            for (AttenuatorAmount amount : AttenuatorAmount.values()) {
                for (boolean subtracting : new boolean[] {false, true}) {
                    for (boolean powered : new boolean[] {false, true}) {
                        String state = back + " " + amount.getSerializedName() + " subtracting=" + subtracting
                                + " powered=" + powered;
                        List<AABB> drawn = solidBoxes(back, amount, subtracting, powered);
                        assertEquals(SOLID_PARTS, drawn.size(), state + " should draw a plate, a torch and a button");
                        VoxelShape shape = AttenuatorShape.of(back, amount);
                        for (AABB box : drawn) {
                            assertTrue(holdsAll(shape, box), state + " should hold the drawn box " + box);
                        }
                        assertEquals(volumeOf(drawn), volumeOf(shape.toAabbs()), SAME,
                                state + " should hold nothing past the drawn boxes");
                    }
                }
            }
        }
    }

    private static List<AABB> solidBoxes(Direction back, AttenuatorAmount amount, boolean subtracting,
                                         boolean powered) {
        List<AABB> boxes = new ArrayList<>();
        for (AttenuatorBlockstate.Applied applied : AttenuatorBlockstate.appliedTo(back, amount, subtracting,
                powered)) {
            for (JsonElement element : AttenuatorBlockstate.model(applied.model()).getAsJsonArray("elements")) {
                AABB box = boxOf(element.getAsJsonObject(), applied.y() / QUARTER);
                if (box.getXsize() > 0 && box.getYsize() > 0 && box.getZsize() > 0) {
                    boxes.add(box);
                }
            }
        }
        return boxes;
    }

    /** An element's box in block units, turned a quarter clockwise from above per turn, as a blockstate's y does. */
    private static AABB boxOf(JsonObject element, int turns) {
        JsonArray from = element.getAsJsonArray("from");
        JsonArray to = element.getAsJsonArray("to");
        double x1 = from.get(0).getAsDouble();
        double z1 = from.get(2).getAsDouble();
        double x2 = to.get(0).getAsDouble();
        double z2 = to.get(2).getAsDouble();
        for (int turn = 0; turn < turns; turn++) {
            double turnedX1 = CELL - z2;
            double turnedX2 = CELL - z1;
            z1 = x1;
            z2 = x2;
            x1 = turnedX1;
            x2 = turnedX2;
        }
        return new AABB(x1 / CELL, from.get(1).getAsDouble() / CELL, z1 / CELL, x2 / CELL,
                to.get(1).getAsDouble() / CELL, z2 / CELL);
    }

    private static boolean holdsAll(VoxelShape shape, AABB box) {
        AABB inset = box.deflate(INSET / CELL);
        List<Vec3> points = new ArrayList<>(List.of(inset.getCenter()));
        for (double x : new double[] {inset.minX, inset.maxX}) {
            for (double y : new double[] {inset.minY, inset.maxY}) {
                for (double z : new double[] {inset.minZ, inset.maxZ}) {
                    points.add(new Vec3(x, y, z));
                }
            }
        }
        return points.stream().allMatch(point -> shape.toAabbs().stream().anyMatch(held -> held.contains(point)));
    }

    private static double volumeOf(List<AABB> boxes) {
        return boxes.stream().mapToDouble(box -> box.getXsize() * box.getYsize() * box.getZsize()).sum();
    }
}
