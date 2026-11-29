package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.dire.Ominous;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for Dire's Ominous: one cast turns the zombie within its radius ominous, stronger and harder, and leaves
 * the zombie past it as it spawned, a second cast changing nothing; and ominous zombies killed by a player drop more
 * than unmarked zombies killed the same way.
 * decision ominous-turns-nearby-mobs-ominous-for-better-loot
 */
@RegistersGameTests
public final class OminousTests {
    private static final String OMINOUS_TURNS_THE_ZOMBIE_WITHIN_ITS_RADIUS = "ominous_turns_the_zombie_within_its_radius";
    private static final String OMINOUS_ZOMBIES_DROP_MORE = "ominous_zombies_drop_more";
    private static final Identifier DIRE_OMINOUS = Identifier.parse("goo:dire_ominous");
    private static final BlockPos INSIDE = new BlockPos(3, 1, 1);
    /** Past Ominous's sixteen-block radius from the caster's stand. */
    private static final BlockPos OUTSIDE = new BlockPos(1, 1, 24);
    private static final int ZOMBIES_PER_SIDE = 12;
    private static final Ominous.Strength SHIPPED_STRENGTH = new Ominous.Strength(0.5, 0.5, 4, 2);
    private static final float LETHAL_HIT = 1000f;
    private static final String NOT_TURNED = "The zombie within the radius should be ominous and raised: %s";
    private static final String TURNED_OUTSIDE = "The zombie past the radius should stand as it spawned: %s";
    private static final String CHANGED = "A second cast should leave the ominous zombie as it stood: %s then %s";
    private static final String NOT_RICHER = "Ominous zombies should drop more than unmarked ones: %d against %d";

    private OminousTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, OMINOUS_TURNS_THE_ZOMBIE_WITHIN_ITS_RADIUS,
                OminousTests::ominousTurnsTheZombieWithinItsRadius);
        GooTestFunctions.registerTest(registrar, OMINOUS_ZOMBIES_DROP_MORE, OminousTests::ominousZombiesDropMore);
    }

    /**
     * A player casts Ominous with one zombie near and one past its radius: the near one turns ominous, its max
     * health, attack damage and armor raised, the far one stands as it spawned, and a second cast leaves the near one
     * as it stood.
     *
     * @param helper the gametest helper
     */
    public static void ominousTurnsTheZombieWithinItsRadius(GameTestHelper helper) {
        Zombie inside = helmeted(helper, INSIDE);
        Zombie outside = helmeted(helper, OUTSIDE);
        String unmarked = stats(outside);
        ServerPlayer caster = HeartOverlayTests.selfInvoked(helper, GooTypes.DIRE, DIRE_OMINOUS);
        String afterOne = stats(inside);
        boolean turned = inside.hasData(GooAttachments.OMINOUS)
                && inside.getMaxHealth() > outside.getMaxHealth()
                && inside.getAttributeValue(Attributes.ATTACK_DAMAGE) > outside.getAttributeValue(Attributes.ATTACK_DAMAGE)
                && inside.getAttributeValue(Attributes.ARMOR) > outside.getAttributeValue(Attributes.ARMOR);
        boolean outsideBare = !outside.hasData(GooAttachments.OMINOUS) && stats(outside).equals(unmarked);
        HeartOverlayTests.invoke(caster, GooTypes.DIRE, DIRE_OMINOUS);
        String afterTwo = stats(inside);
        helper.getLevel().getServer().getPlayerList().remove(caster);
        helper.assertTrue(turned, String.format(NOT_TURNED, afterOne));
        helper.assertTrue(outsideBare, String.format(TURNED_OUTSIDE, stats(outside)));
        helper.assertTrue(afterOne.equals(afterTwo), String.format(CHANGED, afterOne, afterTwo));
        helper.succeed();
    }

    /**
     * A dozen ominous zombies and a dozen unmarked ones, each killed by a player, and the ominous ones' drops
     * outnumber the unmarked ones', the extra from their loot table's extra rolls.
     *
     * @param helper the gametest helper
     */
    public static void ominousZombiesDropMore(GameTestHelper helper) {
        ServerPlayer killer = SelfDeliveryTests.invoker(helper, GooTypes.DIRE);
        List<Zombie> ominous = new ArrayList<>();
        List<Zombie> unmarked = new ArrayList<>();
        for (int i = 0; i < ZOMBIES_PER_SIDE; i++) {
            Zombie turned = helmeted(helper, new BlockPos(1, 1, 1));
            Ominous.turn(turned, SHIPPED_STRENGTH);
            ominous.add(turned);
            unmarked.add(helmeted(helper, new BlockPos(3, 1, 3)));
        }
        int ominousDrops = droppedBy(helper, killer, ominous);
        int unmarkedDrops = droppedBy(helper, killer, unmarked);
        helper.getLevel().getServer().getPlayerList().remove(killer);
        helper.assertTrue(ominousDrops > unmarkedDrops, String.format(NOT_RICHER, ominousDrops, unmarkedDrops));
        helper.succeed();
    }

    private static int droppedBy(GameTestHelper helper, ServerPlayer killer, List<Zombie> zombies) {
        Vec3 at = zombies.getFirst().position();
        for (Zombie zombie : zombies) {
            zombie.hurtServer(helper.getLevel(), killer.damageSources().playerAttack(killer), LETHAL_HIT);
        }
        AABB around = new AABB(at, at).inflate(1.5);
        int count = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, around)) {
            count += item.getItem().getCount();
            item.discard();
        }
        return count;
    }

    private static Zombie helmeted(GameTestHelper helper, BlockPos pos) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, pos);
        // the bay stands open to the sky, and a bare-headed zombie's sunburn would pass for harm
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        return zombie;
    }

    private static String stats(Zombie zombie) {
        return String.format("health %.1f, attack %.1f, armor %.1f", zombie.getMaxHealth(),
                zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), zombie.getAttributeValue(Attributes.ARMOR));
    }
}
