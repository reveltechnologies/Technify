package com.reveltechnologies.technify.hud;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.hud.HudOverlayProvider;
import com.reveltechnologies.revel_lib.api.hud.HudOverlaySpec;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
import com.reveltechnologies.technify.block.ElectricFurnaceBlock;
import com.reveltechnologies.technify.block.ElectricFurnaceBlockEntity;
import com.reveltechnologies.technify.block.EnergyLampBlockEntity;
import com.reveltechnologies.technify.block.EnergySwitchBlock;
import com.reveltechnologies.technify.block.EnergySwitchBlockEntity;
import com.reveltechnologies.technify.block.LapisWireBlock;
import com.reveltechnologies.technify.block.LapisWireBlockEntity;
import com.reveltechnologies.technify.block.MonitorBlockEntity;
import com.reveltechnologies.technify.block.SolarPanelBlockEntity;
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
            ResourceId mainHandItem,
            ResourceId offHandItem
    ) {
        boolean holdingScanner = ModItems.DIAGNOSTIC_SCANNER.equals(mainHandItem)
                || ModItems.DIAGNOSTIC_SCANNER.equals(offHandItem);
        if (!holdingScanner) {
            return Optional.empty();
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
        } else if (be instanceof EnergyLampBlockEntity lamp) {
            boolean lit = lamp.isLit();
            warning = !lit;

            builder = HudOverlaySpec.builder("Energy Lamp")
                    .accentColor(lit ? 0x66F0FF : 0x8A93A3)
                    .addBar("Buffer", lamp.getFillRatio(), lit ? 0x66F0FF : 0x4A5A70)
                    .addLine("State: " + (lit ? "LIT (-" + EnergyLampBlockEntity.ENERGY_PER_TICK + " E/t)" : "OFF"), lit ? 0x66F0FF : 0xFF9955)
                    .addLine("Energy: " + formatEnergy(lamp.getEnergy()) + " / " + formatEnergy(lamp.getCapacity()) + " E", 0xD8E6FF);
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

        // Highlight connected cables & machines through walls with thin colored wireframes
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
        if (be instanceof EnergySwitchBlockEntity energySwitch) {
            return energySwitch.isLocked() ? 0xFF3B3B : 0x66E0FF;
        }
        if (be instanceof MonitorBlockEntity) {
            return 0x66C8FF;
        }
        if (be instanceof ElectricFurnaceBlockEntity furnace) {
            return furnace.getStatus() == ElectricFurnaceBlock.FurnaceStatus.LOW_POWER ? 0xFF6B35 : 0xFFAA44;
        }
        if (be instanceof EnergyLampBlockEntity lamp) {
            return lamp.isLit() ? 0x66F0FF : 0x64748B;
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
