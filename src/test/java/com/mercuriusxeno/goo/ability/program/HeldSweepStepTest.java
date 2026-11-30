package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.network.HeldSweepPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Of the shipped abilities Scry alone sweeps, Glimmer and Magnet having left
 * the sweep for the slimy foot, so a hundred held ticks of either start no
 * pulse and send no sweep payload; and a sweep's pulses overlap: a press
 * while Scry's ring still travels starts a second beside it, each live pulse
 * sending its own payload.
 * decision held-sweeps-share-one-fast-shell-visual
 * decision scry-is-instant-and-no-longer-channeled
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 */
class HeldSweepStepTest {

    private static final long PRESSED_AT = 1000;
    private static final double EXACT = 1e-5;
    private static final int HUNDRED_TICKS = 100;
    private static final String JSON = ".json";

    @Test
    void scryAloneOfTheShippedAbilitiesSweeps() {
        Set<String> sweeps = AbilityJson.files().stream()
                .filter(file -> AbilityJson.decode(file).behaviors().stream().anyMatch(HeldSweepStep.class::isInstance))
                .map(HeldSweepStepTest::nameOf).collect(Collectors.toSet());

        assertEquals(Set.of("astral_scry"), sweeps);
    }

    @ParameterizedTest
    @ValueSource(strings = {"crystal_glimmer", "metal_magnet"})
    void aHundredHeldTicksOfAnOreSenseStartNoPulseAndSendNoSweep(String ability) {
        DetectOreStep sense = DetectOreStepTest.senseOf(ability);
        UUID caster = UUID.nameUUIDFromBytes(ability.getBytes(StandardCharsets.UTF_8));
        List<CustomPacketPayload> sent = new ArrayList<>();

        for (int held = 1; held <= HUNDRED_TICKS; held++) {
            sense.heldTick(caster, held, HeldSweepWorld.CASTER, HeldSweepWorld.ORES, sent::add);
        }

        assertEquals(0, HeldSweepPulses.SERVER.liveFor(caster), "pulses the hold leaves live");
        assertTrue(sent.stream().noneMatch(HeldSweepPayload.class::isInstance), "sweep payloads sent");
    }

    @Test
    void aPressWhileScrysRingTravelsSendsTwoFrontsEachWithItsOwnPulseAndRadius() {
        HeldSweepStep scry = sweepOf("astral_scry");
        List<HeldSweepPulses.Pulse> live = holdFor(scry, new HeldSweepPulses(), 21);

        List<HeldSweepPayload> sent = live.stream().map(pulse -> scry.sweepOf(pulse, PRESSED_AT + 20)).toList();

        assertEquals(2, sent.size(), "two fronts stand at once");
        assertEquals(2, sent.stream().map(HeldSweepPayload::pulse).distinct().count(), "each names its own pulse");
        assertEquals(scry.pace().radiusAt(21), sent.get(0).radius(), EXACT, "the first front, twenty-one ticks out");
        assertEquals(scry.pace().radiusAt(1), sent.get(1).radius(), EXACT, "the second front, just leaving");
        assertTrue(sent.get(1).radius() < sent.get(0).radius(), "the second front trails the first");
    }

    @Test
    void aPulseLeavesOnceItsFrontHasReachedItsRange() {
        HeldSweepStep scry = sweepOf("astral_scry");

        List<HeldSweepPulses.Pulse> live = holdFor(scry, new HeldSweepPulses(), scry.pace().ticksToRange() + 1);

        assertTrue(live.stream().noneMatch(pulse -> pulse.startedAt() == PRESSED_AT), "the first front has landed");
        assertTrue(!live.isEmpty(), "the later fronts still travel");
    }

    /**
     * Holds a sweep from its press for a number of ticks, one tick of game time each.
     */
    private static List<HeldSweepPulses.Pulse> holdFor(HeldSweepStep sweep, HeldSweepPulses pulses, int ticks) {
        UUID caster = new UUID(0, 1);
        List<HeldSweepPulses.Pulse> live = List.of();
        for (int held = 1; held <= ticks; held++) {
            live = pulses.advance(caster, Vec3.ZERO, held, PRESSED_AT + held - 1, sweep.pace());
        }
        return live;
    }

    private static HeldSweepStep sweepOf(String name) {
        return AbilityJson.decode(name).behaviors().stream()
                .filter(HeldSweepStep.class::isInstance).map(HeldSweepStep.class::cast).findFirst().orElseThrow();
    }

    private static String nameOf(Path file) {
        String name = file.getFileName().toString();
        return name.substring(0, name.length() - JSON.length());
    }
}
