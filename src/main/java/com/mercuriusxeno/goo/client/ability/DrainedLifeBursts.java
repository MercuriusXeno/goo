package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.Goo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The drained-life bursts waiting on their mob's next drawn frame, where
 * DrainedLifeLayer reads the posed model and erupts each one out of its
 * parts. A burst whose mob draws no model in time, out of view or
 * invisible, erupts over the mob's body instead.
 * drained-mobs-show-stream-burst-and-tether
 */
@EventBusSubscriber(modid = Goo.MODID, value = Dist.CLIENT)
public final class DrainedLifeBursts {

    /** The client's waiting bursts, fed by the leech payload and drawn by DrainedLifeLayer. */
    public static final DrainedLifeBursts CLIENT = new DrainedLifeBursts();
    /** Ticks a burst waits on its mob's model before it erupts over the mob's body. */
    static final int FALLBACK_TICKS = 2;

    private final Map<Integer, List<Waiting>> byVictim = new HashMap<>();

    /**
     * One burst waiting to erupt.
     *
     * @param victimId   the drained mob's entity id
     * @param healedId   the entity id of the one the life goes to
     * @param queuedTick the game tick the leech arrived
     * @param schedule   each wisp's schedule
     */
    record Waiting(int victimId, int healedId, long queuedTick, List<LeechWisps.BurstWisp> schedule) {
    }

    /**
     * Sets a burst waiting on its mob.
     *
     * @param waiting the burst
     */
    void queue(Waiting waiting) {
        byVictim.computeIfAbsent(waiting.victimId(), id -> new ArrayList<>()).add(waiting);
    }

    /**
     * Whether a burst waits on a mob.
     *
     * @param victimId the mob's entity id
     * @return true where one waits
     */
    boolean waitsOn(int victimId) {
        return byVictim.containsKey(victimId);
    }

    /**
     * Takes every burst waiting on a mob, so each erupts once.
     *
     * @param victimId the mob's entity id
     * @return the bursts, none where none waits
     */
    List<Waiting> take(int victimId) {
        List<Waiting> taken = byVictim.remove(victimId);
        return taken == null ? List.of() : taken;
    }

    /**
     * Takes every burst that has waited its fallback ticks out.
     *
     * @param tick the game tick now
     * @return the overdue bursts
     */
    List<Waiting> takeOverdue(long tick) {
        List<Waiting> overdue = new ArrayList<>();
        byVictim.values().removeIf(waiting -> {
            waiting.removeIf(burst -> {
                boolean due = burst.queuedTick() + FALLBACK_TICKS <= tick;
                if (due) {
                    overdue.add(burst);
                }
                return due;
            });
            return waiting.isEmpty();
        });
        return overdue;
    }

    /**
     * Erupts the bursts whose mob drew no model in time over the mob's body.
     *
     * @param event the client tick event
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) {
            return;
        }
        for (Waiting burst : CLIENT.takeOverdue(level.getGameTime())) {
            if (level.getEntity(burst.victimId()) instanceof Entity victim
                    && level.getEntity(burst.healedId()) instanceof Entity healed) {
                LeechWisps.eruptOverBody(mc, victim, healed, burst.schedule());
            }
        }
    }
}
