package com.reveltechnologies.technify.screen;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.ui.LabelWidget;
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

        ScreenSettings.Builder builder = ScreenSettings.builder("screen.technify.electric_furnace")
                .size(176, 166)
                .syncIntervalTicks(2)
                .showPlayerInventory(true)
                .addWidget(SlotWidget.input("input_slot", ElectricFurnaceBlockEntity.SLOT_INPUT, 56, 35))
                .addWidget(ProgressBarWidget.horizontalBar(
                        "cook_bar",
                        79, 34, 24, 17,
                        cookRatio,
                        0xFFFFFF,
                        null
                ))
                .addWidget(SlotWidget.output("output_slot", ElectricFurnaceBlockEntity.SLOT_OUTPUT, 116, 35));

        if (status == ElectricFurnaceBlock.FurnaceStatus.OFFLINE) {
            builder.addWidget(new LabelWidget("status_lbl", 88, 58, "No Power", 0x8B2626, true, false));
        } else if (status == ElectricFurnaceBlock.FurnaceStatus.LOW_POWER) {
            builder.addWidget(new LabelWidget("status_lbl", 88, 58, "Low Power", 0x9E4A16, true, false));
        }

        return builder.build();
    }
}
