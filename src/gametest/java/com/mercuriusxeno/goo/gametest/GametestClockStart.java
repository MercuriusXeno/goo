package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Sets the overworld clock to the ticks the goo.gameTestClock system property names, -PgameTestClock on the
 * gameTestServer run, once the test server starts and before any batch runs, so a test run alone meets the clock a
 * long whole-suite run reaches. A test whose scene reads the sky pins the clock in its environment, and this run
 * shows whether it does.
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class GametestClockStart {
    private static final String CLOCK_PROPERTY = "goo.gameTestClock";

    private GametestClockStart() {
    }

    /**
     * Sets the overworld clock where the property names ticks; the clock runs from where the world left it otherwise.
     *
     * @param event the server started event
     */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        String ticks = System.getProperty(CLOCK_PROPERTY);
        if (ticks != null) {
            LunarSunlightTests.pinOverworldClock(event.getServer().overworld(), Long.parseLong(ticks));
        }
    }
}
