package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.Goo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Bursts a drained mob's waiting orbs out of its posed model: one layer on
 * every living entity renderer reads, on the mob's first drawn frame after a
 * leech, which faces of the model the camera sees and where they stand in
 * the world, and bursts the orbs out of them.
 * drained-mobs-show-stream-burst-and-tether
 *
 * @param <S> the renderer's state
 * @param <M> the renderer's model
 */
public final class DrainedLifeLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>>
        extends RenderLayer<S, M> {

    /** The render data carrying the drawn mob's entity id, which the waiting bursts are keyed by. */
    public static final ContextKey<Integer> VICTIM_ID =
            new ContextKey<>(Identifier.fromNamespaceAndPath(Goo.MODID, "drained_life_victim"));
    private static final int NO_VICTIM = -1;

    /**
     * @param parent the living entity renderer the layer reads
     */
    public DrainedLifeLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    /**
     * Adds the layer to a renderer that draws a living entity; any other
     * renderer is left as it is.
     *
     * @param renderer the renderer
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addTo(EntityRenderer<?, ?> renderer) {
        if (renderer instanceof LivingEntityRenderer living) {
            living.addLayer(new DrainedLifeLayer<>(living));
        }
    }

    /**
     * Stamps the entity's id onto its render state, so the layer knows whose
     * bursts to erupt.
     *
     * @param entity the entity
     * @param state  its render state
     */
    public static void stampVictim(Entity entity, EntityRenderState state) {
        state.setRenderData(VICTIM_ID, entity.getId());
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state,
            float yRot, float xRot) {
        int victimId = state.getRenderDataOrDefault(VICTIM_ID, NO_VICTIM);
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (state.isInvisible || level == null || !DrainedLifeBursts.CLIENT.waitsOn(victimId)) {
            return;
        }
        M model = getParentModel();
        // The model is shared across every mob of the type, so it is posed for this one before it is read.
        model.setupAnim(state);
        Matrix4f rootPose = new Matrix4f(poseStack.last().pose());
        // The pose places the model relative to the camera, so the camera stands at its inverse of the origin.
        Vector3f viewer = new Matrix4f(rootPose).invert().transformPosition(new Vector3f());
        List<DrainedLifeEruption.Emergence> emergences = DrainedLifeEruption.emergencesOf(
                EncasedBodies.drawnCubes(model), viewer, LeechWisps.WISPS_PER_BURST, ThreadLocalRandom.current());
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        List<Vec3> points = new ArrayList<>(emergences.size());
        List<Vec3> spots = new ArrayList<>(emergences.size());
        for (DrainedLifeEruption.Emergence emergence : emergences) {
            points.add(inWorld(rootPose, emergence.at(), camera));
            spots.add(inWorld(rootPose, emergence.spot(), camera));
        }
        eruptEach(mc, level, victimId, points, spots);
    }

    private static Vec3 inWorld(Matrix4f rootPose, Vector3f rootPoint, Vec3 camera) {
        Vector3f relative = rootPose.transformPosition(rootPoint, new Vector3f());
        return camera.add(relative.x, relative.y, relative.z);
    }

    /**
     * Bursts every burst waiting on the mob out of the points its model
     * gave, or over its body where its model gave none.
     *
     * @param mc       the client
     * @param level    the client level
     * @param victimId the mob's entity id
     * @param points   where the orbs emerge, in the world
     * @param spots    where each bursts out to and hangs, in the world
     */
    private static void eruptEach(Minecraft mc, ClientLevel level, int victimId, List<Vec3> points,
                                  List<Vec3> spots) {
        for (DrainedLifeBursts.Waiting burst : DrainedLifeBursts.CLIENT.take(victimId)) {
            if (!(level.getEntity(burst.healedId()) instanceof Entity healed)) {
                continue;
            }
            if (points.isEmpty()) {
                if (level.getEntity(victimId) instanceof Entity victim) {
                    LeechWisps.eruptOverBody(mc, victim, healed, burst.schedule());
                }
            } else {
                LeechWisps.erupt(mc, points, spots, healed, burst.schedule());
            }
        }
    }
}
