package com.mercuriusxeno.goo.ability.dire;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.registry.GooAttachments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;
import java.util.List;

/**
 * Runs Dread each tick its held effect stands: every mob within its range drops its target and runs from the
 * player. A goal-driven mob loses its target and paths away; a brain-driven one forgets the memories it hunts by,
 * as Stun clears them, and walks to a spot away.
 * decision dread-makes-the-mobs-around-you-run
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class DreadEvents {

    /** The memories a brain-driven mob hunts by, which dread wipes. */
    private static final List<MemoryModuleType<?>> HUNT_MEMORIES = List.of(MemoryModuleType.ATTACK_TARGET,
            MemoryModuleType.ANGRY_AT, MemoryModuleType.HURT_BY, MemoryModuleType.HURT_BY_ENTITY,
            MemoryModuleType.NEAREST_ATTACKABLE);
    /** How high a run-off spot may lie from the mob, in blocks. */
    private static final int FLEE_HEIGHT = 7;
    /** A cramped run tries half the full run next. */
    private static final int HALVED = 2;
    /** The shortest run tried, in blocks, where cramped ground offers no farther spot. */
    private static final int SHORT_RUN = 4;
    /** A running mob picks a fresh spot this often, in ticks, or once it arrives. */
    private static final int REPATH_TICKS = 10;
    /** A walk target counts as reached at this distance. */
    private static final int CLOSE_ENOUGH = 0;
    /** A dreaded mob sheds a soul this often, in ticks, as it runs; the operator picked the souls from the drafts. */
    private static final int SOUL_TICKS = 4;
    /** How far up the mob's height a shed soul starts. */
    private static final double SOUL_HEIGHT = 0.6;
    /** How far a shed soul strays from the mob and how fast it slips away. */
    private static final double SOUL_SPREAD = 0.2;
    private static final double SOUL_SPEED = 0.02;

    private DreadEvents() {
    }

    /**
     * Fills every mob within each standing Dread's range with dread, once a level tick, after the mobs have moved;
     * read off the level's players, so a player whose connection drives no tick of its own counts too.
     *
     * @param event the level tick event
     */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                dreadAround(player);
            }
        }
    }

    /**
     * Turns a mob away from taking a player whose Dread reaches it, so its own target goal cannot pick the player
     * back up between Dread's ticks.
     *
     * @param event the change target event
     */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && dreads(player, event.getEntity())) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    /**
     * Whether a player's standing Dread reaches an entity.
     *
     * @param player the player
     * @param entity the entity
     * @return true where the player holds a Dread whose range reaches the entity
     */
    static boolean dreads(ServerPlayer player, LivingEntity entity) {
        return player.hasData(GooAttachments.DREADING) && player.getData(GooAttachments.DREADING).stands()
                && entity.distanceTo(player) <= player.getData(GooAttachments.DREADING).range();
    }

    private static void dreadAround(ServerPlayer player) {
        if (!player.hasData(GooAttachments.DREADING)) {
            return;
        }
        Dreading dread = player.getData(GooAttachments.DREADING);
        if (!dread.stands()) {
            return;
        }
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(dread.range()),
                mob -> mob.isAlive() && mob.distanceTo(player) <= dread.range())) {
            scare(mob, player, dread);
        }
    }

    /**
     * Makes a mob drop its target and run from the player.
     *
     * @param mob    the mob
     * @param player the player holding Dread
     * @param dread  the Dread
     */
    static void scare(Mob mob, ServerPlayer player, Dreading dread) {
        dropTheHunt(mob, player);
        shedASoul(mob);
        if (mob instanceof PathfinderMob runner) {
            runOff(runner, player, dread);
        }
    }

    /**
     * Makes a mob forget hunting the player: its target, its anger, and the memories its brain hunts by.
     *
     * @param mob    the mob
     * @param player the player holding Dread
     */
    private static void dropTheHunt(Mob mob, ServerPlayer player) {
        mob.setTarget(null);
        mob.setAggressive(false);
        if (mob.getLastHurtByMob() == player) {
            mob.setLastHurtByMob(null);
        }
        Brain<?> brain = mob.getBrain();
        HUNT_MEMORIES.forEach(brain::eraseMemory);
    }

    /**
     * Sheds one of vanilla's souls off a dreaded mob every few ticks as it runs.
     * dire-looks-are-picked-from-drafts-in-an-artifact
     *
     * @param mob the mob
     */
    private static void shedASoul(Mob mob) {
        if (mob.tickCount % SOUL_TICKS == 0 && mob.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY() + mob.getBbHeight() * SOUL_HEIGHT, mob.getZ(),
                    1, SOUL_SPREAD, SOUL_SPREAD, SOUL_SPREAD, SOUL_SPEED);
        }
    }

    /**
     * Sends a mob running off from the player, picking a fresh spot away once it arrives or every few ticks: its
     * path for a goal-driven mob, and its walk target for a brain-driven one.
     *
     * @param runner the mob
     * @param player the player holding Dread
     * @param dread  the Dread
     */
    private static void runOff(PathfinderMob runner, ServerPlayer player, Dreading dread) {
        if (!runner.getNavigation().isDone() && runner.tickCount % REPATH_TICKS != 0) {
            return;
        }
        Vec3 away = spotAway(runner, player, (int) dread.flee());
        if (away != null) {
            runner.getNavigation().moveTo(away.x, away.y, away.z, dread.speed());
            runner.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                    new WalkTarget(away, (float) dread.speed(), CLOSE_ENOUGH));
        }
    }

    /**
     * A spot away from the player to run to: as far as the run reaches, or, where cramped ground offers none that
     * far, half as far, then a few blocks.
     *
     * @param runner the mob
     * @param player the player holding Dread
     * @param flee   the blocks the run reaches
     * @return the spot, or null where the mob has nowhere to run
     */
    private static @Nullable Vec3 spotAway(PathfinderMob runner, ServerPlayer player, int flee) {
        for (int reach : new int[]{flee, flee / HALVED, SHORT_RUN}) {
            Vec3 away = DefaultRandomPos.getPosAway(runner, reach, FLEE_HEIGHT, player.position());
            if (away != null) {
                return away;
            }
        }
        return null;
    }
}
