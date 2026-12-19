package com.reveltechnologies.technify.screen;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.ui.LabelWidget;
import com.reveltechnologies.revel_lib.api.ui.PanelWidget;
import com.reveltechnologies.revel_lib.api.ui.ProgressBarWidget;
import com.reveltechnologies.revel_lib.api.ui.ScreenHandler;
import com.reveltechnologies.revel_lib.api.ui.ScreenSettings;
import com.reveltechnologies.revel_lib.api.ui.SlotWidget;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.block.ElectricFurnaceBlock;
import com.reveltechnologies.technify.block.ElectricFurnaceBlockEntity;

import java.util.Optional;

/**
 * UI screen for {@link ElectricFurnaceBlock}.
 * Displays only Input and Output item slots (no fuel slot), live energy buffer bar,
 * smelting progress bar, and power status indicator.
 */
public final class ElectricFurnaceScreen implements ScreenHandler {
    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        if (beOpt.isPresent() && beOpt.get() instanceof ElectricFurnaceBlockEntity furnace) {
            out.putLong("energy", furnace.getEnergy());
            out.putLong("capacity", furnace.getCapacity());
            out.putInt("progress", furnace.getCookProgress());
            out.putInt("total", furnace.getCookTimeTotal());
            out.putString("status", furnace.getStatus().name());
        }
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        long energy = data.getLong("energy", 0L);
        long capacity = Math.max(1L, data.getLong("capacity", ElectricFurnaceBlockEntity.CAPACITY));
        int progress = data.getInt("progress", 0);
        int total = Math.max(1, data.getInt("total", ElectricFurnaceBlockEntity.DEFAULT_COOK_TIME));
        String statusName = data.getString("status", ElectricFurnaceBlock.FurnaceStatus.OFFLINE.name());

        ElectricFurnaceBlock.FurnaceStatus status;
        try {
            status = ElectricFurnaceBlock.FurnaceStatus.valueOf(statusName);
        } catch (IllegalArgumentException ignored) {
            status = ElectricFurnaceBlock.FurnaceStatus.OFFLINE;
        }

        float energyRatio = Math.min(1.0f, Math.max(0.0f, (float) energy / (float) capacity));
        float cookRatio = Math.min(1.0f, Math.max(0.0f, (float) progress / (float) total));
        int cookPct = Math.round(cookRatio * 100.0f);

        String statusLabel = switch (status) {
            case WORKING -> "WORKING (-" + ElectricFurnaceBlockEntity.ENERGY_PER_TICK + " E/t)";
            case STANDBY -> "STANDBY (READY)";
            case LOW_POWER -> "LOW POWER!";
            case OFFLINE -> "NO ENERGY";
        };
        int statusColor = switch (status) {
            case WORKING -> 0x66F0FF;
            case STANDBY -> 0x45A5FF;
            case LOW_POWER -> 0xFF6B35;
            case OFFLINE -> 0x8A93A3;
        };
        int barColor = status == ElectricFurnaceBlock.FurnaceStatus.LOW_POWER ? 0xFF6B35 : 0x38C6FF;

        return ScreenSettings.builder("screen.technify.electric_furnace")
                .size(176, 166)
                .syncIntervalTicks(2)
                .showPlayerInventory(true)
                .addWidget(new PanelWidget("bg_panel", 7, 16, 162, 62, 0x111722, 0x2B5B8A))
                .addWidget(ProgressBarWidget.verticalBar(
                        "energy_bar",
                        14, 22, 14, 50,
                        energyRatio,
                        barColor,
                        energy + " / " + capacity + " E"
                ))
                .addWidget(SlotWidget.input("input_slot", ElectricFurnaceBlockEntity.SLOT_INPUT, 52, 34))
                .addWidget(ProgressBarWidget.horizontalBar(
                        "cook_bar",
                        78, 38, 36, 10,
                        cookRatio,
                        0x66F0FF,
                        "Smelting: " + cookPct + "%"
                ))
                .addWidget(SlotWidget.output("output_slot", ElectricFurnaceBlockEntity.SLOT_OUTPUT, 124, 34))
                .addWidget(LabelWidget.colored("status_lbl", 36, 20, statusLabel, statusColor))
                .addWidget(LabelWidget.colored("energy_lbl", 36, 63, "Buffer: " + energy + " / " + capacity + " E", 0xA8C8E8))
                .build();
    }
}
