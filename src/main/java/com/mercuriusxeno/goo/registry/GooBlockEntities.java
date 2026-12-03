package com.mercuriusxeno.goo.registry;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.block.ability.WispBlockEntity;
import com.mercuriusxeno.goo.block.alienstructure.AlienCacheBlockEntity;
import com.mercuriusxeno.goo.block.alientech.AlienElevatorBlockEntity;
import com.mercuriusxeno.goo.block.alientech.LightBeaconBlockEntity;
import com.mercuriusxeno.goo.block.alientech.OculusBlockEntity;
import com.mercuriusxeno.goo.block.alientech.ReflectorBlockEntity;
import com.mercuriusxeno.goo.block.alientech.RelayBlockEntity;
import com.mercuriusxeno.goo.block.canister.CanisterBlockEntity;
import com.mercuriusxeno.goo.block.crucible.CrucibleBlockEntity;
import com.mercuriusxeno.goo.block.gasket.ChoralGasketBlockEntity;
import com.mercuriusxeno.goo.block.hub.HubBlockEntity;
import com.mercuriusxeno.goo.block.plexer.PlexerBlockEntity;
import com.mercuriusxeno.goo.block.reactor.ReactorBlockEntity;
import com.mercuriusxeno.goo.block.statue.StatueBlockEntity;
import com.mercuriusxeno.goo.block.vat.VatBlockEntity;
import com.mercuriusxeno.goo.block.zone.DimensionDoorBlockEntity;
import com.mercuriusxeno.goo.fluid.GooFluidBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class GooBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Goo.MODID);

    /**
     * The block entity carrying an in-world goo fluid block's type.
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GooFluidBlockEntity>> GOO_FLUID =
            BLOCK_ENTITIES.register(GooFluids.GOO_PATH,
                    () -> new BlockEntityType<>(GooFluidBlockEntity::new, GooBlocks.GOO_FLUID.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrucibleBlockEntity>> CRUCIBLE =
            BLOCK_ENTITIES.register("crucible",
                    () -> new BlockEntityType<>(CrucibleBlockEntity::new, GooBlocks.CRUCIBLE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HubBlockEntity>> HUB =
            BLOCK_ENTITIES.register("hub",
                    () -> new BlockEntityType<>(HubBlockEntity::new, GooBlocks.HUB.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlexerBlockEntity>> PLEXER =
            BLOCK_ENTITIES.register("plexer",
                    () -> new BlockEntityType<>(PlexerBlockEntity::new, GooBlocks.PLEXER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReactorBlockEntity>> REACTOR =
            BLOCK_ENTITIES.register("reactor",
                    () -> new BlockEntityType<>(ReactorBlockEntity::new, GooBlocks.REACTOR.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VatBlockEntity>> VAT =
            BLOCK_ENTITIES.register("vat",
                    () -> new BlockEntityType<>(VatBlockEntity::new, GooBlocks.VAT.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CanisterBlockEntity>> CANISTER =
            BLOCK_ENTITIES.register("canister",
                    () -> new BlockEntityType<>(CanisterBlockEntity::new, GooBlocks.CANISTER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StatueBlockEntity>> STATUE =
            BLOCK_ENTITIES.register("statue",
                    () -> new BlockEntityType<>(StatueBlockEntity::new, GooBlocks.STATUE.get()));

    /** The wisp's block entity, which its renderer draws (decision radiant-wisps-where-light-is-low). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WispBlockEntity>> WISP =
            BLOCK_ENTITIES.register("wisp",
                    () -> new BlockEntityType<>(WispBlockEntity::new, GooBlocks.WISP.get()));

    /** A room doorway cell (decision room-door-wears-the-end-portal-starfield). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DimensionDoorBlockEntity>> DIMENSION_DOOR =
            BLOCK_ENTITIES.register("dimension_door",
                    () -> new BlockEntityType<>(DimensionDoorBlockEntity::new, GooBlocks.DIMENSION_DOOR.get()));

    /** A reflector's links and light (decision reflector-rails-carry-the-brightest-light). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReflectorBlockEntity>> REFLECTOR =
            BLOCK_ENTITIES.register("reflector",
                    () -> new BlockEntityType<>(ReflectorBlockEntity::new, GooBlocks.REFLECTOR.get()));

    /** The light beacon's block entity, which its renderer draws the column for (decision bulb-one-model-max-light-beacon-combo). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LightBeaconBlockEntity>> LIGHT_BEACON =
            BLOCK_ENTITIES.register("light_beacon",
                    () -> new BlockEntityType<>(LightBeaconBlockEntity::new, GooBlocks.LIGHT_BEACON.get()));

    /** The oculus's block entity, which lists it as a Blink node (decision oculus-prism-becomes-a-hovering-eye). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OculusBlockEntity>> OCULUS =
            BLOCK_ENTITIES.register("oculus",
                    () -> new BlockEntityType<>(OculusBlockEntity::new, GooBlocks.OCULUS.get()));

    /** The relay's block entity, which carries its network's signal (decision relay-prism-carries-the-signal-through-air). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayBlockEntity>> RELAY =
            BLOCK_ENTITIES.register("relay",
                    () -> new BlockEntityType<>(RelayBlockEntity::new, GooBlocks.RELAY.get()));

    /** The alien elevator's ticks, which push what stands in its column (decision alien-elevator-pushes-up-or-down-its-column). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlienElevatorBlockEntity>> ALIEN_ELEVATOR =
            BLOCK_ENTITIES.register("alien_elevator",
                    () -> new BlockEntityType<>(AlienElevatorBlockEntity::new, GooBlocks.ALIEN_ELEVATOR.get()));

    /** The alien cache's contents (decision lunar-loot-sits-in-a-new-alien-cache-block). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlienCacheBlockEntity>> ALIEN_CACHE =
            BLOCK_ENTITIES.register("alien_cache", () -> new BlockEntityType<>(
                    (pos, state) -> new AlienCacheBlockEntity(GooBlockEntities.ALIEN_CACHE.get(), pos, state),
                    GooBlocks.ALIEN_CACHE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChoralGasketBlockEntity>> CHORAL_GASKET =
            BLOCK_ENTITIES.register("choral_gasket",
                    () -> new BlockEntityType<>(ChoralGasketBlockEntity::new, GooBlocks.CHORAL_GASKET_BLOCK.get()));

}
