package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler.ClientAbility;
import com.mercuriusxeno.goo.client.throwing.SprayerUseTracker;
import com.mercuriusxeno.goo.item.CanisterFluidContent;
import com.mercuriusxeno.goo.item.CanisterItem;
import com.mercuriusxeno.goo.item.SprayerItem;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.network.HeldSpray;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.util.function.Predicate;

/**
 * Pours the ability the local player's sprayer sprays through that ability's visual in the client's cone visual
 * registry, as the glove pours its own: the cone leaves the sprayer's nozzle end along the look, the nozzle's shape of
 * the ability's own cone out to its range times the nozzle's reach multiple, the cone the server strikes. Each frame
 * pours the visuals that take a cone each frame, and each client tick those that take one each tick.
 * decision if-it-sprays-the-sprayer-sprays-it
 * decision spray-abilities-render-procedurally-bound-to-their-cone
 * decision nozzles-scale-a-sprayed-abilitys-cone-and-reach
 */
@EventBusSubscriber(modid = Goo.MODID, value = Dist.CLIENT)
public final class SprayerPours {

    private SprayerPours() {
    }

    /**
     * Pours the frame's cone while the local player sprays.
     *
     * @param event the frame's start
     */
    @SubscribeEvent
    public static void onFrameStart(RenderFrameEvent.Pre event) {
        pourFromTheHeldSprayer(ConeVisuals.Cadence.EACH_FRAME,
                event.getPartialTick().getGameTimeDeltaPartialTick(false));
    }

    /**
     * Pours the tick's cone while the local player sprays.
     *
     * @param event the client tick
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        pourFromTheHeldSprayer(ConeVisuals.Cadence.EACH_TICK, 1f);
    }

    private static void pourFromTheHeldSprayer(ConeVisuals.Cadence cadence, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused() || !SprayerUseTracker.spraysALoadedSprayer(player)) {
            return;
        }
        ItemStack sprayer = player.getUseItem();
        CanisterFluidContent content = CanisterItem.getFluidContent(SprayerItem.fittedCanister(sprayer));
        pour(player, SprayerItem.settingOf(sprayer), type -> content.volumeOf(type) > 0, cadence, partialTick);
    }

    /**
     * Pours the ability a sprayer's setting picks through its visual at one cadence, where the canister holds the
     * picked type: a residual, which no cone visual draws, pours nothing here.
     *
     * @param player      the spraying player
     * @param setting     what the sprayer's wheel set on it
     * @param held        whether the fitted canister holds a goo type
     * @param cadence     the cadence this pour runs at
     * @param partialTick the frame's partial tick
     */
    static void pour(Player player, SprayerSetting setting, Predicate<ResourceKey<GooTypeDefinition>> held,
                     ConeVisuals.Cadence cadence, float partialTick) {
        if (setting.pickedType().filter(held).isEmpty()) {
            return;
        }
        ClientAbility ability = setting.pickedAbility().map(Identifier::toString)
                .map(AbilitySyncHandler::findAbility).orElse(null);
        if (ability != null) {
            // nozzles-scale-a-sprayed-abilitys-cone-and-reach: the visual follows the cone the server strikes
            HeldSpray spray = HeldSpray.ofSprayer(setting, ability.delivery());
            ConeVisuals.pourAt(cadence, ability.id().toString(), new SprayCone(
                    SprayerUseTracker.nozzleEnd(player, partialTick), player.getViewVector(partialTick),
                    spray.shapeOf(ability.delivery()), spray.reaching(ability.delivery()).range()));
        }
    }
}
