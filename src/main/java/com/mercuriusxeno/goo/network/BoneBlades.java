package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.program.BladeStep;
import com.mercuriusxeno.goo.item.GooCasters;
import com.mercuriusxeno.goo.item.GooGloveItem;
import com.mercuriusxeno.goo.item.GooItem;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The bone shotels standing on the server, one at most to a caster: a shotel latches once a hold of Blade's right
 * click is carried through its whole charge, the caster's hand casts nothing else while it stands, and the next
 * right click dissolves it, as a strike finding too little Osseous does. Each shotel keeps the grip it formed in, and
 * the attack its caster is making, which tells the mob struck from the mobs its sweep catches.
 * decision blade-forms-a-bone-shotel-in-hand
 * decision blade-dissolves-when-it-leaves-the-hand
 * decision blade-shotel-sweeps-like-a-sword
 */
public final class BoneBlades {

    private final Map<UUID, Blade> standing = new HashMap<>();
    private final Map<UUID, Strike> striking = new HashMap<>();

    /**
     * The attack a shotel's caster is making: the entity it strikes, which alone takes the shotel's damage while the
     * mobs its sweep catches take vanilla's, and whether a critical hit bars the sweep.
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param targetId         the id of the entity the attack strikes, a multipart entity's whole
     * @param critBarsTheSweep whether the attack is a critical hit that disables the sweep
     */
    public record Strike(int targetId, boolean critBarsTheSweep) {
    }

    /**
     * One latched shotel.
     *
     * @param rightHand whether it stands in the right hand
     * @param grip      the hand and caster it formed in
     * @param damage    the damage each strike deals
     * @param drain     the whole mB of Osseous each strike drains
     */
    public record Blade(boolean rightHand, Grip grip, float damage, int drain) {

        /**
         * The shotel a Blade step lays.
         *
         * @param step      the Blade step
         * @param rightHand whether the casting hand is the right
         * @param grip      the hand and caster it forms in
         * @return the shotel
         */
        public static Blade of(BladeStep step, boolean rightHand, Grip grip) {
            return new Blade(rightHand, grip, step.damage(), step.drain());
        }
    }

    /**
     * The hand a shotel formed in and the caster it formed from: the shotel lives while that hand still holds that
     * caster, and strikes from it.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param hand    the casting hand
     * @param slot    the hotbar slot selected at the latch, which a main-hand shotel stays bound to
     * @param rawGoo  the goo type of the raw goo it formed from, null for a glove
     */
    public record Grip(InteractionHand hand, int slot, @Nullable ResourceKey<GooTypeDefinition> rawGoo) {

        /**
         * The grip of the caster a player casts from.
         *
         * @param player the casting player, holding a caster
         * @return the grip
         */
        public static Grip of(Player player) {
            InteractionHand hand = Objects.requireNonNullElse(GooCasters.casterHand(player),
                    InteractionHand.MAIN_HAND);
            return new Grip(hand, player.getInventory().getSelectedSlot(), GooCasters.bareHandedType(player));
        }

        /**
         * Whether the player's hand still holds the caster the shotel formed from: the hand it formed in holds the
         * same glove or goo, a main-hand caster from the same hotbar slot. What the other hand takes up leaves it
         * be, as a glove taken into the off hand beside main-hand goo does (audit 2026-11-28: the shotel read the
         * hand the player casts from, so a glove in the other hand took the cast and dissolved it).
         * decision blade-dissolves-when-it-leaves-the-hand
         *
         * @param player the player
         * @return true while the shotel's hand holds its caster
         */
        public boolean heldBy(Player player) {
            if (hand == InteractionHand.MAIN_HAND && player.getInventory().getSelectedSlot() != slot) {
                return false;
            }
            ItemStack held = player.getItemInHand(hand);
            return rawGoo == null ? held.getItem() instanceof GooGloveItem
                    : held.getItem() instanceof GooItem && rawGoo.equals(GooStacks.keyOf(held));
        }

        /**
         * Whether the player's attack strikes with the shotel: the main hand holds its caster, or the shotel stands in
         * an off-hand glove and the main hand is empty.
         *
         * @param player the attacking player
         * @return true where the hit is the shotel's
         */
        public boolean strikesFor(Player player) {
            return heldBy(player) && (hand == InteractionHand.MAIN_HAND || player.getMainHandItem().isEmpty());
        }
    }

    /**
     * Whether a hold reached far enough to form the shotel: its whole charge.
     *
     * @param chargeShare the share of a full charge the hold reached, 0 to 1
     * @return true where the shotel forms
     */
    public static boolean formsAt(float chargeShare) {
        return chargeShare >= 1f;
    }

    /**
     * Latches a shotel in a caster's hand, replacing any it held.
     *
     * @param caster the caster's id
     * @param blade  the shotel
     */
    public void latch(UUID caster, Blade blade) {
        standing.put(caster, blade);
    }

    /**
     * @param caster the caster's id
     * @return the shotel the caster holds, empty for none
     */
    public Optional<Blade> bladeOf(UUID caster) {
        return Optional.ofNullable(standing.get(caster));
    }

    /**
     * Whether the caster's hand refuses a cast: it holds a shotel.
     *
     * @param caster the caster's id
     * @return true while a shotel stands in the caster's hand
     */
    public boolean refusesCast(UUID caster) {
        return standing.containsKey(caster);
    }

    /**
     * Records the attack a shotel's caster is making, replacing the one before.
     *
     * @param caster the caster's id
     * @param strike the attack
     */
    public void strike(UUID caster, Strike strike) {
        striking.put(caster, strike);
    }

    /**
     * @param caster the caster's id
     * @return the attack the caster is making, empty for none since its shotel latched
     */
    public Optional<Strike> strikeOf(UUID caster) {
        return Optional.ofNullable(striking.get(caster));
    }

    /**
     * Whether the caster's attack strikes the entity, rather than catching it in its sweep.
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param caster   the caster's id
     * @param entityId the id of the entity hurt
     * @return true where the entity is the attack's target
     */
    public boolean strikes(UUID caster, int entityId) {
        return strikeOf(caster).filter(strike -> strike.targetId() == entityId).isPresent();
    }

    /**
     * Dissolves a caster's shotel.
     *
     * @param caster the caster's id
     * @return whether a shotel stood to dissolve
     */
    public boolean dissolve(UUID caster) {
        striking.remove(caster);
        return standing.remove(caster) != null;
    }

    /** Dissolves every shotel, as a server stop does. */
    public void clear() {
        standing.clear();
        striking.clear();
    }
}
