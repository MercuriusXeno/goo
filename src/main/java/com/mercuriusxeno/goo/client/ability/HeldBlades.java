package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.Delivery;
import com.mercuriusxeno.goo.ability.program.BladeStep;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler;
import com.mercuriusxeno.goo.client.throwing.GloveUseTracker;
import com.mercuriusxeno.goo.item.GooCasters;
import com.mercuriusxeno.goo.network.BoneBladePayload;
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

    private HeldBlades() {
    }

    /**
     * Takes a shotel the server latched or dissolved.
     *
     * @param payload the shotel's standing
     * @param context the network context
     */
    public static void onPayload(BoneBladePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> standing(payload.casterId(), payload.standing()));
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
     * turning into the shotel as the hold runs; none otherwise, the stack drawing as it casts.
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
        AbilitySyncHandler.ClientAbility selected = BlobRest.selectedAbility(mc.player);
        return selected == null ? 0f : formingShare(BladeStep.in(selected.behaviors()).isPresent(),
                selected.delivery(), GloveUseTracker.heldTicks());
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
     * The share of the shotel a hold has formed: the hold's share of Blade's charge, from a sliver on its first
     * held tick, so the hand grips the forming hilt at once; none for a selection forming no shotel or no hold.
     * decision blade-forms-a-bone-shotel-in-hand
     *
     * @param formsAShotel whether the selection is Blade's
     * @param delivery     the selection's delivery, whose charge the hold fills
     * @param heldTicks    the ticks right click has been held, 0 for no hold
     * @return the share formed, 0 none to 1 whole
     */
    static float formingShare(boolean formsAShotel, Delivery delivery, int heldTicks) {
        if (!formsAShotel || heldTicks <= 0) {
            return 0f;
        }
        return Math.max(FIRST_SLIVER, delivery.chargeShare(heldTicks));
    }

    /** Forgets every shotel, as leaving a world does. */
    public static void clear() {
        HOLDING.clear();
    }
}
