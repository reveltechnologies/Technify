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
public final class ElectricFurnaceScreen implements ScreenHandler {
    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        if (beOpt.isPresent() && beOpt.get() instanceof ElectricFurnaceBlockEntity furnace) {
            out.putInt("progress", furnace.getCookProgress());
            out.putInt("total", furnace.getCookTimeTotal());
            out.putString("status", furnace.getStatus().name());
        }
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        int progress = data.getInt("progress", 0);
        int total = Math.max(1, data.getInt("total", ElectricFurnaceBlockEntity.DEFAULT_COOK_TIME));
        String statusName = data.getString("status", ElectricFurnaceBlock.FurnaceStatus.OFFLINE.name());

        ElectricFurnaceBlock.FurnaceStatus status;
        try {
            status = ElectricFurnaceBlock.FurnaceStatus.valueOf(statusName);
        } catch (IllegalArgumentException ignored) {
            status = ElectricFurnaceBlock.FurnaceStatus.OFFLINE;
        }

        float cookRatio = Math.min(1.0f, Math.max(0.0f, (float) progress / (float) total));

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

        return ScreenSettings.builder("screen.technify.electric_furnace")
                .size(176, 166)
                .syncIntervalTicks(2)
                .showPlayerInventory(true)
                .addWidget(new PanelWidget("bg_panel", 7, 16, 162, 52, 0x111722, 0x2B5B8A))
                .addWidget(new LabelWidget("status_lbl", 88, 21, statusLabel, statusColor, true, false))
                .addWidget(SlotWidget.input("input_slot", ElectricFurnaceBlockEntity.SLOT_INPUT, 52, 37))
                .addWidget(ProgressBarWidget.horizontalBar(
                        "cook_bar",
                        78, 41, 36, 10,
                        cookRatio,
                        0x66F0FF,
                        null
                ))
                .addWidget(SlotWidget.output("output_slot", ElectricFurnaceBlockEntity.SLOT_OUTPUT, 124, 37))
                .build();
    }
}
