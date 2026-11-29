package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.dire.DoomMark;
import com.mercuriusxeno.goo.block.ability.VolumeCellBlock;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for Dire's Dregs: a zombie standing in Dregs carries Doom's mark and gathers doom while it stands, so
 * one struck after standing longer takes a larger bonus, the hit clearing the mark; a zombie on bare stone beside it
 * carries no mark and loses the base.
 * decision dregs-is-dires-residual-a-passive-doom
 */
@RegistersGameTests
public final class DregsTests {
    private static final String DREGS_DOOMS_WHAT_STANDS_IN_IT = "dregs_dooms_what_stands_in_it";
    private static final int BAY_EDGE = 4;
    private static final int BAY_TOP = 4;
    private static final BlockPos SHORT_CELL = new BlockPos(1, 1, 2);
    private static final BlockPos LONG_CELL = new BlockPos(3, 1, 2);
    private static final BlockPos BARE_STONE = new BlockPos(2, 1, 4);
    private static final int FULL_LAYERS = 15;
    private static final int SHORT_TICKS = 20;
    private static final int LONG_TICKS = 80;
    /** Each hit's damage, through armor, so the zombie's two armor points take none of it. */
    private static final float BASE_HIT = 2f;
    private static final float DELTA = 0.01f;
    private static final String NOT_DOOMED = "A zombie standing in Dregs should carry the doom mark";
    private static final String BARE_DOOMED = "A zombie on bare stone should carry no doom mark";
    private static final String HIT = "The %s zombie should lose %.2f, lost %.2f";
    private static final String NOT_GATHERED = "The longer stand should gather more doom: short %.2f, long %.2f";
    private static final String MARK_STANDS = "The hit should clear the doom mark";

    private DregsTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, DREGS_DOOMS_WHAT_STANDS_IN_IT, DregsTests::dregsDoomsWhatStandsInIt);
    }

    /**
     * Two zombies stand in Dregs cells, one struck after a short stand and one after a long one, and a third stands
     * on bare stone: the two lose the base plus a smaller and a larger bonus, and the third loses the base.
     *
     * @param helper the gametest helper
     */
    public static void dregsDoomsWhatStandsInIt(GameTestHelper helper) {
        layTheBay(helper);
        Zombie shortStand = standingOn(helper, SHORT_CELL);
        Zombie longStand = standingOn(helper, LONG_CELL);
        Zombie bare = standingOn(helper, BARE_STONE);
        float[] shortBonus = new float[1];
        helper.runAfterDelay(SHORT_TICKS, () -> shortBonus[0] = struckWithItsBonus(helper, shortStand, "short"));
        helper.runAfterDelay(LONG_TICKS, () -> {
            float longBonus = struckWithItsBonus(helper, longStand, "long");
            helper.assertTrue(!bare.hasData(GooAttachments.DOOMED), BARE_DOOMED);
            float bareLoss = struck(helper, bare);
            helper.assertTrue(Math.abs(bareLoss - BASE_HIT) < DELTA, String.format(HIT, "bare", BASE_HIT, bareLoss));
            helper.assertTrue(shortBonus[0] > 0f && longBonus > shortBonus[0],
                    String.format(NOT_GATHERED, shortBonus[0], longBonus));
            helper.succeed();
        });
    }

    private static float struckWithItsBonus(GameTestHelper helper, Zombie zombie, String which) {
        helper.assertTrue(zombie.hasData(GooAttachments.DOOMED), NOT_DOOMED);
        DoomMark mark = zombie.getData(GooAttachments.DOOMED);
        float bonus = mark.bonusAt(helper.getLevel().getGameTime());
        float loss = struck(helper, zombie);
        helper.assertTrue(!zombie.hasData(GooAttachments.DOOMED), MARK_STANDS);
        helper.assertTrue(Math.abs(loss - (BASE_HIT + bonus)) < DELTA,
                String.format(HIT, which, BASE_HIT + bonus, loss));
        return bonus;
    }

    /**
     * Lays a stone floor under dirt path, Dregs cells set into the path and bare stone beside them.
     */
    private static void layTheBay(GameTestHelper helper) {
        for (int x = 0; x <= BAY_EDGE; x++) {
            for (int z = 0; z <= BAY_EDGE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT_PATH);
                for (int y = 2; y <= BAY_TOP; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        for (BlockPos cell : new BlockPos[]{SHORT_CELL, LONG_CELL}) {
            helper.setBlock(cell, GooBlocks.DIRE_DREGS.get().defaultBlockState()
                    .setValue(VolumeCellBlock.LAYERS, FULL_LAYERS));
        }
        helper.setBlock(BARE_STONE, Blocks.STONE);
    }

    private static Zombie standingOn(GameTestHelper helper, BlockPos ground) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, Vec3.atBottomCenterOf(ground.above()));
        // the bay stands open to the sky, and a bare-headed zombie's sunburn would pass for a hit
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        return zombie;
    }

    private static float struck(GameTestHelper helper, Zombie zombie) {
        float before = zombie.getHealth();
        zombie.setInvulnerableTime(0);
        zombie.hurtServer(helper.getLevel(), zombie.damageSources().magic(), BASE_HIT);
        return before - zombie.getHealth();
    }
}
