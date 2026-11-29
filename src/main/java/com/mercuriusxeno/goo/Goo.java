package com.mercuriusxeno.goo;

import com.mercuriusxeno.goo.registry.*;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(Goo.MODID)
public class Goo {

    public static final String MODID = GooTypes.NAMESPACE;
    public static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Registers all deferred registries, event listeners, and config on mod construction.
     *
     * @param modEventBus  the mod event bus
     * @param modContainer the mod container
     */
    public Goo(IEventBus modEventBus, ModContainer modContainer) {
        registerDeferredRegistries(modEventBus);
        GooTypeRegistry.init(modEventBus);
        registerModListeners(modEventBus);

        modContainer.registerConfig(ModConfig.Type.LOCAL, GooConfig.SPEC);

        GooEventWiring.register(modEventBus);

        LOGGER.info("Goo mod initialized");
    }

    /**
     * Registers all deferred registries with the mod event bus.
     *
     * @param modEventBus the mod event bus
     */
    private static void registerDeferredRegistries(IEventBus modEventBus) {
        registerCoreRegistries(modEventBus);
        registerContentRegistries(modEventBus);
    }

    /**
     * Registers fluid, block, item, and entity registries.
     *
     * @param modEventBus the mod event bus to register on
     */
    private static void registerCoreRegistries(IEventBus modEventBus) {
        GooFluidTypes.FLUID_TYPES.register(modEventBus);
        GooFluids.FLUIDS.register(modEventBus);
        GooBlocks.BLOCKS.register(modEventBus);
        GooItems.ITEMS.register(modEventBus);
        GooBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        GooEntities.ENTITIES.register(modEventBus);
    }

    /**
     * Registers data component, particle, and creative tab registries.
     *
     * @param modEventBus the mod event bus to register on
     */
    private static void registerContentRegistries(IEventBus modEventBus) {
        GooDataComponents.DATA_COMPONENTS.register(modEventBus);
        GooAttachments.ATTACHMENT_TYPES.register(modEventBus);
        GooMobEffects.register(modEventBus);
        GooParticles.PARTICLE_TYPES.register(modEventBus);
        GooSounds.SOUND_EVENTS.register(modEventBus);
        GooCreativeTabs.TABS.register(modEventBus);
        GooRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        GooDensityFunctions.DENSITY_FUNCTION_TYPES.register(modEventBus);
        GooPlacementModifiers.PLACEMENT_MODIFIER_TYPES.register(modEventBus);
        GooSurfaceRules.CONDITION_TYPES.register(modEventBus);
        GooStructures.STRUCTURE_TYPES.register(modEventBus);
        GooStructures.PLACEMENT_TYPES.register(modEventBus);
        GooStructures.PROCESSOR_TYPES.register(modEventBus);
        GooFeatures.FEATURES.register(modEventBus);
        GooPoiTypes.POI_TYPES.register(modEventBus);
        GooStructures.PIECE_TYPES.register(modEventBus);
    }

    /**
     * Registers the mod event bus listener for tickets.
     *
     * @param modEventBus the mod event bus
     */
    private static void registerModListeners(IEventBus modEventBus) {
        modEventBus.addListener(GooTickets::register);
    }
}
