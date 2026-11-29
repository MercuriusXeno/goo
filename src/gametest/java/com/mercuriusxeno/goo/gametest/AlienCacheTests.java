package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for goo:alien_cache, the sealed alien crate the moon's loot sits in: placed with the eldritch cache's loot
 * table and opened by a player, it shows a chest's rows holding the table's roll.
 * decision lunar-loot-sits-in-a-new-alien-cache-block
 */
@RegistersGameTests
public final class AlienCacheTests {
    private static final String ALIEN_CACHE_OPENS_ON_ITS_LOOT = "alien_cache_opens_on_its_loot";
    private static final BlockPos CACHE_POS = new BlockPos(1, 1, 1);
    private static final ResourceKey<LootTable> ELDRITCH_CACHE = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "chests/eldritch_cache"));

    private static final String NOT_RANDOMIZABLE = "The alien cache's block entity should take a loot table, is %s";
    private static final String NO_CHEST_MENU = "Opening the alien cache should show a chest's rows, shows %s";
    private static final String NOTHING_INSIDE = "The opened alien cache should hold its loot table's roll, holds "
            + "nothing";

    private AlienCacheTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ALIEN_CACHE_OPENS_ON_ITS_LOOT, AlienCacheTests::alienCacheOpensOnItsLoot);
    }

    /**
     * Places an alien cache holding the eldritch cache's loot table, and a player uses it: the player's open menu is a
     * chest's, and its container holds at least one stack.
     *
     * @param helper the gametest helper
     */
    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    public static void alienCacheOpensOnItsLoot(GameTestHelper helper) {
        helper.setBlock(CACHE_POS, GooBlocks.ALIEN_CACHE.get());
        BlockPos at = helper.absolutePos(CACHE_POS);
        helper.assertTrue(helper.getLevel().getBlockEntity(at) instanceof RandomizableContainer,
                String.format(NOT_RANDOMIZABLE, helper.getLevel().getBlockEntity(at)));
        ((RandomizableContainer) helper.getLevel().getBlockEntity(at)).setLootTable(ELDRITCH_CACHE, 1L);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.useBlock(CACHE_POS, player, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        helper.assertTrue(player.containerMenu instanceof ChestMenu, String.format(NO_CHEST_MENU, player.containerMenu));
        Container inside = ((ChestMenu) player.containerMenu).getContainer();
        boolean holds = false;
        for (int slot = 0; slot < inside.getContainerSize(); slot++) {
            holds |= !inside.getItem(slot).isEmpty();
        }
        helper.assertTrue(holds, NOTHING_INSIDE);
        helper.succeed();
    }
}
