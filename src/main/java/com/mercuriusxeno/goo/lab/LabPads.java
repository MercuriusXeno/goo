package com.mercuriusxeno.goo.lab;

import com.mercuriusxeno.goo.lunar.Lunar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.Optional;

/**
 * The Goo Lab's pads: one in the overworld lab carrying a player who steps on it to the lunar gallery's entrance, and
 * one there carrying them back beside it, with no command typed, in the Goo Lab save alone. Each carries its player to
 * a spot off the far pad, so no one bounces straight back.
 * decision lab-pad-takes-you-to-the-lunar-gallery
 */
public final class LabPads {

    /** Where a pad carries its player. */
    public enum Route {
        /** From the lab's pad to the gallery's entrance. */
        TO_GALLERY,
        /** From the gallery's pad back beside the lab's. */
        TO_LAB
    }

    /** The block a pad is laid in, flush with the floor round it. */
    public static final String PAD_BLOCK = "minecraft:lodestone";
    /** The lab pad's sign, naming where it goes. */
    public static final String LAB_SIGN_TEXT = "Lunar gallery";
    /** The gallery pad's sign, naming where it goes. */
    public static final String GALLERY_SIGN_TEXT = "Goo Lab";
    /** The sign over a pad, its text facing south over it. */
    static final String SIGN_BLOCK = "minecraft:oak_sign[rotation=0]";
    /** The lab pad, in the floor plate's margin by the lab's north-west corner, in lab plan offsets. */
    static final LabOffset LAB_PAD = new LabOffset(1, 0, 1);
    /** The lab pad's sign, standing on the floor north of it. */
    static final LabOffset LAB_SIGN = new LabOffset(1, 1, 0);
    /** Where the gallery pad brings a player back: on the floor two blocks east of the lab pad. */
    static final LabOffset LAB_ARRIVAL = new LabOffset(3, 1, 1);
    /** The gallery pad, in the walkway before the gallery's first row, in gallery offsets. */
    static final LabOffset GALLERY_PAD = new LabOffset(-2, 0, -2);
    /** The gallery pad's sign, standing on the walkway north of it. */
    static final LabOffset GALLERY_SIGN = new LabOffset(-2, 1, -3);
    /** Where the lab pad brings a player: on the walkway two blocks east of the gallery pad. */
    static final LabOffset GALLERY_ARRIVAL = new LabOffset(0, 1, -2);
    /** A block's centre across, where a carried player is stood. */
    private static final double BLOCK_CENTRE = 0.5;

    private LabPads() {
    }

    /**
     * Answers the lab pad's world position in the overworld.
     *
     * @return the pad's block
     */
    public static LabOffset labPad() {
        return world(LabLayout.WORLD_ORIGIN, LAB_PAD);
    }

    /**
     * Answers the lab pad's sign's world position in the overworld.
     *
     * @return the sign's block
     */
    public static LabOffset labSign() {
        return world(LabLayout.WORLD_ORIGIN, LAB_SIGN);
    }

    /**
     * Answers where the gallery pad brings a player back in the overworld, the block their feet stand in.
     *
     * @return the arrival block
     */
    public static LabOffset labArrival() {
        return world(LabLayout.WORLD_ORIGIN, LAB_ARRIVAL);
    }

    /**
     * Answers the gallery pad's world position in goo:lunar.
     *
     * @return the pad's block
     */
    public static LabOffset galleryPad() {
        return world(LunarGallery.WORLD_ORIGIN, GALLERY_PAD);
    }

    /**
     * Answers the gallery pad's sign's world position in goo:lunar.
     *
     * @return the sign's block
     */
    public static LabOffset gallerySign() {
        return world(LunarGallery.WORLD_ORIGIN, GALLERY_SIGN);
    }

    /**
     * Answers where the lab pad brings a player in goo:lunar, the block their feet stand in.
     *
     * @return the arrival block
     */
    public static LabOffset galleryArrival() {
        return world(LunarGallery.WORLD_ORIGIN, GALLERY_ARRIVAL);
    }

    private static LabOffset world(LabOffset origin, LabOffset offset) {
        return origin.shifted(offset.x(), offset.y(), offset.z());
    }

    /**
     * Answers where a pad under a player carries them: none outside the Goo Lab save's dev launch, else the route of the
     * pad standing at the block under them.
     *
     * @param production whether the launch is a production one
     * @param levelName  the server's level name
     * @param inLunar    whether the player stands in goo:lunar, else in the overworld
     * @param x          the x of the block under the player
     * @param y          the y of the block under the player
     * @param z          the z of the block under the player
     * @return the route, or empty where no pad carries them
     */
    public static Optional<Route> routeFrom(boolean production, String levelName, boolean inLunar, int x, int y, int z) {
        if (!LabFirstJoin.fitsOut(production, levelName)) {
            return Optional.empty();
        }
        return routeAt(inLunar, new LabOffset(x, y, z));
    }

    /**
     * Carries a player standing on a pad along its route; the step each server tick runs for each player in the Goo
     * Lab save.
     *
     * @param player the player
     */
    public static void carry(ServerPlayer player) {
        ResourceKey<Level> dimension = player.level().dimension();
        boolean inLunar = dimension == Lunar.LEVEL;
        if (!inLunar && dimension != Level.OVERWORLD) {
            return;
        }
        BlockPos under = player.blockPosition().below();
        if (!PAD_BLOCK.equals(BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(under).getBlock())
                .toString())) {
            return;
        }
        routeAt(inLunar, new LabOffset(under.getX(), under.getY(), under.getZ()))
                .ifPresent(route -> carryAlong(player, route));
    }

    /**
     * Runs the pad step for every player, in the Goo Lab save's dev launch alone.
     *
     * @param server     the server
     * @param production whether the launch is a production one
     */
    public static void carryAll(MinecraftServer server, boolean production) {
        if (LabFirstJoin.fitsOut(production, server.getWorldData().getLevelName())) {
            List.copyOf(server.getPlayerList().getPlayers()).forEach(LabPads::carry);
        }
    }

    /**
     * Answers the route of the pad standing at a block: the lab pad's in the overworld, the gallery pad's in goo:lunar.
     *
     * @param inLunar whether the block stands in goo:lunar, else in the overworld
     * @param block   the block's world position
     * @return the route, or empty where no pad stands there
     */
    private static Optional<Route> routeAt(boolean inLunar, LabOffset block) {
        if (inLunar) {
            return galleryPad().equals(block) ? Optional.of(Route.TO_LAB) : Optional.empty();
        }
        return labPad().equals(block) ? Optional.of(Route.TO_GALLERY) : Optional.empty();
    }

    /**
     * Teleports a player to the far end of a route, stood on the centre of its arrival block.
     *
     * @param player the player
     * @param route  the route
     */
    private static void carryAlong(ServerPlayer player, Route route) {
        MinecraftServer server = player.level().getServer();
        ServerLevel target = route == Route.TO_GALLERY ? server.getLevel(Lunar.LEVEL) : server.overworld();
        if (target == null) {
            return;
        }
        LabOffset arrival = route == Route.TO_GALLERY ? galleryArrival() : labArrival();
        Vec3 standing = new Vec3(arrival.x() + BLOCK_CENTRE, arrival.y(), arrival.z() + BLOCK_CENTRE);
        player.teleport(new TeleportTransition(target, standing, Vec3.ZERO, player.getYRot(), player.getXRot(),
                TeleportTransition.DO_NOTHING));
    }

    /**
     * Answers the lab pad and its sign, laid in the lab's plan over the floor plate.
     *
     * @return the pad's placements, in lab plan offsets
     */
    static List<LabPlacement> labPadPlacements() {
        return List.of(LabPlacement.block(LAB_PAD, PAD_BLOCK), new LabPlacement(LAB_SIGN, SIGN_BLOCK, LAB_SIGN_TEXT));
    }
}
