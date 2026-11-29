package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.client.model.GloveBodyModels;
import com.mercuriusxeno.goo.client.particle.ScatteredBoneParticle;
import com.mercuriusxeno.goo.network.BoneBladePayload;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Blade's shotel scattering back into the hand on every client: a dismissed shotel bursts into pieces of its own sprite
 * along its length where it last drew, they drift outward a moment, then pull in to the glove's palm, or the held
 * goo for a bare hand, following the palm each frame, and the palm blob swells back in from nothing as they arrive.
 * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
 */
public final class ShotelScatters {

    /** The bone particles one shotel scatters into, spread along its length. */
    static final int BONES = 12;
    /** The ticks the bone drifts outward before it pulls in. */
    static final double DRIFT_TICKS = 4;
    /** How far the bone drifts outward, in blocks. */
    static final double DRIFT_DISTANCE = 0.25;
    /** The age the bone nearest the grip arrives at the palm, in ticks. */
    static final int FIRST_ARRIVAL_TICKS = 10;
    /** The age the bone at the tip, the last, arrives at the palm, in ticks. */
    static final int LAST_ARRIVAL_TICKS = 16;
    /** A shotel's length from grip to tip where no draw of it stands, as a held sword's blade runs, in blocks. */
    private static final double UNDRAWN_LENGTH = 0.7;
    /** The share of a bone's pull, its last, over which it shrinks into the palm. */
    private static final double SHRINKING_SHARE_OF_THE_PULL = 0.25;
    private static final double HALF = 0.5;
    private static final double SMOOTHSTEP_CUBE = 2;
    private static final double SMOOTHSTEP_SQUARE = 3;

    /** The scatters running, by caster entity id. */
    private static final Map<Integer, Scatter> SCATTERS = new ConcurrentHashMap<>();
    /** Each caster's shotel where it last drew, by caster entity id. */
    private static final Map<Integer, DrawnShotel> DRAWN = new ConcurrentHashMap<>();

    private ShotelScatters() {
    }

    /**
     * A dismissed shotel scattering back into its caster's hand.
     *
     * @param startedAt the game tick it was dismissed
     * @param rightHand whether it stood in the right hand
     */
    record Scatter(long startedAt, boolean rightHand) {
    }

    /**
     * A shotel where it drew, in the world.
     *
     * @param grip its grip's middle
     * @param tip  its tip
     */
    record DrawnShotel(Vec3 grip, Vec3 tip) {
    }

    /**
     * Takes a shotel's standing from the server: a dissolved shotel starts its scatter, a latched one ends any.
     *
     * @param payload the shotel's standing
     * @param now     the game tick it arrived
     */
    static void take(BoneBladePayload payload, long now) {
        if (payload.standing()) {
            SCATTERS.remove(payload.casterId());
        } else {
            SCATTERS.put(payload.casterId(), new Scatter(now, payload.rightHand()));
        }
    }

    /**
     * @param casterId the caster's entity id
     * @return the caster's scatter, while one stands
     */
    static Optional<Scatter> scatterOf(int casterId) {
        return Optional.ofNullable(SCATTERS.get(casterId));
    }

    /**
     * Records where a caster's shotel drew this frame, which a dismissal scatters from.
     *
     * @param casterId the caster's entity id
     * @param grip     the grip's middle in the world
     * @param tip      the tip in the world
     */
    public static void recordDrawn(int casterId, Vec3 grip, Vec3 tip) {
        DRAWN.put(casterId, new DrawnShotel(grip, tip));
    }

    /**
     * Records where the local player's shotel drew before the eyes this frame, carried out of the hand's pass.
     *
     * @param casterId the caster's entity id
     * @param grip     the grip's middle in the hand pass's camera-relative axes
     * @param tip      the tip in the hand pass's camera-relative axes
     */
    public static void recordDrawnInTheHandPass(int casterId, Vec3 grip, Vec3 tip) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.mainCamera();
        Matrix4f bob = HandPassView.frameBob(mc);
        recordDrawn(casterId,
                camera.position().add(HandPassView.fromHandPass(grip, camera.rotation(), camera.getFov(), bob)),
                camera.position().add(HandPassView.fromHandPass(tip, camera.rotation(), camera.getFov(), bob)));
    }

    /**
     * The palm blob's swell this frame for the player casting from a stack.
     *
     * @param casterId the caster's entity id, or {@link HeldBlades#NO_CASTER}
     * @return the share of its rest size, 0 to 1
     */
    public static float palmSwellOf(int casterId) {
        Minecraft mc = Minecraft.getInstance();
        if (casterId == HeldBlades.NO_CASTER || mc.level == null || SCATTERS.isEmpty()) {
            return 1f;
        }
        return swellOf(casterId, mc.level.getGameTime() + (double) mc.getDeltaTracker()
                .getGameTimeDeltaPartialTick(false));
    }

    /**
     * Where a shotel's bone spawns: spread evenly along it, from beside the grip to beside the tip.
     *
     * @param grip the grip's middle
     * @param tip  the tip
     * @return the spawn points, grip first
     */
    static List<Vec3> spawnsAlong(Vec3 grip, Vec3 tip) {
        List<Vec3> spawns = new ArrayList<>(BONES);
        for (int bone = 0; bone < BONES; bone++) {
            spawns.add(grip.lerp(tip, (bone + HALF) / BONES));
        }
        return spawns;
    }

    /**
     * The age a bone arrives at the palm, the grip's first and the tip's last.
     *
     * @param bone the bone's place along the shotel, 0 at the grip
     * @return its arrival age, in ticks
     */
    static double arrivalAgeOf(int bone) {
        return FIRST_ARRIVAL_TICKS + (double) (LAST_ARRIVAL_TICKS - FIRST_ARRIVAL_TICKS) * bone / (BONES - 1);
    }

    /**
     * Where a bone stands at an age: easing outward from its spawn over the drift, then pulled in from there to the
     * palm where the palm stands now, arriving on it at its arrival age.
     *
     * @param spawn      where the bone spawned
     * @param outward    the way it drifts, a unit vector
     * @param palm       where the palm stands this frame
     * @param age        the ticks since the dismissal, partial tick included
     * @param arrivalAge the age it arrives at the palm
     * @return where it stands
     */
    public static Vec3 pathAt(Vec3 spawn, Vec3 outward, Vec3 palm, double age, double arrivalAge) {
        double drift = Math.clamp(age / DRIFT_TICKS, 0, 1);
        Vec3 drifted = spawn.add(outward.scale(DRIFT_DISTANCE * (1 - (1 - drift) * (1 - drift))));
        if (age <= DRIFT_TICKS) {
            return drifted;
        }
        double pull = Math.clamp((age - DRIFT_TICKS) / (arrivalAge - DRIFT_TICKS), 0, 1);
        return drifted.lerp(palm, pull * pull);
    }

    /**
     * The palm blob's size against its rest size as the bone arrives: nothing at the dismissal and through the
     * drift, rising smoothly as the bone arrives, and whole once the last bone has.
     *
     * @param age the ticks since the dismissal, partial tick included
     * @return the share, 0 to 1
     */
    static float swellAt(double age) {
        double t = Math.clamp((age - FIRST_ARRIVAL_TICKS) / (LAST_ARRIVAL_TICKS - FIRST_ARRIVAL_TICKS), 0, 1);
        return (float) (t * t * (SMOOTHSTEP_SQUARE - SMOOTHSTEP_CUBE * t));
    }

    /**
     * The palm blob's swell for the player casting from a stack this frame: its scatter's, or whole for none.
     *
     * @param casterId the caster's entity id
     * @param now      the game time, partial tick included
     * @return the share, 0 to 1
     */
    public static float swellOf(int casterId, double now) {
        Scatter scatter = SCATTERS.get(casterId);
        if (scatter == null) {
            return 1f;
        }
        double age = now - scatter.startedAt();
        if (age >= LAST_ARRIVAL_TICKS) {
            SCATTERS.remove(casterId, scatter);
        }
        return swellAt(age);
    }

    /**
     * Takes a shotel's standing on this client: a dissolved shotel starts its scatter and bursts its bone along it
     * where it last drew, or out of the palm along the look for a shotel this client never drew.
     *
     * @param payload the shotel's standing
     */
    static void onStanding(BoneBladePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        take(payload, level.getGameTime());
        if (payload.standing() || !(level.getEntity(payload.casterId()) instanceof Player caster)) {
            return;
        }
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        DrawnShotel drawn = Optional.ofNullable(DRAWN.remove(payload.casterId())).orElseGet(() -> {
            Vec3 grip = LiftedPalmBlob.palmPlaceOf(caster, partialTick);
            return new DrawnShotel(grip, grip.add(caster.getViewVector(partialTick).scale(UNDRAWN_LENGTH)));
        });
        QuadCollection shotel = GloveBodyModels.shotel();
        if (shotel.getAll().isEmpty()) {
            return;
        }
        TextureAtlasSprite sprite = shotel.getAll().getFirst().materialInfo().sprite();
        RandomSource random = level.getRandom();
        List<Vec3> spawns = spawnsAlong(drawn.grip(), drawn.tip());
        for (int bone = 0; bone < spawns.size(); bone++) {
            Vec3 outward = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            mc.particleEngine.add(new ScatteredBoneParticle(level, sprite, spawns.get(bone), outward, arrivalAgeOf(bone),
                    tick -> LiftedPalmBlob.palmPlaceOf(caster, tick)));
        }
    }

    /**
     * How large a bone draws as it arrives: whole until the last quarter of its pull, then shrinking into the palm.
     *
     * @param age        the ticks since the dismissal, partial tick included
     * @param arrivalAge the age it arrives at the palm
     * @return the share of its size, 0 to 1
     */
    public static float sizeAt(double age, double arrivalAge) {
        double shrinking = (arrivalAge - DRIFT_TICKS) * SHRINKING_SHARE_OF_THE_PULL;
        return (float) Mth.clamp((arrivalAge - age) / shrinking, 0, 1);
    }

    /** Forgets every scatter and every drawn shotel, as leaving a world does. */
    static void clear() {
        SCATTERS.clear();
        DRAWN.clear();
    }
}
