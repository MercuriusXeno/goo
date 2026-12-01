package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.HeldRoute;
import com.mercuriusxeno.goo.item.SprayerFlow;
import com.mercuriusxeno.goo.item.SprayerItem;
import com.mercuriusxeno.goo.item.SprayerNozzle;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NonNull;
import java.util.Optional;

/**
 * Client-to-server payload: the goo type, flow and nozzle the sprayer's wheel set, which the held sprayer keeps, as
 * GloveSelectPayload carries the glove's pick.
 * decision sprayer-wheel-picks-nozzle-flow-and-goo-type
 *
 * @param gooTypeId the picked goo type's id, empty where none was picked
 * @param abilityId the picked ability's id, empty where the type's residual sprays
 * @param flow      the picked flow
 * @param nozzle    the picked nozzle
 */
public record SprayerSelectPayload(String gooTypeId, String abilityId, SprayerFlow flow, SprayerNozzle nozzle)
        implements CustomPacketPayload {

    /** Payload type ID for registration. */
    public static final Type<SprayerSelectPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Goo.MODID, "sprayer_select"));

    /** Stream codec for encoding/decoding. */
    public static final StreamCodec<FriendlyByteBuf, SprayerSelectPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SprayerSelectPayload::gooTypeId,
            ByteBufCodecs.STRING_UTF8, SprayerSelectPayload::abilityId,
            SprayerFlow.STREAM_CODEC.cast(), SprayerSelectPayload::flow,
            SprayerNozzle.STREAM_CODEC.cast(), SprayerSelectPayload::nozzle,
            SprayerSelectPayload::new);

    /** The ability id a pick naming none sends, leaving the picked type's residual to spray. */
    public static final String NO_ABILITY_PICKED = "";

    /**
     * A pick naming no ability, so the picked type's residual sprays.
     *
     * @param gooTypeId the picked goo type's id, empty where none was picked
     * @param flow      the picked flow
     * @param nozzle    the picked nozzle
     */
    public SprayerSelectPayload(String gooTypeId, SprayerFlow flow, SprayerNozzle nozzle) {
        this(gooTypeId, NO_ABILITY_PICKED, flow, nozzle);
    }

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * Keeps the pick on the sprayer the player holds, on the server thread.
     *
     * @param payload the pick
     * @param context the network context
     */
    public static void handle(SprayerSelectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                keepOnTheHeldSprayer(player, payload);
            }
        });
    }

    /**
     * Keeps a pick on the sprayer the player holds; a pick naming a goo type no one knows, an ability the sprayer
     * does not spray, one of another type or one the player has not learned, or a player holding no sprayer, changes
     * nothing. A pick naming no type leaves the canister's most held sprayable type to spray, and one naming no
     * ability leaves the type's residual, which requires no item.
     * decision sprayer-wheel-keeps-ability-petals-around-an-inner-wheel
     * decision if-it-sprays-the-sprayer-sprays-it: each keeps its recipe lock on the sprayer as on the glove
     *
     * @param player  the picking player
     * @param payload the pick
     */
    public static void keepOnTheHeldSprayer(ServerPlayer player, SprayerSelectPayload payload) {
        ItemStack sprayer = SprayerItem.heldSprayer(player);
        Optional<ResourceKey<GooTypeDefinition>> type = Optional.ofNullable(GooTypes.known(payload.gooTypeId()));
        if (sprayer.isEmpty() || type.isEmpty() && !payload.gooTypeId().isEmpty()
                || refusesAbility(player, type, payload.abilityId())) {
            return;
        }
        Optional<Identifier> ability = Optional.of(payload.abilityId()).filter(id -> !id.isEmpty())
                .map(Identifier::tryParse);
        SprayerItem.keepSetting(sprayer, new SprayerSetting(type, ability, payload.flow(), payload.nozzle()));
    }

    /**
     * Whether a pick's ability refuses the whole pick: it names an ability that is no id, or one the sprayer may
     * not keep. A pick naming none refuses nothing.
     *
     * @param player    the picking player
     * @param type      the picked type
     * @param abilityId the picked ability's id string, empty where none was picked
     * @return true where the sprayer keeps its standing setting
     */
    private static boolean refusesAbility(ServerPlayer player, Optional<ResourceKey<GooTypeDefinition>> type,
                                          String abilityId) {
        if (abilityId.isEmpty()) {
            return false;
        }
        Identifier id = Identifier.tryParse(abilityId);
        return id == null || !spraysKnown(player, type, id);
    }

    /**
     * Whether a picked ability is one the sprayer sprays, of the picked type, and known to the player.
     *
     * @param player    the picking player
     * @param type      the picked type
     * @param abilityId the picked ability's id
     * @return true where the sprayer may keep the pick
     */
    private static boolean spraysKnown(ServerPlayer player, Optional<ResourceKey<GooTypeDefinition>> type,
                                       Identifier abilityId) {
        AbilityDefinition ability = AbilityRegistry.of(player.level()).getAbility(abilityId);
        return ability != null && type.filter(picked -> picked == ability.gooType()).isPresent()
                && HeldRoute.sprays(ability.delivery(), ability.badge())
                && ability.isKnownTo(PlayerKnowledge.of(player));
    }
}
