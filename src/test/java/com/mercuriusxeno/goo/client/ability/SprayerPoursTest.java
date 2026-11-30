package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler.ClientAbility;
import com.mercuriusxeno.goo.client.throwing.SprayerUseTracker;
import com.mercuriusxeno.goo.item.SprayerFlow;
import com.mercuriusxeno.goo.item.SprayerNozzle;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

/**
 * A sprayed ability draws from the sprayer's nozzle end: its visual takes a cone from the nozzle end along the look,
 * and the motes a server tick names leave the nozzle end the tick sent, not the glove hand. SprayingClient stands the
 * local player holding a sprayer's use down; the synced Flames is its shipped file.
 * decision spray-abilities-render-procedurally-bound-to-their-cone
 * decision if-it-sprays-the-sprayer-sprays-it
 */
class SprayerPoursTest {

    private static final double NEAR = 1e-9;
    /** Where the server's tick says the sprayer's nozzle end stood. */
    private static final Vec3 SENT_NOZZLE_END = new Vec3(3.4, 65.3, -1.2);

    @AfterEach
    void forgetTheFire() {
        FireStream.forgetThePour();
    }

    @Test
    void flamesPicksItsConeFromTheNozzleEndAlongTheLook() {
        try (SprayingClient client = SprayingClient.sprayingFromASprayer();
             MockedStatic<AbilitySyncHandler> synced = mockStatic(AbilitySyncHandler.class)) {
            synced.when(() -> AbilitySyncHandler.findAbility(FireStream.FLAMES_ID))
                    .thenReturn(SyncedAbilities.of("blaze_flames"));
            SprayerSetting flames = new SprayerSetting(Optional.of(GooTypes.BLAZE),
                    Optional.of(Identifier.fromNamespaceAndPath(Goo.MODID, "blaze_flames")), SprayerFlow.MEDIUM,
                    SprayerNozzle.SPRAY);

            SprayerPours.pour(Minecraft.getInstance().player, flames, GooTypes.BLAZE::equals,
                    ConeVisuals.Cadence.EACH_FRAME, 0f);

            SprayCone poured = FireStream.pouredThisFrame();
            assertNotNull(poured, "Flames was handed no cone");
            assertNear(SprayerUseTracker.nozzleEnd(Minecraft.getInstance().player, 0f), poured.apex());
            assertNear(SprayingClient.LOOK, poured.axis());
        }
    }

    /**
     * The cone Flames draws from carries the Line nozzle's shape and reach, the cone the server strikes with.
     * decision nozzles-scale-a-sprayed-abilitys-cone-and-reach
     */
    @Test
    void flamesDrawsFromTheNozzlesConeAndReach() {
        try (SprayingClient client = SprayingClient.sprayingFromASprayer();
             MockedStatic<AbilitySyncHandler> synced = mockStatic(AbilitySyncHandler.class)) {
            ClientAbility flames = SyncedAbilities.of("blaze_flames");
            synced.when(() -> AbilitySyncHandler.findAbility(FireStream.FLAMES_ID)).thenReturn(flames);
            SprayerSetting line = new SprayerSetting(Optional.of(GooTypes.BLAZE),
                    Optional.of(Identifier.fromNamespaceAndPath(Goo.MODID, "blaze_flames")), SprayerFlow.MEDIUM,
                    SprayerNozzle.LINE);

            SprayerPours.pour(Minecraft.getInstance().player, line, GooTypes.BLAZE::equals,
                    ConeVisuals.Cadence.EACH_FRAME, 0f);

            SprayCone poured = FireStream.pouredThisFrame();
            assertNotNull(poured, "Flames was handed no cone");
            assertEquals(SprayerNozzle.LINE.shape(flames.delivery().coneDegrees()), poured.shape());
            assertEquals(flames.delivery().range() * SprayerNozzle.LINE.reachScale(), poured.reach(), NEAR);
        }
    }

    @Test
    void motesOfASprayersTickLeaveTheNozzleEndItSent() {
        try (SprayingClient client = SprayingClient.sprayingFromASprayer()) {
            assertNear(SENT_NOZZLE_END, CasterPoses.gloveOf(SprayingClient.CASTER, SENT_NOZZLE_END));
        }
    }

    private static void assertNear(Vec3 expected, Vec3 actual) {
        assertEquals(expected.x, actual.x, NEAR, "x of " + actual);
        assertEquals(expected.y, actual.y, NEAR, "y of " + actual);
        assertEquals(expected.z, actual.z, NEAR, "z of " + actual);
    }
}
