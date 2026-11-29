package com.mercuriusxeno.goo.ability.dire;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.registry.GooAttachments;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Pays doom out: a doomed mob's next damage instance deals its bonus on top and clears the mark, so doom lasts until
 * the mob is struck.
 * decision doom-makes-the-next-hit-deal-bonus-by-time-doomed
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class DoomEvents {

    private DoomEvents() {
    }

    /**
     * Adds a doomed mob's bonus to the hit striking it and clears the mark.
     *
     * @param event the damage event, after armor
     */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity struck = event.getEntity();
        if (struck.level().isClientSide() || !struck.hasData(GooAttachments.DOOMED)) {
            return;
        }
        DoomMark mark = struck.getData(GooAttachments.DOOMED);
        struck.removeData(GooAttachments.DOOMED);
        event.setNewDamage(event.getNewDamage() + mark.bonusAt(struck.level().getGameTime()));
    }
}
