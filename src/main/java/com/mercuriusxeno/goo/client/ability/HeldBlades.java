package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.Delivery;
import com.mercuriusxeno.goo.ability.program.BladeStep;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler;
import com.mercuriusxeno.goo.client.throwing.GloveUseTracker;
import com.mercuriusxeno.goo.item.GooCasters;
import com.mercuriusxeno.goo.network.BoneBladePayload;
import com.mercuriusxeno.goo.network.BoneBlades;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Blade's bone shotels on this client, as the server latches them. A caster's glove or goo holding a shotel draws
 * as an item held in hand, the hand turned from its palm-up casting pose to grip the shotel's flat bone sprite as a
 * sword is gripped, so the shotel swings with the arm in first and third person alike; while right click holds
 * Blade the shotel grows in the grip, hilt first, as the hold fills its charge.
 * decision blade-forms-a-bone-shotel-in-hand
 */
public final class HeldBlades {

    /** The casters holding a shotel, by entity id. */
    private static final Set<Integer> HOLDING = new HashSet<>();
    /** The least share a hold's first tick shows, so the forming hilt stands in the hand from the press. */
    static final float FIRST_SLIVER = 0.01f;
    /** The most ticks a whole hold let go shows its shotel waiting on the server's latch, a second. */
    static final int LATCH_WAIT_TICKS = 20;
    private static final long NOT_RELEASED = Long.MIN_VALUE;
    /** The caster id of a stack no player casts from. */
    public static final int NO_CASTER = -1;
    /** The game tick the local player let go a whole Blade hold whose latch has not come back. */
    private static long releasedWholeAt = NOT_RELEASED;

    private HeldBlades() {
    }

    /**
     * Takes a shotel the server latched or dissolved.
     *
     * @param payload the shotel's standing
     * @param context the network context
     */
    public static void onPayload(BoneBladePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getId() == payload.casterId()) {
                latchAnswered();
            }
            standing(payload.casterId(), payload.standing());
            // blade-shotel-scatters-into-bone-and-pulls-into-the-palm: a dissolved shotel bursts into bone
            ShotelScatters.onStanding(payload);
        });
    }

    static void standing(int casterId, boolean standing) {
        if (standing) {
            HOLDING.add(casterId);
        } else {
            HOLDING.remove(casterId);
        }
    }

    /**
     * @param casterId the caster's entity id
     * @return whether the caster holds a shotel on this client
     */
    public static boolean holds(int casterId) {
        return HOLDING.contains(casterId);
    }

    /**
     * Whether a stack held by an owner is the caster its shotel stands in: the owner is a player holding a shotel,
     * and the stack is the glove or goo that player casts from.
     *
     * @param owner the entity holding the stack, or null for none
     * @param stack the stack drawn
     * @return true where the stack draws gripping the shotel
     */
    public static boolean bladedIn(@Nullable LivingEntity owner, ItemStack stack) {
        return owner instanceof Player player && HOLDING.contains(player.getId())
                && GooCasters.drawnAsCaster(player, stack);
    }

    /**
     * How far the shotel in a held stack has formed: whole while it stands latched in the stack; while the local
     * player holds Blade's right click on the stack it casts from, the hold's share of Blade's charge, the blob
     * turning into the shotel as the hold runs, and whole from a whole hold's release until the server's latch comes
     * back; none otherwise, the stack drawing as it casts.
     * decision blade-forms-a-bone-shotel-in-hand
     *
     * @param owner the entity holding the stack, or null for none
     * @param stack the stack drawn
     * @return the share formed, 0 none to 1 whole
     */
    public static float formedIn(@Nullable LivingEntity owner, ItemStack stack) {
        if (bladedIn(owner, stack)) {
            return 1f;
        }
        Minecraft mc = Minecraft.getInstance();
        if (owner == null || owner != mc.player || !GooCasters.drawnAsCaster(mc.player, stack)) {
            return 0f;
        }
        return formedByTheLocalPlayer(mc);
    }

    // The share the local player's hold shows, its live hold's or a whole hold's awaiting the latch.
    private static float formedByTheLocalPlayer(Minecraft mc) {
        AbilitySyncHandler.ClientAbility selected = BlobRest.selectedAbility(mc.player);
        float forming = selected == null ? 0f : formingShare(formsAShotel(selected), selected.delivery(),
                GloveUseTracker.heldTicks(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        return mc.level == null ? forming : shownFormedAt(forming, mc.level.getGameTime());
    }

    /**
     * How far the shotel has formed in a stack, for whichever player casts from it: the share its holder's shotel
     * stands at, none for a stack no player casts a shotel from.
     * decision blade-forms-a-bone-shotel-in-hand
     *
     * @param stack the stack drawn
     * @return the share formed, 0 none to 1 whole
     */
    public static float formedInStack(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return 0f;
        }
        for (Player player : mc.level.players()) {
            float formed = GooCasters.drawnAsCaster(player, stack) ? formedIn(player, stack) : 0f;
            if (formed > 0f) {
                return formed;
            }
        }
        return 0f;
    }

    /**
     * The player casting from a stack, whose shotel it grips and whose scatter swells its palm blob.
     * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
     *
     * @param stack the stack drawn
     * @return the player's entity id, or {@link #NO_CASTER} for a stack no player in the level casts from
     */
    public static int casterOfStack(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return NO_CASTER;
        }
        for (Player player : mc.level.players()) {
            if (GooCasters.drawnAsCaster(player, stack)) {
                return player.getId();
            }
        }
        return NO_CASTER;
    }

    /**
     * The share of the shotel a hold has formed at a rendered frame: the hold's share of Blade's charge, its held
     * ticks and the frame's partial tick together, so the shotel grows every frame rather than once a tick; from a
     * sliver on its first held frame, so the hand grips the forming hilt at once; none for a selection forming no
     * shotel or no hold.
     * decision blade-forms-a-bone-shotel-in-hand
     * decision blade-shotel-grows-diagonally-out-of-its-handle
     *
     * @param formsAShotel whether the selection is Blade's
     * @param delivery     the selection's delivery, whose charge the hold fills
     * @param heldTicks    the ticks right click has been held, 0 for no hold
     * @param partialTick  the share of the next tick the frame has run
     * @return the share formed, 0 none to 1 whole
     */
    static float formingShare(boolean formsAShotel, Delivery delivery, int heldTicks, float partialTick) {
        if (!formsAShotel || heldTicks <= 0) {
            return 0f;
        }
        float share = delivery.charges() ? Math.clamp((heldTicks + partialTick) / delivery.chargeTicks(), 0f, 1f) : 1f;
        return Math.max(FIRST_SLIVER, share);
    }

    /**
     * Whether the local player's held caster selects Blade.
     *
     * @param player the local player
     * @return true where the selection forms a shotel
     */
    public static boolean selectionFormsAShotel(Player player) {
        return formsAShotel(BlobRest.selectedAbility(player));
    }

    /**
     * The ticks the local player's held caster's selection takes to fill its charge, Blade's for a Blade selection.
     *
     * @param player the local player
     * @return the ticks, 0 for no selection or one that does not charge
     */
    public static int selectionChargeTicks(Player player) {
        AbilitySyncHandler.ClientAbility selected = BlobRest.selectedAbility(player);
        return selected == null ? 0 : selected.delivery().chargeTicks();
    }

    private static boolean formsAShotel(AbilitySyncHandler.@Nullable ClientAbility selected) {
        return selected != null && BladeStep.in(selected.behaviors()).isPresent();
    }

    /**
     * Marks the local player's Blade hold let go: a hold that filled its charge shows the shotel whole until the
     * server's latch comes back, so the glove shows no blob in the round trip between.
     * decision blade-forms-a-bone-shotel-in-hand
     *
     * @param player    the local player
     * @param heldTicks the ticks the hold ran
     */
    public static void letGo(Player player, int heldTicks) {
        AbilitySyncHandler.ClientAbility selected = BlobRest.selectedAbility(player);
        if (formsAShotel(selected) && BoneBlades.formsAt(selected.delivery().chargeShare(heldTicks))) {
            releasedWhole(player.level().getGameTime());
        }
    }

    /**
     * Marks a whole Blade hold let go at a game tick.
     *
     * @param gameTime the game tick the hold was let go
     */
    static void releasedWhole(long gameTime) {
        releasedWholeAt = gameTime;
    }

    /** Ends the wait on a latch, as the server's answer for the local player arrives. */
    static void latchAnswered() {
        releasedWholeAt = NOT_RELEASED;
    }

    /**
     * The share the local player's shotel shows: whole while a whole hold let go waits on the server's latch, at
     * most the latch's wait, and the hold's forming share otherwise.
     * decision blade-forms-a-bone-shotel-in-hand
     *
     * @param formingShare the share the live hold has formed
     * @param now          the game tick
     * @return the share shown, 0 none to 1 whole
     */
    static float shownFormedAt(float formingShare, long now) {
        boolean awaitsTheLatch = releasedWholeAt != NOT_RELEASED && now - releasedWholeAt <= LATCH_WAIT_TICKS;
        return awaitsTheLatch ? 1f : formingShare;
    }

    /** Forgets every shotel, as leaving a world does. */
    public static void clear() {
        HOLDING.clear();
        latchAnswered();
        ShotelScatters.clear();
    }
}
