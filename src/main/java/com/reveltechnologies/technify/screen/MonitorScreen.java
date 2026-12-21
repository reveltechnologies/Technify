package com.reveltechnologies.technify.screen;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.ui.LabelWidget;
import com.reveltechnologies.revel_lib.api.ui.ScreenHandler;
import com.reveltechnologies.revel_lib.api.ui.ScreenSettings;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.block.MonitorBlockEntity;

import java.util.Optional;

public final class MonitorScreen implements ScreenHandler {
    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        EnergyNetwork.SystemSnapshot snap;
        boolean online;
        if (world.isClientSide()) {
            Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
            if (beOpt.isPresent() && beOpt.get() instanceof MonitorBlockEntity mon) {
                snap = mon.getSyncedSnapshot();
                online = mon.isOnline();
            } else {
                snap = EnergyNetwork.SystemSnapshot.EMPTY;
                online = false;
            }
        } else {
            snap = EnergyNetwork.inspectSystem(world, pos);
            online = snap.totalEnergy() > 0L || snap.generationPerTick() > 0L;
        }
        out.putBoolean("online", online);
        out.putLong("generation", snap.generationPerTick());
        out.putLong("usage", snap.usagePerTick());
        out.putLong("net", snap.netPerTick());
        out.putInt("nodes", snap.totalNodes());
        out.putInt("wires", snap.wireCount());
        out.putInt("generators", snap.generatorCount());
        out.putInt("consumers", snap.consumerCount());
        out.putInt("monitors", snap.monitorCount());
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        boolean online = data.getBoolean("online", false);
        long generation = data.getLong("generation", 0L);
        long usage = data.getLong("usage", 0L);
        long net = data.getLong("net", 0L);
        int nodes = data.getInt("nodes", 0);
        int wires = data.getInt("wires", 0);
        int generators = data.getInt("generators", 0);
        int consumers = data.getInt("consumers", 0);
        int monitors = data.getInt("monitors", 0);

        String statusLine = online ? "Status: ONLINE" : "Status: OFFLINE";
        int statusColor = online ? 0x1E6B2E : 0x8B2626;
        String netPrefix = net > 0L ? "+" : "";
        int netColor = net > 0L ? 0x1E6B2E : (net < 0L ? 0x8B2626 : 0x404040);

        return ScreenSettings.builder("screen.technify.monitor")
                .size(186, 106)
                .syncIntervalTicks(5)
                .addWidget(new LabelWidget("status_lbl", 12, 22, statusLine, statusColor, false, false))
                .addWidget(new LabelWidget("gen_lbl", 12, 36, "Generation: +" + formatEnergy(generation) + " E/t", 0x1E6B2E, false, false))
                .addWidget(new LabelWidget("use_lbl", 12, 48, "Usage: -" + formatEnergy(usage) + " E/t", 0x9E4A16, false, false))
                .addWidget(new LabelWidget("net_lbl", 12, 60, "Net Flow: " + netPrefix + formatEnergy(net) + " E/t", netColor, false, false))
                .addWidget(new LabelWidget("nodes_lbl", 12, 76, "Nodes: " + nodes + "  (Wires: " + wires + ")", 0x404040, false, false))
                .addWidget(new LabelWidget("devices_lbl", 12, 88, "Gen: " + generators + "   Use: " + consumers + "   Mon: " + monitors, 0x555555, false, false))
                .build();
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
