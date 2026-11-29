package com.mercuriusxeno.goo.ability.dire;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * A mob turned ominous for good, as an ominous trial spawner makes its mobs: stronger and harder, wearing the trial
 * chamber's equipment where vanilla equips its kind, and rolling its loot table again on death the times this mark
 * holds. Saved with the mob and synced to every client drawing it.
 * decision ominous-turns-nearby-mobs-ominous-for-better-loot
 * decision dire-costs-and-values-are-spitballed-then-adjusted
 *
 * @param extraLootRolls the extra times the mob's loot table rolls on death
 */
public record Ominous(int extraLootRolls) {

    /** No omen: the mob is as it spawned. */
    public static final Ominous NONE = new Ominous(0);

    /** Saves the mark with the mob. */
    public static final MapCodec<Ominous> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.INT.fieldOf("extra_loot_rolls").forGetter(Ominous::extraLootRolls)
    ).apply(inst, Ominous::new));

    /** Syncs the mark to the clients drawing the mob. */
    public static final StreamCodec<ByteBuf, Ominous> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Ominous::extraLootRolls,
            Ominous::new);

    /** The trial chamber's equipment for the melee kinds vanilla's ominous spawner equips. */
    static final ResourceKey<LootTable> MELEE_EQUIPMENT =
            ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("equipment/trial_chamber_melee"));
    /** The trial chamber's equipment for the ranged kinds vanilla's ominous spawner equips. */
    static final ResourceKey<LootTable> RANGED_EQUIPMENT =
            ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("equipment/trial_chamber_ranged"));
    /** Vanilla's ominous spawner drops none of the equipment it hands out. */
    private static final float NO_EQUIPMENT_DROP = 0f;

    private static final Identifier HEALTH_ID = Identifier.fromNamespaceAndPath(Goo.MODID, "ominous_health");
    private static final Identifier ATTACK_ID = Identifier.fromNamespaceAndPath(Goo.MODID, "ominous_attack");
    private static final Identifier ARMOR_ID = Identifier.fromNamespaceAndPath(Goo.MODID, "ominous_armor");

    /**
     * How much stronger and harder an ominous mob gets, as its ability's JSON names it.
     *
     * @param healthShare    the share of base max health added
     * @param attackShare    the share of base attack damage added
     * @param armor          the armor points added
     * @param extraLootRolls the extra times the loot table rolls on death
     */
    public record Strength(double healthShare, double attackShare, double armor, int extraLootRolls) {
    }

    /**
     * Turns a mob ominous for good: a mob already ominous is left as it stands, so a second cast changes nothing.
     *
     * @param mob      the mob
     * @param strength how much stronger, harder and richer it gets
     * @return true where the mob turned now
     */
    public static boolean turn(Mob mob, Strength strength) {
        if (mob.hasData(GooAttachments.OMINOUS)) {
            return false;
        }
        mob.setData(GooAttachments.OMINOUS, new Ominous(strength.extraLootRolls()));
        raise(mob, Attributes.MAX_HEALTH, HEALTH_ID, strength.healthShare(),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        raise(mob, Attributes.ATTACK_DAMAGE, ATTACK_ID, strength.attackShare(),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        raise(mob, Attributes.ARMOR, ARMOR_ID, strength.armor(), AttributeModifier.Operation.ADD_VALUE);
        mob.setHealth(mob.getMaxHealth());
        equipmentOf(mob).ifPresent(table -> mob.equip(table, dropNothing()));
        return true;
    }

    /**
     * The trial chamber equipment vanilla's ominous spawner hands a mob of this kind: melee for the zombies, ranged
     * for the skeletons, none for a kind it gives none.
     *
     * @param mob the mob
     * @return the equipment table, empty for a kind vanilla leaves bare
     */
    static Optional<ResourceKey<LootTable>> equipmentOf(Mob mob) {
        if (mob instanceof Zombie) {
            return Optional.of(MELEE_EQUIPMENT);
        }
        return mob instanceof AbstractSkeleton ? Optional.of(RANGED_EQUIPMENT) : Optional.empty();
    }

    private static Map<EquipmentSlot, Float> dropNothing() {
        return Map.ofEntries(Arrays.stream(EquipmentSlot.values())
                .map(slot -> Map.entry(slot, NO_EQUIPMENT_DROP)).toArray(Map.Entry[]::new));
    }

    private static void raise(Mob mob, Holder<Attribute> attribute, Identifier id, double amount,
                              AttributeModifier.Operation operation) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null && amount != 0) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }
}
