package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.reserve.Reserve;
import com.mercuriusxeno.goo.ability.reserve.ReserveDrain;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Drains the host's target player into a reserve behind the bars for one held
 * tick and finishes; the held stream runs it again each tick right click
 * stays down, so releasing stops the drain. Health is set lower with no
 * damage event, so no flinch, sound, red flash or invulnerability frames
 * follow; hunger drains beside health into reserve shanks. Jelly Reserve is
 * {@code reserve_drain drain=0.05 ratio=0.5 cap=10 floor=0.5}, every amount in hearts and shanks.
 * reserve-hearts-sit-behind-the-bar
 * reserve-channels-on-jelly
 *
 * @param drain the hearts one held tick drains
 * @param ratio the reserve hearts one drained heart banks
 * @param cap   the most reserve hearts that may stand
 * @param floor the health the drain never takes the player under, in hearts
 */
public record ReserveDrainStep(Expr drain, Expr ratio, Expr cap, Expr floor) implements Step {

    private static final String NAME = "reserve_drain";

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<ReserveDrainStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf("drain").forGetter(ReserveDrainStep::drain),
            Expr.CODEC.fieldOf("ratio").forGetter(ReserveDrainStep::ratio),
            Expr.CODEC.fieldOf("cap").forGetter(ReserveDrainStep::cap),
            Expr.CODEC.fieldOf("floor").forGetter(ReserveDrainStep::floor)
    ).apply(inst, ReserveDrainStep::new));

    /**
     * The registered type.
     */
    public static final StepType<ReserveDrainStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<ReserveDrainStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        TargetHost host = context.hostAs(TargetHost.class);
        if (takesEntity(host.target())) {
            Player player = (Player) host.target();
            ReserveDrain reserve = new ReserveDrain(drain.evaluateFloat(context), ratio.evaluateFloat(context),
                    cap.evaluateFloat(context), floor.evaluateFloat(context));
            drawPaidFor(player, reserve, host.placementPrice());
        }
        return true;
    }

    /**
     * Draws one held tick into the reserves as far as the player pays for the points it banks: the whole tick
     * where the player covers it, else its health half alone where the player covers the heart, else nothing.
     * reserve-pays-per-point-banked
     *
     * @param player  the reserving player
     * @param reserve the drain this tick runs
     * @param price   the host's placement price
     */
    private static void drawPaidFor(Player player, ReserveDrain reserve, PlacementPrice price) {
        Reserve standing = player.getData(GooAttachments.RESERVE);
        int food = player.getFoodData().getFoodLevel();
        GooFraction perPoint = price.placementShare(1);
        for (ReserveDrain.Drawn drawn : List.of(reserve.draw(standing, player.getHealth(), food),
                reserve.drawHealth(standing, player.getHealth(), food))) {
            GooFraction banked = perPoint.times(GooFraction.of(pointsBanked(standing, drawn.reserve())));
            if (price.affords(banked)) {
                player.setData(GooAttachments.RESERVE, drawn.reserve());
                player.setHealth(drawn.health());
                player.getFoodData().setFoodLevel(drawn.food());
                price.pay(banked);
                return;
            }
        }
    }

    /**
     * The points a tick banks into the reserves, each half heart and each half shank one point of health or
     * hunger reaching them.
     * reserve-pays-per-point-banked
     *
     * @param before the reserve before the tick
     * @param after  the reserve after it
     * @return the points banked, zero for a tick banking none
     */
    static int pointsBanked(Reserve before, Reserve after) {
        return Math.max(0, after.heartHalves() - before.heartHalves())
                + Math.max(0, after.shankHalves() - before.shankHalves());
    }


    /**
     * Reserve drains a player.
     * decision steps-declare-the-entities-they-take
     *
     * @param entity the candidate
     * @return true where the step acts on it
     */
    @Override
    public boolean takesEntity(Entity entity) {
        return entity instanceof Player;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(drain, ratio, cap, floor);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
