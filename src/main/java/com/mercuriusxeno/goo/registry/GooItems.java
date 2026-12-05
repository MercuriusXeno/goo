package com.mercuriusxeno.goo.registry;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.block.alienstructure.AlienLookBlockItem;
import com.mercuriusxeno.goo.fluid.GooBucketItem;
import com.mercuriusxeno.goo.item.*;
import com.mercuriusxeno.goo.item.GooGloveItem.GloveTier;
import com.mercuriusxeno.goo.item.gasket.ChoralGasketItem;
import com.mercuriusxeno.goo.item.gasket.ChoralTunerItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.List;

public class GooItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Goo.MODID);

    // Attack damage and speed baselines are the netherite pieces'; the exorite material adds its own bonus.
    private static final float PICKAXE_DAMAGE = 1.0F;
    private static final float PICKAXE_SPEED = -2.8F;
    private static final float AXE_DAMAGE = 5.0F;
    private static final float AXE_SPEED = -3.0F;
    private static final float SHOVEL_DAMAGE = 1.5F;
    private static final float SHOVEL_SPEED = -3.0F;
    /** Cancels the material's attack bonus so the hoe hits as a bare hand, as netherite's does. */
    private static final float HOE_DAMAGE = -5.0F;
    private static final float HOE_SPEED = 0.0F;
    private static final float SWORD_DAMAGE = 3.0F;
    private static final float SWORD_SPEED = -2.4F;

    /**
     * The goo, the one goo item at every volume (decision one-goo-item-at-every-amount):
     * unstackable, uncapped volume, its type in the GOO_TYPE component, and
     * fire immune, so dropped goo stands in fire and lava unburnt
     * (decision goo-items-are-fire-immune-and-do-not-sink-in-water).
     */
    public static final DeferredItem<GooItem> GOO = ITEMS.registerItem("goo",
            props -> new GooItem(props.stacksTo(1).fireResistant()));

    /**
     * The one goo bucket over the generic fluid, 1000 mB, its type in the
     * GOO_TYPE component.
     */
    public static final DeferredItem<GooBucketItem> GOO_BUCKET = ITEMS.registerItem("goo_bucket",
            props -> new GooBucketItem(GooFluids.SOURCE.get(), props.craftRemainder(Items.BUCKET).stacksTo(1)));
    // --- Block items ---
    public static final DeferredItem<BlockItem> CRUCIBLE = ITEMS.registerSimpleBlockItem("crucible", GooBlocks.CRUCIBLE);
    /**
     * Stacks to 1: HUB_CANISTERS covers the whole stack, so goo routed into a
     * stack of hubs would copy onto every hub in it (decision hub-item-goo-insert).
     */
    public static final DeferredItem<HubBlockItem> HUB = ITEMS.registerItem("hub",
            props -> new HubBlockItem(GooBlocks.HUB.get(), props.stacksTo(1).useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> PLEXER = ITEMS.registerSimpleBlockItem("plexer", GooBlocks.PLEXER);
    public static final DeferredItem<BlockItem> REACTOR = ITEMS.registerSimpleBlockItem("reactor", GooBlocks.REACTOR);
    public static final DeferredItem<VatBlockItem> VAT = ITEMS.registerItem("vat",
            props -> new VatBlockItem(GooBlocks.VAT.get(), props.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> EXORITE_BARS = ITEMS.registerSimpleBlockItem("exorite_bars",
            GooBlocks.EXORITE_BARS);
    // --- Lunar matter (decision lunar-matter-is-anorthosite-basalt-regolith-and-an-iron-core) ---
    public static final DeferredItem<BlockItem> ANORTHOSITE = ITEMS.registerSimpleBlockItem("anorthosite",
            GooBlocks.ANORTHOSITE);
    public static final DeferredItem<BlockItem> REGOLITH = ITEMS.registerSimpleBlockItem("regolith",
            GooBlocks.REGOLITH);
    public static final DeferredItem<BlockItem> IRON_CORE = ITEMS.registerSimpleBlockItem("iron_core",
            GooBlocks.IRON_CORE);
    public static final DeferredItem<BlockItem> METEORIC_IRON = ITEMS.registerSimpleBlockItem("meteoric_iron",
            GooBlocks.METEORIC_IRON);
    public static final DeferredItem<BlockItem> NATIVE_IRON = ITEMS.registerSimpleBlockItem("native_iron",
            GooBlocks.NATIVE_IRON);
    public static final DeferredItem<BlockItem> ASTRAL_CRYSTAL = ITEMS.registerSimpleBlockItem("astral_crystal",
            GooBlocks.ASTRAL_CRYSTAL);
    public static final DeferredItem<BlockItem> MONOLITH_MARKER = ITEMS.registerSimpleBlockItem("monolith_marker",
            GooBlocks.MONOLITH_MARKER);
    /** The alien structure family's items, each stack named by its look (decision alien-looks-read-the-names-i-submitted). */
    public static final DeferredItem<AlienLookBlockItem> ALIEN_STONE = ITEMS.registerItem("alien_stone",
            props -> new AlienLookBlockItem(GooBlocks.ALIEN_STONE.get(), props.useBlockDescriptionPrefix()));
    /** Each Facing stack named by its material (decision alien-looks-read-the-names-i-submitted). */
    public static final DeferredItem<AlienLookBlockItem> ALIEN_FACING = ITEMS.registerItem("alien_facing",
            props -> new AlienLookBlockItem(GooBlocks.ALIEN_FACING.get(), props.useBlockDescriptionPrefix()));
    public static final DeferredItem<AlienLookBlockItem> ALIEN_PILLAR = ITEMS.registerItem("alien_pillar",
            props -> new AlienLookBlockItem(GooBlocks.ALIEN_PILLAR.get(), props.useBlockDescriptionPrefix()));
    public static final DeferredItem<AlienLookBlockItem> ALIEN_GLYPH = ITEMS.registerItem("alien_glyph",
            props -> new AlienLookBlockItem(GooBlocks.ALIEN_GLYPH.get(), props.useBlockDescriptionPrefix()));
    public static final DeferredItem<AlienLookBlockItem> ALIEN_TILE = ITEMS.registerItem("alien_tile",
            props -> new AlienLookBlockItem(GooBlocks.ALIEN_TILE.get(), props.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> ALIEN_CACHE = ITEMS.registerSimpleBlockItem("alien_cache",
            GooBlocks.ALIEN_CACHE);
    public static final DeferredItem<BlockItem> VOLATILE_CRYSTAL = ITEMS.registerSimpleBlockItem("volatile_crystal",
            GooBlocks.VOLATILE_CRYSTAL);
    public static final DeferredItem<BlockItem> WIRELESS_EMITTER = ITEMS.registerSimpleBlockItem("wireless_emitter",
            GooBlocks.WIRELESS_EMITTER);
    public static final DeferredItem<BlockItem> RESONATOR = ITEMS.registerSimpleBlockItem("resonator",
            GooBlocks.RESONATOR);
    public static final DeferredItem<BlockItem> VOID_CRYSTAL = ITEMS.registerSimpleBlockItem("void_crystal",
            GooBlocks.VOID_CRYSTAL);
    public static final DeferredItem<BlockItem> IMPACT_GLASS = ITEMS.registerSimpleBlockItem("impact_glass",
            GooBlocks.IMPACT_GLASS);
    public static final DeferredItem<BlockItem> BRECCIA = ITEMS.registerSimpleBlockItem("breccia", GooBlocks.BRECCIA);
    public static final DeferredItem<BlockItem> CRATER_ICE = ITEMS.registerSimpleBlockItem("crater_ice",
            GooBlocks.CRATER_ICE);
    // --- Alien tech (decision all-utilities-are-redesigned-as-alien-tech-blocks) ---
    public static final DeferredItem<BlockItem> METRONOME = ITEMS.registerSimpleBlockItem("metronome",
            GooBlocks.METRONOME);
    public static final DeferredItem<BlockItem> REFLECTOR = ITEMS.registerSimpleBlockItem("reflector",
            GooBlocks.REFLECTOR);
    public static final DeferredItem<BlockItem> LIGHT_BEACON = ITEMS.registerSimpleBlockItem("light_beacon",
            GooBlocks.LIGHT_BEACON);
    public static final DeferredItem<BlockItem> OCULUS = ITEMS.registerSimpleBlockItem("oculus", GooBlocks.OCULUS);
    public static final DeferredItem<BlockItem> RELAY = ITEMS.registerSimpleBlockItem("relay", GooBlocks.RELAY);
    public static final DeferredItem<BlockItem> ALIEN_ELEVATOR = ITEMS.registerSimpleBlockItem("alien_elevator",
            GooBlocks.ALIEN_ELEVATOR);
    public static final DeferredItem<BlockItem> ATTENUATOR = ITEMS.registerSimpleBlockItem("attenuator",
            GooBlocks.ATTENUATOR);
    public static final DeferredItem<BucketItem> MOLTEN_IRON_BUCKET = ITEMS.registerItem("molten_iron_bucket",
            props -> new BucketItem(GooFluids.MOLTEN_IRON_SOURCE.get(), props.craftRemainder(Items.BUCKET).stacksTo(1)));
    /**
     * Moonrock, a stone carrying lunar's gravity to whoever holds it (decision
     * lunar-stone-carries-one-sixth-gravity-while-held).
     */
    public static final DeferredItem<Item> MOONROCK = ITEMS.registerSimpleItem("moonrock");
    // --- Canister ---
    public static final DeferredItem<CanisterItem> CANISTER = ITEMS.registerItem("canister",
            props -> new CanisterItem(GooBlocks.CANISTER.get(), props.stacksTo(1).useBlockDescriptionPrefix()));
    /** The goo label, stacking to 64 by type (decision goo-label-is-paper-plus-one-mb-of-goo). */
    public static final DeferredItem<GooLabelItem> GOO_LABEL = ITEMS.registerItem("goo_label", GooLabelItem::new);
    // --- Intermediate items ---
    public static final DeferredItem<ChoralGasketItem> CHORAL_GASKET = ITEMS.registerItem("choral_gasket",
            ChoralGasketItem::new);
    public static final DeferredItem<ChoralTunerItem> CHORAL_TUNER = ITEMS.registerItem("choral_tuner",
            ChoralTunerItem::new);
    public static final DeferredItem<Item> EXORITE = ITEMS.registerSimpleItem("exorite");
    public static final DeferredItem<SmithingTemplateItem> EXORITE_UPGRADE_SMITHING_TEMPLATE = ITEMS.registerItem(
            "exorite_upgrade_smithing_template", props -> ExoriteUpgradeTemplate.create(props.rarity(Rarity.RARE)));
    // --- Exorite tools and armor (decision exorite-tool-and-armor-set) ---
    public static final DeferredItem<ExoriteGearItem> EXORITE_PICKAXE = ITEMS.registerItem("exorite_pickaxe",
            props -> new ExoriteGearItem(props.pickaxe(ExoriteMaterials.TOOL, PICKAXE_DAMAGE, PICKAXE_SPEED).fireResistant()));
    public static final DeferredItem<ExoriteGearItem> EXORITE_AXE = ITEMS.registerItem("exorite_axe",
            props -> new ExoriteGearItem(props.axe(ExoriteMaterials.TOOL, AXE_DAMAGE, AXE_SPEED).fireResistant()));
    public static final DeferredItem<ExoriteGearItem> EXORITE_SHOVEL = ITEMS.registerItem("exorite_shovel",
            props -> new ExoriteGearItem(props.shovel(ExoriteMaterials.TOOL, SHOVEL_DAMAGE, SHOVEL_SPEED).fireResistant()));
    public static final DeferredItem<ExoriteGearItem> EXORITE_HOE = ITEMS.registerItem("exorite_hoe",
            props -> new ExoriteGearItem(props.hoe(ExoriteMaterials.TOOL, HOE_DAMAGE, HOE_SPEED).fireResistant()));
    public static final DeferredItem<ExoriteGearItem> EXORITE_SWORD = ITEMS.registerItem("exorite_sword",
            props -> new ExoriteGearItem(props.sword(ExoriteMaterials.TOOL, SWORD_DAMAGE, SWORD_SPEED).fireResistant()));
    public static final DeferredItem<ExoriteGearItem> EXORITE_HELMET = registerExoriteArmor("exorite_helmet", ArmorType.HELMET);
    public static final DeferredItem<ExoriteGearItem> EXORITE_CHESTPLATE = registerExoriteArmor("exorite_chestplate",
            ArmorType.CHESTPLATE);
    public static final DeferredItem<ExoriteGearItem> EXORITE_LEGGINGS = registerExoriteArmor("exorite_leggings",
            ArmorType.LEGGINGS);
    public static final DeferredItem<ExoriteGearItem> EXORITE_BOOTS = registerExoriteArmor("exorite_boots", ArmorType.BOOTS);
    // --- Equipment (gloves: right-click throw / radial select) ---
    public static final DeferredItem<GooGloveItem> GOO_GLOVE = ITEMS.registerItem("goo_glove",
            props -> new GooGloveItem(props.stacksTo(1).attributes(GooGloveItem.attackModifiers(GloveTier.GLOVE)),
                    GloveTier.GLOVE));
    public static final DeferredItem<GooGloveItem> GOO_GAUNTLET = ITEMS.registerItem("goo_gauntlet",
            props -> new GooGloveItem(props.stacksTo(1).fireResistant()
                    .attributes(GooGloveItem.attackModifiers(GloveTier.GAUNTLET)), GloveTier.GAUNTLET));
    public static final DeferredItem<GooGloveItem> EXO_GAUNTLET = ITEMS.registerItem("exo_gauntlet",
            props -> new GooGloveItem(props.stacksTo(1).fireResistant()
                    .attributes(GooGloveItem.attackModifiers(GloveTier.EXO_GAUNTLET)), GloveTier.EXO_GAUNTLET));
    /** The sprayer, carrying one canister (decision sprayer-holds-a-canister-sideways-like-a-caulk-gun). */
    public static final DeferredItem<SprayerItem> SPRAYER = ITEMS.registerItem("sprayer",
            props -> new SprayerItem(props.stacksTo(1)
                    // spray-item-sprays-residuals-beside-the-glove: spraying slows the sprayer no more than the glove
                    .component(DataComponents.USE_EFFECTS, new UseEffects(true, false, 1.0f))));
    // --- Partially Melted Item (crucible intermediate, not in creative tab) ---
    public static final DeferredItem<PartiallyMeltedItem> PARTIALLY_MELTED_ITEM = ITEMS.registerItem(
            "partially_melted_item", props -> new PartiallyMeltedItem(props.stacksTo(1)));

    /** The nine exorite tools and armor pieces, tools first, in creative tab order. */
    public static final List<DeferredItem<? extends Item>> EXORITE_SET = List.of(
            EXORITE_PICKAXE, EXORITE_AXE, EXORITE_SHOVEL, EXORITE_HOE, EXORITE_SWORD,
            EXORITE_HELMET, EXORITE_CHESTPLATE, EXORITE_LEGGINGS, EXORITE_BOOTS);

    private static DeferredItem<ExoriteGearItem> registerExoriteArmor(String name, ArmorType type) {
        return ITEMS.registerItem(name, props -> new ExoriteGearItem(props.humanoidArmor(ExoriteArmorMaterial.MATERIAL, type).fireResistant()));
    }

}
