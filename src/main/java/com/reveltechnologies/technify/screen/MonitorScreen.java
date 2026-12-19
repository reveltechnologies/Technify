package com.reveltechnologies.technify.screen;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.ui.ButtonWidget;
import com.reveltechnologies.revel_lib.api.ui.LabelWidget;
import com.reveltechnologies.revel_lib.api.ui.PanelWidget;
import com.reveltechnologies.revel_lib.api.ui.ProgressBarWidget;
import com.reveltechnologies.revel_lib.api.ui.ScreenHandler;
import com.reveltechnologies.revel_lib.api.ui.ScreenSettings;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.block.LapisWireBlock;

/**
 * Live-synced UI screen for the Technify System Monitor.
 * Displays stored energy, capacity, fill percentage, generation, usage, net flow, and node counts.
 */
public final class MonitorScreen implements ScreenHandler {
    private static final String ACTION_REFRESH = "refresh";

    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        EnergyNetwork.SystemSnapshot snap = EnergyNetwork.inspectSystem(world, pos);
        out.putLong("energy", snap.totalEnergy());
        out.putLong("capacity", snap.totalCapacity());
        out.putLong("generation", snap.generationPerTick());
        out.putLong("usage", snap.usagePerTick());
        out.putLong("net", snap.netPerTick());
        out.putInt("nodes", snap.totalNodes());
        out.putInt("wires", snap.wireCount());
        out.putInt("generators", snap.generatorCount());
        out.putInt("consumers", snap.consumerCount());
        out.putInt("monitors", snap.monitorCount());
        out.putInt("visualLevel", snap.visualLevel());
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        long energy = data.getLong("energy", 0L);
        long capacity = data.getLong("capacity", 0L);
        long generation = data.getLong("generation", 0L);
        long usage = data.getLong("usage", 0L);
        long net = data.getLong("net", 0L);
        int nodes = data.getInt("nodes", 1);
        int wires = data.getInt("wires", 0);
        int generators = data.getInt("generators", 0);
        int consumers = data.getInt("consumers", 0);
        int monitors = data.getInt("monitors", 1);
        int visualLevel = data.getInt("visualLevel", 0);

        float fillRatio = capacity > 0L
                ? Math.min(1.0f, Math.max(0.0f, (float) energy / (float) capacity))
                : 0.0f;
        int fillPercent = Math.round(fillRatio * 100.0f);
        int barColor = LapisWireBlock.colorForEnergyLevel(Math.max(1, visualLevel));
        int netColor = net > 0L ? 0x55FF88 : (net < 0L ? 0xFF5555 : 0x66E0FF);
        String netPrefix = net > 0L ? "+" : "";

        boolean online = energy > 0L || generation > 0L;
        String powerStatus = online ? "ONLINE" : "OFFLINE - NO ENERGY";
        int powerColor = online ? 0x55FF88 : 0xFF5555;

        String energyLine = "Energy: " + formatEnergy(energy) + " / " + formatEnergy(capacity) + " E (" + fillPercent + "%)";
        String genLine = "Generation: +" + formatEnergy(generation) + " E/t";
        String useLine = "Usage: -" + formatEnergy(usage) + " E/t";
        String netLine = "Net Flow: " + netPrefix + formatEnergy(net) + " E/t";
        String nodesLine = "System Nodes: " + nodes + " (Wires: " + wires + ")";
        String devicesLine = "Gen: " + generators + "  Use: " + consumers + "  Mon: " + monitors;

        return ScreenSettings.builder("screen.technify.monitor")
                .size(226, 148)
                .syncIntervalTicks(5)
                .addWidget(new PanelWidget("bg_panel", 6, 18, 214, 124, 0x101826, 0x2B6CB0))
                .addWidget(ProgressBarWidget.verticalBar(
                        "energy_bar",
                        14, 26, 18, 108,
                        fillRatio,
                        barColor,
                        energyLine
                ))
                .addWidget(LabelWidget.colored("energy_lbl", 40, 28, energyLine, 0x66E0FF))
                .addWidget(LabelWidget.colored("gen_lbl", 40, 44, genLine, 0x55FF88))
                .addWidget(LabelWidget.colored("use_lbl", 40, 58, useLine, 0xFF9955))
                .addWidget(LabelWidget.colored("net_lbl", 40, 72, netLine, netColor))
                .addWidget(LabelWidget.colored("nodes_lbl", 40, 90, nodesLine, 0xD8E6FF))
                .addWidget(LabelWidget.colored("devices_lbl", 40, 104, devicesLine, 0xA8C0E0))
                .addWidget(LabelWidget.colored("power_lbl", 40, 122, powerStatus, powerColor))
                .addWidget(ButtonWidget.of("refresh_btn", 148, 118, 64, 18, "Refresh", ACTION_REFRESH))
                .build();
    }

    @Override
    public void onButtonClick(WorldAccess world, BlockPos pos, String actionId) {
        if (ACTION_REFRESH.equals(actionId)) {
            world.syncBlockEntity(pos);
        }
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
