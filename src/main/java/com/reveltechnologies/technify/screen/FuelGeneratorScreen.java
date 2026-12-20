package com.reveltechnologies.technify.screen;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.ui.ProgressBarWidget;
import com.reveltechnologies.revel_lib.api.ui.ScreenHandler;
import com.reveltechnologies.revel_lib.api.ui.ScreenSettings;
import com.reveltechnologies.revel_lib.api.ui.SlotWidget;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.block.FuelGeneratorBlock;
import com.reveltechnologies.technify.block.FuelGeneratorBlockEntity;

import java.util.Optional;
public final class FuelGeneratorScreen implements ScreenHandler {
    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        if (beOpt.isPresent() && beOpt.get() instanceof FuelGeneratorBlockEntity gen) {
            out.putInt("burnRemaining", gen.getBurnRemaining());
            out.putInt("burnTotal", gen.getBurnTotal());
            out.putBoolean("burning", gen.isBurning());
        }
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        int burnRemaining = data.getInt("burnRemaining", 0);
        int burnTotal = Math.max(1, data.getInt("burnTotal", 1));
        boolean burning = data.getBoolean("burning", false);

        float burnRatio = burning ? Math.min(1.0f, Math.max(0.0f, (float) burnRemaining / (float) burnTotal)) : 0.0f;

        return ScreenSettings.builder("screen.technify.fuel_generator")
                .size(176, 166)
                .syncIntervalTicks(2)
                .showPlayerInventory(true)
                .addWidget(ProgressBarWidget.verticalBar(
                        "burn_bar",
                        81, 30, 14, 14,
                        burnRatio,
                        0xFFAA33,
                        null
                ))
                .addWidget(SlotWidget.input("fuel_slot", FuelGeneratorBlockEntity.SLOT_FUEL, 80, 48))
                .build();
    }
}
