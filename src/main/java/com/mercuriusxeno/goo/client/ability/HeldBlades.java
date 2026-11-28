package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.item.GooCasters;
import com.mercuriusxeno.goo.network.BoneBladePayload;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Blade's bone shotels on this client, as the server latches them. A caster's glove or goo holding a shotel draws
 * as an item held in hand, the hand turned from its palm-up casting pose to grip the shotel as a sword is gripped,
 * so the shotel swings with the arm in first and third person alike.
 * decision blade-forms-a-bone-shotel-in-hand
 */
public final class HeldBlades {

    /** The casters holding a shotel, by entity id. */
    private static final Set<Integer> HOLDING = new HashSet<>();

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

    /** Forgets every shotel, as leaving a world does. */
    public static void clear() {
        HOLDING.clear();
    }
}
