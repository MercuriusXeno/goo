package com.mercuriusxeno.goo.ability.dire;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.registry.GooAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Pays an ominous mob's richer loot: killed by a player, it rolls its loot table again the times its mark holds, as
 * extra drops beside its own.
 * decision ominous-turns-nearby-mobs-ominous-for-better-loot
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class OminousEvents {

    private OminousEvents() {
    }

    /**
     * Adds an ominous mob's extra rolls to its drops when a player killed it.
     *
     * @param event the drops event
     */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level) || !event.isRecentlyHit()
                || !mob.hasData(GooAttachments.OMINOUS)) {
            return;
        }
        int rolls = mob.getData(GooAttachments.OMINOUS).extraLootRolls();
        mob.getLootTable().ifPresent(table -> {
            for (int roll = 0; roll < rolls; roll++) {
                mob.dropFromLootTable(level, event.getSource(), true, table, stack -> event.getDrops().add(
                        new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), stack)));
            }
        });
    }
}
