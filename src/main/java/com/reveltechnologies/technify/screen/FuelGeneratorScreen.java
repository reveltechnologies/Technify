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
import com.reveltechnologies.technify.block.FuelGeneratorBlock;
import com.reveltechnologies.technify.block.FuelGeneratorBlockEntity;

import java.util.Optional;

/**
 * UI screen for {@link FuelGeneratorBlock}. Displays a single fuel input slot, live energy
 * buffer bar, amber combustion progress bar, and generation status.
 */
public final class FuelGeneratorScreen implements ScreenHandler {
    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        if (beOpt.isPresent() && beOpt.get() instanceof FuelGeneratorBlockEntity gen) {
            out.putLong("energy", gen.getEnergy());
            out.putLong("capacity", gen.getCapacity());
            out.putInt("burnRemaining", gen.getBurnRemaining());
            out.putInt("burnTotal", gen.getBurnTotal());
            out.putBoolean("burning", gen.isBurning());
        }
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        long energy = data.getLong("energy", 0L);
        long capacity = Math.max(1L, data.getLong("capacity", FuelGeneratorBlockEntity.CAPACITY));
        int burnRemaining = data.getInt("burnRemaining", 0);
        int burnTotal = Math.max(1, data.getInt("burnTotal", 1));
        boolean burning = data.getBoolean("burning", false);

        float energyRatio = Math.min(1.0f, Math.max(0.0f, (float) energy / (float) capacity));
        float burnRatio = burning ? Math.min(1.0f, Math.max(0.0f, (float) burnRemaining / (float) burnTotal)) : 0.0f;
        int burnPct = Math.round(burnRatio * 100.0f);

        String statusLabel;
        int statusColor;
        if (energy >= capacity) {
            statusLabel = "BUFFER FULL";
            statusColor = 0x55FF88;
        } else if (burning) {
            statusLabel = "GENERATING (+" + FuelGeneratorBlockEntity.GENERATION_PER_TICK + " E/t)";
            statusColor = 0xFFAA33;
        } else {
            statusLabel = "IDLE (ADD FUEL)";
            statusColor = 0x8A93A3;
        }

        return ScreenSettings.builder("screen.technify.fuel_generator")
                .size(176, 166)
                .syncIntervalTicks(2)
                .showPlayerInventory(true)
                .addWidget(new PanelWidget("bg_panel", 7, 16, 162, 62, 0x111722, 0x8A5A2B))
                .addWidget(ProgressBarWidget.verticalBar(
                        "energy_bar",
                        14, 22, 14, 50,
                        energyRatio,
                        0x38C6FF,
                        energy + " / " + capacity + " E"
                ))
                .addWidget(SlotWidget.input("fuel_slot", FuelGeneratorBlockEntity.SLOT_FUEL, 56, 36))
                .addWidget(ProgressBarWidget.horizontalBar(
                        "burn_bar",
                        84, 40, 62, 10,
                        burnRatio,
                        0xFFAA33,
                        "Fuel: " + burnPct + "%"
                ))
                .addWidget(LabelWidget.colored("status_lbl", 36, 20, statusLabel, statusColor))
                .addWidget(LabelWidget.colored("energy_lbl", 36, 63, "Buffer: " + energy + " / " + capacity + " E", 0xA8C8E8))
                .build();
    }
}
