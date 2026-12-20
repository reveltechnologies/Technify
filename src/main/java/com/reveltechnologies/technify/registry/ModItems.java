package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.ItemBehavior;
import com.reveltechnologies.revel_lib.api.item.ItemModelSpec;
import com.reveltechnologies.revel_lib.api.item.ItemTickContext;
import com.reveltechnologies.revel_lib.api.item.ItemUseContext;
import com.reveltechnologies.revel_lib.api.item.WearableSettings;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.item.ComponentItemBehaviors;
import com.reveltechnologies.technify.item.LaserPointerItem;

public final class ModItems {
    public static final ResourceId DIAGNOSTIC_SCANNER = ResourceId.of(TechnifyMod.MOD_ID, "diagnostic_scanner");
    public static final ResourceId VISOR = ResourceId.of(TechnifyMod.MOD_ID, "visor");
    public static final ResourceId TECH_PAD = ResourceId.of(TechnifyMod.MOD_ID, "tech_pad");
    public static final ResourceId LASER_POINTER = LaserPointerItem.Variant.CYAN.itemId();
    public static final ResourceId HOLOGRAPHIC_LASER_POINTER = LaserPointerItem.Variant.HOLOGRAPHIC.itemId();
    public static final ResourceId LASER_POINTERS_TAG = ResourceId.of(TechnifyMod.MOD_ID, "laser_pointers");

    public static final ResourceId RAW_TITANIUM = ResourceId.of(TechnifyMod.MOD_ID, "raw_titanium");
    public static final ResourceId TITANIUM_INGOT = ResourceId.of(TechnifyMod.MOD_ID, "titanium_ingot");
    public static final ResourceId TITANIUM_PLATE = ResourceId.of(TechnifyMod.MOD_ID, "titanium_plate");
    public static final ResourceId MACHINE_CASING = ResourceId.of(TechnifyMod.MOD_ID, "machine_casing");
    public static final ResourceId LAPIS_DUST = ResourceId.of(TechnifyMod.MOD_ID, "lapis_dust");
    public static final ResourceId LAPIS_CORE = ResourceId.of(TechnifyMod.MOD_ID, "lapis_core");
    public static final ResourceId ENERGY_CELL = ResourceId.of(TechnifyMod.MOD_ID, "energy_cell");
    public static final ResourceId CIRCUIT_BOARD = ResourceId.of(TechnifyMod.MOD_ID, "circuit_board");
    public static final ResourceId DISPLAY_SCREEN = ResourceId.of(TechnifyMod.MOD_ID, "display_screen");
    public static final ResourceId PHOTOVOLTAIC_CELL = ResourceId.of(TechnifyMod.MOD_ID, "photovoltaic_cell");
    public static final ResourceId INDUCTION_COIL = ResourceId.of(TechnifyMod.MOD_ID, "induction_coil");
    public static final ResourceId HOLOGRAM_EMITTER = ResourceId.of(TechnifyMod.MOD_ID, "hologram_emitter");
    public static final ResourceId LASER_DIODE = ResourceId.of(TechnifyMod.MOD_ID, "laser_diode");
    public static final ResourceId ARC_WELDER = ResourceId.of(TechnifyMod.MOD_ID, "arc_welder");
    public static final ResourceId PRECISION_CUTTER = ResourceId.of(TechnifyMod.MOD_ID, "precision_cutter");
    public static final ResourceId CAPACITOR_BANK = ResourceId.of(TechnifyMod.MOD_ID, "capacitor_bank");
    public static final ResourceId COPPER_WIRE_SPOOL = ResourceId.of(TechnifyMod.MOD_ID, "copper_wire_spool");

    public static final long ENERGY_CELL_CAPACITY = 8_000L;
    public static final long ENERGY_CELL_CHARGE_RATE = 120L;
    public static final long ENERGY_CELL_CRAFT_COST = 500L;
    public static final long ENERGY_CELL_TRANSFER = 500L;

    public static final long CAPACITOR_BANK_CAPACITY = 40_000L;
    public static final long CAPACITOR_BANK_CHARGE_RATE = 400L;
    public static final long CAPACITOR_BANK_CRAFT_COST = 2_000L;
    public static final long CAPACITOR_BANK_TRANSFER = 2_500L;

    public static final long ARC_WELDER_CAPACITY = 10_000L;
    public static final long ARC_WELDER_CHARGE_RATE = 100L;
    public static final long ARC_WELDER_CRAFT_COST = 250L;

    public static final long PRECISION_CUTTER_CAPACITY = 10_000L;
    public static final long PRECISION_CUTTER_CHARGE_RATE = 100L;
    public static final long PRECISION_CUTTER_CRAFT_COST = 200L;
    public static final long DIAGNOSTIC_SCANNER_CAPACITY = 10_000L;
    public static final long DIAGNOSTIC_SCANNER_CHARGE_RATE = 100L;
    public static final long VISOR_CAPACITY = 20_000L;
    public static final long VISOR_CHARGE_RATE = 150L;
    public static final long TECH_PAD_CAPACITY = 15_000L;
    public static final long TECH_PAD_CHARGE_RATE = 120L;

    private ModItems() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerItem(
                DIAGNOSTIC_SCANNER,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .resource(ItemBattery.resourceSpec(DIAGNOSTIC_SCANNER_CAPACITY, 0L))
                        .model(ItemModelSpec.unifiedHandheld(DIAGNOSTIC_SCANNER)
                                .withPredicateTexture(ItemModelSpec.PREDICATE_EMPTY, ResourceId.of(TechnifyMod.MOD_ID, "items/diagnostic_scanner_off")))
                        .addTooltipKey("tooltip.technify.diagnostic_scanner")
                        .tooltipProvider(ItemBattery.TOOLTIP_PROVIDER)
                        .behavior(new ItemBehavior() {
                            @Override
                            public void onInventoryTick(ItemTickContext context) {
                                if (!context.isClientSide() && context.isHeldInMainOrOffHand()) {
                                    ItemBattery.consume(context.stack(), 1L).ifPresent(context::setStack);
                                }
                            }
                        })
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(DIAGNOSTIC_SCANNER, DIAGNOSTIC_SCANNER_CAPACITY, DIAGNOSTIC_SCANNER_CHARGE_RATE);

        RegistryService.INSTANCE.registerItem(
                VISOR,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .resource(ItemBattery.resourceSpec(VISOR_CAPACITY, 0L))
                        .wearable(WearableSettings.head(ResourceId.of(TechnifyMod.MOD_ID, "items/visor_armor"))
                                .stateTexture("empty", ResourceId.of(TechnifyMod.MOD_ID, "items/visor_armor_off"))
                                .defense(0)
                                .emissive(true)
                                .animated(8, 4)
                                .accessorySlot("head")
                                .build())
                        .model(ItemModelSpec.unifiedGenerated(VISOR)
                                .withPredicateTexture(ItemModelSpec.PREDICATE_EMPTY, ResourceId.of(TechnifyMod.MOD_ID, "items/visor_off")))
                        .addTooltipKey("tooltip.technify.visor")
                        .tooltipProvider(ItemBattery.TOOLTIP_PROVIDER)
                        .behavior(new ItemBehavior() {
                            @Override
                            public void onInventoryTick(ItemTickContext context) {
                                if (!context.isClientSide() && context.isHeldInMainOrOffHand()) {
                                    ItemBattery.consume(context.stack(), 1L).ifPresent(context::setStack);
                                }
                            }
                        })
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(VISOR, VISOR_CAPACITY, VISOR_CHARGE_RATE);

        RegistryService.INSTANCE.registerItem(
                TECH_PAD,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .resource(ItemBattery.resourceSpec(TECH_PAD_CAPACITY, 0L))
                        .model(ItemModelSpec.unifiedGenerated(TECH_PAD)
                                .withPredicateTexture(ItemModelSpec.PREDICATE_EMPTY, ResourceId.of(TechnifyMod.MOD_ID, "items/tech_pad_off")))
                        .addTooltipKey("tooltip.technify.tech_pad")
                        .tooltipProvider(ItemBattery.TOOLTIP_PROVIDER)
                        .behavior(new ItemBehavior() {
                            @Override
                            public InteractionResult onUseOnBlock(ItemUseContext context) {
                                return BlockVariants.tryOpenTechPad(context);
                            }
                        })
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(TECH_PAD, TECH_PAD_CAPACITY, TECH_PAD_CHARGE_RATE);

        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            ResourceId id = variant.itemId();
            RegistryService.INSTANCE.registerItem(id, LaserPointerItem.createSettings(variant));
            ItemBattery.register(id, LaserPointerItem.CAPACITY, LaserPointerItem.CHARGE_RATE);
        }

        registerComponent(RAW_TITANIUM);
        registerComponent(TITANIUM_INGOT);
        registerComponent(TITANIUM_PLATE);
        registerComponent(MACHINE_CASING);
        registerComponent(LAPIS_DUST, ComponentItemBehaviors.consumableEnergyKick(50L));
        registerComponent(LAPIS_CORE, ComponentItemBehaviors.consumableEnergyKick(100L));
        registerPoweredComponent(
                ENERGY_CELL,
                ENERGY_CELL_CAPACITY,
                ENERGY_CELL_CHARGE_RATE,
                ENERGY_CELL_CRAFT_COST,
                false,
                ComponentItemBehaviors.portableBattery(ENERGY_CELL_TRANSFER)
        );
        registerPoweredComponent(
                CAPACITOR_BANK,
                CAPACITOR_BANK_CAPACITY,
                CAPACITOR_BANK_CHARGE_RATE,
                CAPACITOR_BANK_CRAFT_COST,
                false,
                ComponentItemBehaviors.portableBattery(CAPACITOR_BANK_TRANSFER)
        );
        registerPoweredComponent(
                ARC_WELDER,
                ARC_WELDER_CAPACITY,
                ARC_WELDER_CHARGE_RATE,
                ARC_WELDER_CRAFT_COST,
                true,
                ItemBehavior.NONE
        );
        registerPoweredComponent(
                PRECISION_CUTTER,
                PRECISION_CUTTER_CAPACITY,
                PRECISION_CUTTER_CHARGE_RATE,
                PRECISION_CUTTER_CRAFT_COST,
                true,
                ItemBehavior.NONE
        );
        registerComponent(CIRCUIT_BOARD);
        registerComponent(DISPLAY_SCREEN);
        registerComponent(PHOTOVOLTAIC_CELL);
        registerComponent(INDUCTION_COIL);
        registerComponent(COPPER_WIRE_SPOOL);
        registerComponent(HOLOGRAM_EMITTER);
        registerComponent(LASER_DIODE);
    }

    private static void registerComponent(ResourceId id) {
        registerComponent(id, ItemBehavior.NONE);
    }

    private static void registerComponent(ResourceId id, ItemBehavior behavior) {
        RegistryService.INSTANCE.registerItem(
                id,
                ItemSettings.builder()
                        .maxStackSize(64)
                        .flatIcon(id)
                        .addTooltipKey("tooltip.technify." + id.path())
                        .behavior(behavior)
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
    }

    private static void registerPoweredComponent(
            ResourceId id,
            long capacity,
            long chargeRate,
            long craftEnergyCost,
            boolean handheld,
            ItemBehavior behavior
    ) {
        ItemModelSpec model = handheld
                ? ItemModelSpec.unifiedHandheld(id)
                : ItemModelSpec.unifiedGenerated(id);
        model = model.withPredicateTexture(ItemModelSpec.PREDICATE_EMPTY, ResourceId.of(TechnifyMod.MOD_ID, "items/" + id.path() + "_off"));
        RegistryService.INSTANCE.registerItem(
                id,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .resource(ItemBattery.resourceSpec(capacity, craftEnergyCost))
                        .model(model)
                        .addTooltipKey("tooltip.technify." + id.path())
                        .tooltipProvider(ItemBattery.TOOLTIP_PROVIDER)
                        .behavior(behavior)
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(id, capacity, chargeRate);
    }
}
