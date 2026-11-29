package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.client.LineContext;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;

/** A line draw recorded vertex by vertex, in the order drawn: where each vertex stands, its color and its width. */
final class RecordedLineVertices {

    private final VertexConsumer consumer = mock(VertexConsumer.class, RETURNS_SELF);
    private final LineContext lines = new LineContext(new PoseStack().last(), consumer);

    /**
     * The line context drawing into the recording, under an unmoved pose.
     *
     * @return the line context
     */
    LineContext lines() {
        return lines;
    }

    /**
     * Where each drawn vertex stands, relative to the camera.
     *
     * @return the vertices' positions
     */
    List<Vec3> positions() {
        return arguments("addVertex").stream()
                .filter(args -> args.length == 4)
                .map(args -> new Vec3((float) args[1], (float) args[2], (float) args[3]))
                .toList();
    }

    /**
     * Each drawn vertex's ARGB color.
     *
     * @return the vertices' colors
     */
    List<Integer> colors() {
        return arguments("setColor").stream().filter(args -> args.length == 1).map(args -> (int) args[0]).toList();
    }

    /**
     * Each drawn vertex's line width.
     *
     * @return the vertices' widths
     */
    List<Float> widths() {
        return arguments("setLineWidth").stream().map(args -> (float) args[0]).toList();
    }

    private List<Object[]> arguments(String method) {
        return mockingDetails(consumer).getInvocations().stream()
                .filter(call -> call.getMethod().getName().equals(method))
                .map(call -> call.getArguments())
                .toList();
    }
}
