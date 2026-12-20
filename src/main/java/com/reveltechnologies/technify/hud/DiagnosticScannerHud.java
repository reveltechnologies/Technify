package com.reveltechnologies.technify.hud;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.hud.HudOverlayProvider;
import com.reveltechnologies.revel_lib.api.hud.HudOverlaySpec;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.block.ChargerBlockEntity;
import com.reveltechnologies.technify.block.ElectricFurnaceBlock;
import com.reveltechnologies.technify.block.ElectricFurnaceBlockEntity;
import com.reveltechnologies.technify.block.EnergyCogBlockEntity;
import com.reveltechnologies.technify.block.EnergyCrossoverBlockEntity;
import com.reveltechnologies.technify.block.EnergyCubeBlockEntity;
import com.reveltechnologies.technify.block.KineticCogBlockEntity;
import com.reveltechnologies.technify.block.TeslaCoilBlockEntity;
import com.reveltechnologies.technify.block.ThermalGeneratorBlockEntity;
import com.reveltechnologies.technify.block.EnergyLampBlockEntity;
import com.reveltechnologies.technify.block.EnergyRouterBlockEntity;
import com.reveltechnologies.technify.block.EnergySwitchBlock;
import com.reveltechnologies.technify.block.EnergySwitchBlockEntity;
import com.reveltechnologies.technify.block.FuelGeneratorBlockEntity;
import com.reveltechnologies.technify.block.HologramArmorStandBlockEntity;
import com.reveltechnologies.technify.block.LapisWireBlock;
import com.reveltechnologies.technify.block.LapisWireBlockEntity;
import com.reveltechnologies.technify.block.LightningCollectorBlockEntity;
import com.reveltechnologies.technify.block.MonitorBlockEntity;
import com.reveltechnologies.technify.block.SolarPanelBlockEntity;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModItems;
import com.reveltechnologies.technify.registry.ModSounds;

import java.util.Optional;
import java.util.Set;

/**
 * Provides the minimal HUD diagnostic overlay, through-wall connected cable wireframes,
 * and subtle scanning/warning audio cues while the Diagnostic Scanner is held in either hand.
 */
public final class DiagnosticScannerHud implements HudOverlayProvider {
    public static final ResourceId ID = ResourceId.of(TechnifyMod.MOD_ID, "diagnostic_scanner");
    private static final int MAX_HIGHLIGHT_NODES = 256;

    public static void register() {
        RegistryService.INSTANCE.registerHudOverlay(ID, new DiagnosticScannerHud());
    }

    @Override
    public Optional<HudOverlaySpec> evaluate(
            WorldAccess world,
            BlockPos lookedPos,
            Direction lookedFace,
            ItemStackData mainHand,
            ItemStackData offHand,
            ItemStackData headItem
    ) {
        ItemStackData deviceStack = null;
        String deviceName = null;
        String batteryLabel = null;

        if (mainHand != null && ModItems.DIAGNOSTIC_SCANNER.equals(mainHand.itemId())) {
            deviceStack = mainHand;
            deviceName = "Diagnostic Scanner";
            batteryLabel = "Scanner Battery: ";
        } else if (offHand != null && ModItems.DIAGNOSTIC_SCANNER.equals(offHand.itemId())) {
            deviceStack = offHand;
            deviceName = "Diagnostic Scanner";
            batteryLabel = "Scanner Battery: ";
        } else if (headItem != null && ModItems.VISOR.equals(headItem.itemId())) {
            deviceStack = headItem;
            deviceName = "Visor";
            batteryLabel = "Visor Battery: ";
        }
        if (deviceStack == null) {
            return Optional.empty();
        }

        if (ItemBattery.getEnergy(deviceStack) <= 0L) {
            return Optional.of(HudOverlaySpec.builder(deviceName)
                    .accentColor(0xFF5555)
                    .addBar("Battery", 0.0f, 0xFF4444)
                    .addLine("Battery Empty - Place on Charger", 0xFF5555)
                    .hasWarning(true)
                    .lockAlertSound(ModSounds.SCANNER_ALERT, 0.35f, 1.85f)
                    .build());
        }

        Optional<HudOverlaySpec> baseOpt = evaluate(
                world,
                lookedPos,
                lookedFace,
                ModItems.DIAGNOSTIC_SCANNER,
                ResourceId.minecraft("air")
        );
        if (baseOpt.isEmpty()) {
            return Optional.empty();
        }

        HudOverlaySpec base = baseOpt.get();
        int pct = ItemBattery.getFillPercent(deviceStack);
        int pctColor = pct < 20 ? 0xFF6B35 : 0xA8C0E0;

        HudOverlaySpec.Builder withBattery = HudOverlaySpec.builder(base.title())
                .accentColor(base.accentColorRgb())
                .hasWarning(base.hasWarning());
        base.bars().forEach(b -> withBattery.addBar(b.label(), b.ratio(), b.fillColorRgb()));
        base.lines().forEach(l -> withBattery.addLine(l.text(), l.colorRgb()));
        withBattery.addLine(batteryLabel + pct + "%", pctColor);
        base.highlights().forEach(h -> withBattery.addHighlight(h.pos(), h.colorRgb(), h.alpha(), h.throughWalls()));
        if (base.ambientSoundId() != null) {
            withBattery.ambientSound(base.ambientSoundId(), base.ambientVolume(), base.ambientPitch());
        }
        if (base.lockAlertSoundId() != null) {
            withBattery.lockAlertSound(base.lockAlertSoundId(), base.alertVolume(), base.alertPitch());
        }
        return Optional.of(withBattery.build());
    }

    @Override
    public Optional<HudOverlaySpec> evaluate(
            WorldAccess world,
            BlockPos lookedPos,
            Direction lookedFace,
            ItemStackData mainHand,
            ItemStackData offHand
    ) {
        return evaluate(world, lookedPos, lookedFace, mainHand, offHand, ItemStackData.EMPTY);
    }

    @Override
    public Optional<HudOverlaySpec> evaluate(
            WorldAccess world,
            BlockPos lookedPos,
            Direction lookedFace,
            ResourceId mainHandItem,
            ResourceId offHandItem
    ) {
        boolean holdingScanner = ModItems.DIAGNOSTIC_SCANNER.equals(mainHandItem)
                || ModItems.DIAGNOSTIC_SCANNER.equals(offHandItem);
        if (!holdingScanner) {
            return Optional.empty();
        }
        if (ModBlocks.COLLECTOR_ROD.equals(world.getBlockId(lookedPos))) {
            BlockPos below = lookedPos.relative(Direction.DOWN);
            if (ModBlocks.LIGHTNING_COLLECTOR.equals(world.getBlockId(below))) {
                lookedPos = below;
            }
        }
        if (!EnergyNetwork.isSystemNode(world, lookedPos)) {
            return Optional.empty();
        }

        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(lookedPos);
        BlockEntityInstance be = beOpt.orElse(null);

        boolean complexMachine = false;
        boolean warning = false;
        HudOverlaySpec.Builder builder;

        if (be instanceof ElectricFurnaceBlockEntity furnace) {
            complexMachine = true;
            ElectricFurnaceBlock.FurnaceStatus status = furnace.getStatus();
            warning = (status == ElectricFurnaceBlock.FurnaceStatus.LOW_POWER);

            float energyRatio = furnace.getFillRatio();
            float cookRatio = furnace.getCookTimeTotal() > 0
                    ? Math.min(1.0f, (float) furnace.getCookProgress() / (float) furnace.getCookTimeTotal())
                    : 0.0f;
            int barColor = warning ? 0xFF6B35 : 0x38C6FF;

            builder = HudOverlaySpec.builder("Electric Furnace")
                    .accentColor(warning ? 0xFF6B35 : 0x66E0FF)
                    .addBar("Energy", energyRatio, barColor)
                    .addBar("Smelt", cookRatio, 0x66F0FF)
                    .addLine("Buffer: " + formatEnergy(furnace.getEnergy()) + " / " + formatEnergy(furnace.getCapacity()) + " E", 0xD8E6FF)
                    .addLine("Status: " + status.name().replace('_', ' '), warning ? 0xFF6B35 : (status == ElectricFurnaceBlock.FurnaceStatus.WORKING ? 0x55FF88 : 0x66E0FF))
                    .addLine("Usage: -" + furnace.getUsagePerTick(world, lookedPos) + " E/t", 0xFF9955);
        } else if (be instanceof FuelGeneratorBlockEntity gen) {
            complexMachine = true;
            boolean burning = gen.isBurning();
            warning = (!burning && gen.getEnergy() < gen.getCapacity());
            float burnRatio = gen.getBurnTotal() > 0 && burning
                    ? Math.min(1.0f, (float) gen.getBurnRemaining() / (float) gen.getBurnTotal())
                    : 0.0f;

            builder = HudOverlaySpec.builder("Fuel Generator")
                    .accentColor(burning ? 0xFFAA33 : 0x8A93A3)
                    .addBar("Buffer", gen.getFillRatio(), burning ? 0x38C6FF : 0x4A5A70)
                    .addBar("Fuel", burnRatio, 0xFFAA33)
                    .addLine("Energy: " + formatEnergy(gen.getEnergy()) + " / " + formatEnergy(gen.getCapacity()) + " E", 0xD8E6FF)
                    .addLine("Output: +" + gen.getGenerationPerTick(world, lookedPos) + " E/t  State: " + (burning ? "BURNING" : "IDLE"), burning ? 0xFFAA33 : 0x8A93A3);
        } else if (be instanceof ThermalGeneratorBlockEntity thermal) {
            complexMachine = true;
            boolean active = thermal.isActive();
            warning = !active;

            builder = HudOverlaySpec.builder("Thermal Generator")
                    .accentColor(active ? 0xFF6B24 : 0x8A93A3)
                    .addBar("Buffer", thermal.getFillRatio(), active ? 0x38C6FF : 0x4A5A70)
                    .addLine("Energy: " + formatEnergy(thermal.getEnergy()) + " / " + formatEnergy(thermal.getCapacity()) + " E", 0xD8E6FF)
                    .addLine("Output: +" + thermal.getGenerationPerTick(world, lookedPos) + " E/t  Sources: " + thermal.getHeatSourceCount(), active ? 0xFF8833 : 0x8A93A3);
        } else if (be instanceof EnergyCubeBlockEntity cube) {
            int pct = Math.round(cube.getFillRatio() * 100.0f);
            warning = cube.getEnergy() == 0L;

            builder = HudOverlaySpec.builder("Energy Cube")
                    .accentColor(warning ? 0x8A93A3 : 0x66E0FF)
                    .addBar("Stored", cube.getFillRatio(), warning ? 0x4A5A70 : 0x38C6FF)
                    .addLine("Energy: " + formatEnergy(cube.getEnergy()) + " / " + formatEnergy(cube.getCapacity()) + " E (" + pct + "%)", 0xD8E6FF)
                    .addLine("Comparator: " + cube.getComparatorOutput() + " / 15", 0xA8C0E0);
        } else if (be instanceof SolarPanelBlockEntity panel) {
            complexMachine = true;
            boolean sunny = SolarPanelBlockEntity.isSunny(world, lookedPos);
            warning = world.isDay() && !sunny;
            long gen = panel.getGenerationPerTick(world, lookedPos);
            String skyState = sunny ? "Clear Sky (Generating)" : (world.isDay() ? "Blocked / Weather" : "Night (Closed)");

            builder = HudOverlaySpec.builder("Solar Panel")
                    .accentColor(warning ? 0xFFAA33 : 0x55FF88)
                    .addBar("Buffer", panel.getFillRatio(), sunny ? 0x38C6FF : 0x4A5A70)
                    .addLine("Energy: " + formatEnergy(panel.getEnergy()) + " / " + formatEnergy(panel.getCapacity()) + " E", 0xD8E6FF)
                    .addLine("Output: +" + gen + " E/t", gen > 0L ? 0x55FF88 : 0x8A93A3)
                    .addLine("Sky: " + skyState, warning ? 0xFFAA33 : (sunny ? 0x66E0FF : 0x8A93A3));
        } else if (be instanceof LightningCollectorBlockEntity collector) {
            complexMachine = true;
            boolean hasRod = LightningCollectorBlockEntity.hasRod(world, lookedPos);
            boolean canSeeSky = world.canSeeSky(lookedPos.relative(Direction.UP));
            boolean thundering = world.isThundering();
            warning = (!hasRod || !canSeeSky);

            int pct = Math.round(collector.getFillRatio() * 100.0f);
            int barColor = collector.getEnergy() > 0L ? 0x44DDFF : 0x4A5A70;
            String rodStatus;
            int rodStatusColor;
            if (!hasRod) {
                rodStatus = "Rod: Missing (Place Copper Rod)";
                rodStatusColor = 0xFF6B35;
            } else if (!canSeeSky) {
                rodStatus = "Rod: Sky Blocked";
                rodStatusColor = 0xFFAA33;
            } else if (thundering) {
                rodStatus = "Rod: Active (Attracting Lightning)";
                rodStatusColor = 0x55FF88;
            } else {
                rodStatus = "Rod: Armed (Waiting for Storm)";
                rodStatusColor = 0x66E0FF;
            }

            builder = HudOverlaySpec.builder("Lightning Collector")
                    .accentColor(warning ? 0xFF6B35 : (collector.getEnergy() > 0L ? 0x44DDFF : 0x66E0FF))
                    .addBar("Charge", collector.getFillRatio(), barColor)
                    .addLine("Stored: " + formatEnergy(collector.getEnergy()) + " / " + formatEnergy(collector.getCapacity()) + " E (" + pct + "%)", 0xD8E6FF)
                    .addLine("Output: +" + collector.getLastOutputPerTick() + " E/t  Decay: -" + LightningCollectorBlockEntity.PASSIVE_DECAY_PER_TICK + " E/t", collector.getEnergy() > 0L ? 0x66E0FF : 0x8A93A3)
                    .addLine(rodStatus, rodStatusColor);
        } else if (be instanceof EnergySwitchBlockEntity energySwitch) {
            complexMachine = true;
            boolean locked = energySwitch.isLocked();
            warning = locked;
            float ratio = EnergySwitchBlockEntity.CAPACITY > 0L
                    ? Math.min(1.0f, (float) energySwitch.getStoredEnergy() / (float) EnergySwitchBlockEntity.CAPACITY)
                    : 0.0f;

            builder = HudOverlaySpec.builder("Energy Switch")
                    .accentColor(locked ? 0xFF3B3B : 0x66E0FF)
                    .addBar("Buffer", ratio, locked ? 0xFF3B3B : 0x38C6FF)
                    .addLine("State: " + (locked ? "LOCKED (Redstone)" : "OPEN (Back -> Front)"), locked ? 0xFF5555 : 0x55FF88)
                    .addLine("Sides: L=" + (energySwitch.isLeftPowered() ? "ON" : "OFF") + "  R=" + (energySwitch.isRightPowered() ? "ON" : "OFF"), 0xD8E6FF)
                    .addLine("Facing: " + energySwitch.getFacing().name(), 0xA8C0E0);
        } else if (be instanceof EnergyRouterBlockEntity router) {
            complexMachine = true;
            boolean deadEnd = router.isDeadEnd();
            warning = deadEnd;
            float ratio = EnergyRouterBlockEntity.CAPACITY > 0L
                    ? Math.min(1.0f, (float) router.getStoredEnergy() / (float) EnergyRouterBlockEntity.CAPACITY)
                    : 0.0f;

            builder = HudOverlaySpec.builder("Energy Router")
                    .accentColor(deadEnd ? 0xFF6B35 : 0x66E0FF)
                    .addBar("Buffer", ratio, deadEnd ? 0xFF6B35 : 0x38C6FF)
                    .addLine("Outputs: " + router.getOutputSummary(), deadEnd ? 0xFF6B35 : 0x55FF88)
                    .addLine("Facing: " + router.getFacing().name() + "  (Back: IN)", 0xA8C0E0);
        } else if (be instanceof EnergyCrossoverBlockEntity crossover) {
            complexMachine = true;
            int rs = crossover.getRedstonePower();
            float ratio = EnergyCrossoverBlockEntity.CAPACITY > 0L
                    ? Math.min(1.0f, (float) crossover.getStoredEnergy() / (float) EnergyCrossoverBlockEntity.CAPACITY)
                    : 0.0f;

            builder = HudOverlaySpec.builder("Energy Crossover")
                    .accentColor(rs > 0 ? 0xFF4444 : 0x66E0FF)
                    .addBar("Lapis", ratio, 0x38C6FF)
                    .addLine("Lapis Axis: Front <-> Back", 0x66E0FF)
                    .addLine("Redstone: " + rs + "/15 (" + crossover.getFlow().name().replace('_', ' ') + ")", rs > 0 ? 0xFF5555 : 0xA8C0E0);
        } else if (be instanceof EnergyLampBlockEntity lamp) {
            boolean lit = lamp.isLit();
            warning = !lit;

            builder = HudOverlaySpec.builder("Energy Lamp")
                    .accentColor(lit ? 0x66F0FF : 0x8A93A3)
                    .addBar("Buffer", lamp.getFillRatio(), lit ? 0x66F0FF : 0x4A5A70)
                    .addLine("State: " + (lit ? "LIT (-" + EnergyLampBlockEntity.ENERGY_PER_TICK + " E/t)" : "OFF"), lit ? 0x66F0FF : 0xFF9955)
                    .addLine("Energy: " + formatEnergy(lamp.getEnergy()) + " / " + formatEnergy(lamp.getCapacity()) + " E", 0xD8E6FF);
        } else if (be instanceof TeslaCoilBlockEntity coil) {
            complexMachine = true;
            int level = coil.getPowerLevel();
            warning = level == 0;

            builder = HudOverlaySpec.builder("Tesla Coil")
                    .accentColor(warning ? 0x8A93A3 : 0x5CE8FF)
                    .addBar("Charge", coil.getFillRatio(), warning ? 0x4A5A70 : 0x4CE4FF)
                    .addLine("Energy: " + formatEnergy(coil.getEnergy()) + " / " + formatEnergy(coil.getCapacity()) + " E", 0xD8E6FF)
                    .addLine("Range: " + coil.getRangeLabel() + " (Tier " + level + "/5)", warning ? 0x8A93A3 : 0x66F0FF)
                    .addLine("Zap Damage: " + coil.getCurrentDamage() + " HP (Chains 1x1)", warning ? 0x8A93A3 : 0x55FF88);
        } else if (be instanceof EnergyCogBlockEntity cog) {
            complexMachine = true;
            boolean spinning = cog.isActive();
            warning = !spinning;

            builder = HudOverlaySpec.builder("Energy Cog")
                    .accentColor(spinning ? 0x66E0FF : 0x8A93A3)
                    .addBar("Buffer", cog.getFillRatio(), spinning ? 0x38C6FF : 0x4A5A70)
                    .addLine("Output: " + (int) cog.getStressCapacity() + " SU @ " + (int) cog.getGeneratedRpm() + " RPM", spinning ? 0x55FF88 : 0x8A93A3)
                    .addLine("Usage: -" + cog.getUsagePerTick(world, lookedPos) + " E/t  State: " + (spinning ? "SPINNING" : "OFFLINE"), spinning ? 0x66E0FF : 0xFF9955);
        } else if (be instanceof KineticCogBlockEntity kcog) {
            complexMachine = true;
            boolean generating = kcog.isActive();
            warning = !generating;

            builder = HudOverlaySpec.builder("Kinetic Cog")
                    .accentColor(generating ? 0xFFAA33 : 0x8A93A3)
                    .addBar("Buffer", kcog.getFillRatio(), generating ? 0xFFAA33 : 0x4A5A70)
                    .addLine("Input: " + Math.round(Math.abs(kcog.getInputRpm()) * KineticCogBlockEntity.STRESS_IMPACT_PER_RPM) + " SU @ " + Math.round(kcog.getInputRpm()) + " RPM", generating ? 0xFFCC66 : 0x8A93A3)
                    .addLine("Output: +" + kcog.getGenerationPerTick(world, lookedPos) + " E/t  State: " + (generating ? "GENERATING" : "IDLE"), generating ? 0x55FF88 : 0xFF9955);
        } else if (be instanceof HologramArmorStandBlockEntity stand) {
            boolean active = stand.isHologramActive();
            int equipped = stand.getEquippedCount();
            warning = !active;

            String armorLine;
            int armorColor;
            if (active) {
                armorLine = "Armor: " + equipped + " / 4 slots equipped";
                armorColor = equipped > 0 ? 0x66F0FF : 0xA8C0E0;
            } else if (equipped > 0) {
                armorLine = "Armor: " + equipped + " stored (Hidden - Restore Power)";
                armorColor = 0xFF6B35;
            } else {
                armorLine = "Armor: Empty";
                armorColor = 0x8A93A3;
            }

            builder = HudOverlaySpec.builder("Hologram Armor Stand")
                    .accentColor(active ? 0x66EEFF : 0xFF5555)
                    .addBar("Buffer", stand.getFillRatio(), active ? 0x66EEFF : 0x4A5A70)
                    .addLine("State: " + (active ? "ACTIVE (-" + HologramArmorStandBlockEntity.ENERGY_PER_TICK + " E/t)" : "OFFLINE (No Energy)"), active ? 0x55FF88 : 0xFF5555)
                    .addLine(armorLine, armorColor);
        } else if (be instanceof ChargerBlockEntity charger) {
            complexMachine = true;
            ItemStackData stored = charger.getStoredItem();
            boolean hasItem = !stored.isEmpty();
            boolean hasPower = charger.getEnergy() > 0L;
            boolean needsCharge = hasItem && ItemBattery.isRechargeable(stored) && ItemBattery.getFillRatio(stored) < 1.0f;
            warning = (!hasPower && needsCharge);

            builder = HudOverlaySpec.builder("Energy Charger")
                    .accentColor(warning ? 0xFF6B35 : (charger.isActivelyCharging() ? 0x44FF88 : 0x66E0FF))
                    .addBar("Buffer", charger.getFillRatio(), hasPower ? 0x38C6FF : 0x4A5A70)
                    .addLine("Buffer: " + formatEnergy(charger.getEnergy()) + " / " + formatEnergy(charger.getCapacity()) + " E", 0xD8E6FF);
            if (hasItem) {
                int itemPct = ItemBattery.getFillPercent(stored);
                int itemColor = itemPct < 30 ? 0xFF4444 : (itemPct <= 80 ? 0x38C6FF : 0x44FF88);
                builder.addBar("Item", ItemBattery.getFillRatio(stored), itemColor)
                        .addLine("Docked: " + stored.itemId().path() + " (" + itemPct + "%)", itemColor)
                        .addLine(charger.isActivelyCharging()
                                ? "Charging: -" + charger.getLastChargeRate() + " E/t"
                                : (warning ? "No Energy!" : "Charged / Idle"),
                                charger.isActivelyCharging() ? 0x44FF88 : (warning ? 0xFF6B35 : 0xA8C0E0));
            } else {
                builder.addLine("Docked: Empty", 0x8A93A3);
            }
        } else if (be instanceof MonitorBlockEntity) {
            complexMachine = true;
            EnergyNetwork.SystemSnapshot snap = EnergyNetwork.inspectSystem(world, lookedPos);
            warning = (snap.totalEnergy() == 0L && snap.generationPerTick() == 0L);
            long net = snap.netPerTick();
            String netPrefix = net > 0L ? "+" : "";

            builder = HudOverlaySpec.builder("System Monitor")
                    .accentColor(warning ? 0xFF5555 : 0x66E0FF)
                    .addBar("System", snap.fillRatio(), LapisWireBlock.colorForEnergyLevel(Math.max(1, snap.visualLevel())))
                    .addLine("Energy: " + formatEnergy(snap.totalEnergy()) + " / " + formatEnergy(snap.totalCapacity()) + " E (" + snap.fillPercent() + "%)", 0xD8E6FF)
                    .addLine("Gen: +" + formatEnergy(snap.generationPerTick()) + "  Use: -" + formatEnergy(snap.usagePerTick()) + " E/t", 0xA8C0E0)
                    .addLine("Net: " + netPrefix + formatEnergy(net) + " E/t  Nodes: " + snap.totalNodes(), net >= 0L ? 0x55FF88 : 0xFF5555);
        } else {
            EnergyNetwork.SystemSnapshot snap = EnergyNetwork.inspectSystem(world, lookedPos);
            complexMachine = (snap.totalNodes() > 1);
            warning = (snap.netPerTick() < 0L);
            String title = (be instanceof LapisWireBlockEntity) ? "Lapis Wire" : "Energy Node";
            long net = snap.netPerTick();
            String netPrefix = net > 0L ? "+" : "";

            builder = HudOverlaySpec.builder(title)
                    .accentColor(warning ? 0xFF6B35 : LapisWireBlock.colorForEnergyLevel(Math.max(1, snap.visualLevel())))
                    .addBar("System", snap.fillRatio(), LapisWireBlock.colorForEnergyLevel(Math.max(1, snap.visualLevel())))
                    .addLine("Energy: " + formatEnergy(snap.totalEnergy()) + " / " + formatEnergy(snap.totalCapacity()) + " E", 0xD8E6FF)
                    .addLine("Net Flow: " + netPrefix + formatEnergy(net) + " E/t", net >= 0L ? 0x55FF88 : 0xFF5555)
                    .addLine("Connected: " + snap.totalNodes() + " nodes (" + snap.wireCount() + " wires)", 0xA8C0E0);

            if (be instanceof EnergyStorage local && !(be instanceof LapisWireBlockEntity)) {
                builder.addBar("Local", local.getFillRatio(), 0x38C6FF);
            }
        }

        Set<BlockPos> connected = EnergyNetwork.findSystemBlocks(world, lookedPos, MAX_HIGHLIGHT_NODES);
        for (BlockPos nodePos : connected) {
            int color = wireframeColorFor(world, nodePos);
            float alpha = nodePos.equals(lookedPos) ? 0.9f : 0.45f;
            builder.addHighlight(nodePos, color, alpha, true);
        }

        if (complexMachine) {
            builder.ambientSound(ModSounds.SCANNER_HUM, 0.12f, 1.65f);
        }
        if (warning) {
            builder.hasWarning(true)
                    .lockAlertSound(ModSounds.SCANNER_ALERT, 0.35f, 1.85f);
        }

        return Optional.of(builder.build());
    }

    private static int wireframeColorFor(WorldAccess world, BlockPos pos) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        if (beOpt.isEmpty()) {
            return 0x3B82F6;
        }
        BlockEntityInstance be = beOpt.get();
        if (be instanceof LapisWireBlockEntity wire) {
            return LapisWireBlock.colorForEnergyLevel(Math.max(1, wire.getVisualLevel()));
        }
        if (be instanceof SolarPanelBlockEntity) {
            return 0x55FF88;
        }
        if (be instanceof LightningCollectorBlockEntity collector) {
            return collector.getEnergy() > 0L ? 0x44DDFF : 0x6B7A90;
        }
        if (be instanceof EnergySwitchBlockEntity energySwitch) {
            return energySwitch.isLocked() ? 0xFF3B3B : 0x66E0FF;
        }
        if (be instanceof EnergyRouterBlockEntity router) {
            return router.isDeadEnd() ? 0xFF6B35 : 0x66E0FF;
        }
        if (be instanceof ChargerBlockEntity charger) {
            return charger.isActivelyCharging() ? 0x44FF88 : (charger.getEnergy() > 0L ? 0x38C6FF : 0x64748B);
        }
        if (be instanceof MonitorBlockEntity) {
            return 0x66C8FF;
        }
        if (be instanceof ElectricFurnaceBlockEntity furnace) {
            return furnace.getStatus() == ElectricFurnaceBlock.FurnaceStatus.LOW_POWER ? 0xFF6B35 : 0xFFAA44;
        }
        if (be instanceof FuelGeneratorBlockEntity gen) {
            return gen.isBurning() ? 0xFF9933 : 0x64748B;
        }
        if (be instanceof EnergyLampBlockEntity lamp) {
            return lamp.isLit() ? 0x66F0FF : 0x64748B;
        }
        if (be instanceof EnergyCogBlockEntity cog) {
            return cog.isActive() ? 0x66E0FF : 0x64748B;
        }
        if (be instanceof HologramArmorStandBlockEntity stand) {
            return stand.isHologramActive() ? 0x66EEFF : 0x64748B;
        }
        if (be instanceof EnergyStorage storage) {
            if (storage.canExtract() && !storage.canInsert()) {
                return 0x55FF88;
            }
            if (storage.canInsert() && !storage.canExtract()) {
                return 0xFF9955;
            }
        }
        return 0x38C6FF;
    }

    private static String formatEnergy(long value) {
        long abs = Math.abs(value);
        if (abs >= 1_000_000L) {
            return String.format("%.2fM", value / 1_000_000.0);
        }
        if (abs >= 10_000L) {
            return String.format("%.1fk", value / 1_000.0);
        }
        return Long.toString(value);
    }
}
