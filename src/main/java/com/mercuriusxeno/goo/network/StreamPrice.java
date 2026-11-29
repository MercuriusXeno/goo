package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.program.Expr;
import com.mercuriusxeno.goo.ability.program.PlacementPrice;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a stream draining on placement charges its payer as each thing it
 * does happens, each price exact, the payer's remainder paying first: a
 * share of the ability's cost for each thing it lays, and a step's own price
 * for each other unit.
 * goop-drains-per-cubic-meter-of-slime-placed
 * decay-pays-per-block-degraded-and-bite
 * sprayer-holds-a-canister-sideways-like-a-caulk-gun
 *
 * @param player   the streaming player
 * @param ability  the stream ability
 * @param paysFrom where the stream pays from: the player's goo, or a held sprayer's canister
 */
record StreamPrice(ServerPlayer player, AbilityDefinition ability, PaysFrom paysFrom) implements PlacementPrice {

    @Override
    public boolean pay(int placementsPerCost) {
        return pay(placementShare(placementsPerCost));
    }

    @Override
    public GooFraction placementShare(int placementsPerCost) {
        return ability.cost().exactIn(GooValues.of(player.level())).dividedBy(placementsPerCost);
    }

    // ability-cost-builds-as-a-one-type-by-type-value: a step's price field reads the live values as the cost does
    @Override
    public GooFraction priced(Expr unitPrice) {
        return ability.cost().unitPriceIn(unitPrice, () -> GooValues.of(player.level()));
    }

    @Override
    public boolean affords(GooFraction unitPrice) {
        return AbilityCharges.affords(player, paysFrom, ability.gooType(), unitPrice);
    }

    @Override
    public boolean pay(GooFraction unitPrice) {
        return AbilityCharges.charge(player, paysFrom, ability.gooType(), unitPrice);
    }
}
