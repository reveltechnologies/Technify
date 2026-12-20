package com.reveltechnologies.technify.screen;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.ui.ButtonWidget;
import com.reveltechnologies.revel_lib.api.ui.ItemIconWidget;
import com.reveltechnologies.revel_lib.api.ui.LabelWidget;
import com.reveltechnologies.revel_lib.api.ui.ScreenHandler;
import com.reveltechnologies.revel_lib.api.ui.ScreenSettings;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.block.ElectricFurnaceBlock;
import com.reveltechnologies.technify.block.FuelGeneratorBlock;
import com.reveltechnologies.technify.block.HologramArmorStandBlock;
import com.reveltechnologies.technify.block.HologramArmorStandBlockEntity;
import com.reveltechnologies.technify.block.ThermalGeneratorBlock;
import com.reveltechnologies.technify.registry.ModBlocks;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tablet-styled variant switcher UI opened by right-clicking supported blocks with a charged
 * Tech Pad. Displays the selected variant's inventory icon centered between left/right arrows
 * and a Confirm button below.
 */
public final class TechPadScreen implements ScreenHandler {
    private static final ResourceId BG_TEXTURE =
            ResourceId.of(TechnifyMod.MOD_ID, "textures/gui/tech_pad_ui.png");
    private static final ResourceId CLICK_SOUND = ResourceId.minecraft("ui.button.click");
    private static final ResourceId SWITCH_SOUND = ResourceId.minecraft("block.beacon.power_select");
    private static final ResourceId SPARK_PARTICLE = ResourceId.minecraft("electric_spark");
    private static final ResourceId ROD_PARTICLE = ResourceId.minecraft("end_rod");

    private final Map<BlockPos, Integer> selections = new ConcurrentHashMap<>();

    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        ResourceId currentId = world.getBlockId(pos);
        List<ResourceId> variants = BlockVariants.getVariantsFor(currentId);
        if (variants.isEmpty()) {
            out.putString("currentId", currentId.toString());
            out.putString("selectedId", currentId.toString());
            out.putString("selectedName", BlockVariants.displayNameFor(currentId));
            out.putString("selectedDesc", BlockVariants.descriptionFor(currentId));
            out.putInt("selectedIndex", 0);
            out.putInt("totalVariants", 1);
            out.putBoolean("isDifferent", false);
            return;
        }

        int currentIdx = Math.max(0, variants.indexOf(currentId));
        int selectedIdx = selections.computeIfAbsent(pos, ignored -> currentIdx);
        selectedIdx = Math.floorMod(selectedIdx, variants.size());
        selections.put(pos, selectedIdx);

        ResourceId selectedId = variants.get(selectedIdx);
        out.putString("currentId", currentId.toString());
        out.putString("selectedId", selectedId.toString());
        out.putString("selectedName", BlockVariants.displayNameFor(selectedId));
        out.putString("selectedDesc", BlockVariants.descriptionFor(selectedId));
        out.putInt("selectedIndex", selectedIdx);
        out.putInt("totalVariants", variants.size());
        out.putBoolean("isDifferent", !selectedId.equals(currentId));
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        ResourceId selectedId = ResourceId.parse(data.getString("selectedId", ModBlocks.ELECTRIC_FURNACE.toString()));
        String selectedName = data.getString("selectedName", BlockVariants.displayNameFor(selectedId));
        String selectedDesc = data.getString("selectedDesc", "");
        int selectedIdx = data.getInt("selectedIndex", 0);
        int total = Math.max(1, data.getInt("totalVariants", 1));
        boolean isDifferent = data.getBoolean("isDifferent", false);

        return ScreenSettings.builder("screen.technify.tech_pad")
                .size(200, 152)
                .backgroundTexture(BG_TEXTURE)
                .syncIntervalTicks(2)
                .showPlayerInventory(false)
                .addWidget(LabelWidget.colored("header_lbl", 29, 18, "TECH PAD // VARIANT", 0x66E0FF))
                .addWidget(LabelWidget.colored("count_lbl", 156, 18, (selectedIdx + 1) + "/" + total, 0xA8C8E8))
                .addWidget(ButtonWidget.of("prev_btn", 24, 58, 24, 24, "<", "prev"))
                .addWidget(ItemIconWidget.scaled("preview_icon", 76, 46, selectedId, 3.0f, selectedName))
                .addWidget(ButtonWidget.of("next_btn", 152, 58, 24, 24, ">", "next"))
                .addWidget(LabelWidget.colored("name_lbl", 24, 106, selectedName + (isDifferent ? "" : " (Active)"), isDifferent ? 0x66F0FF : 0x55FF88))
                .addWidget(LabelWidget.colored("desc_lbl", 24, 117, selectedDesc, 0xA8C0E0))
                .addWidget(new ButtonWidget("confirm_btn", 60, 129, 80, 18, "Confirm", "confirm", isDifferent))
                .build();
    }

    @Override
    public void onButtonClick(WorldAccess world, BlockPos pos, String actionId) {
        ResourceId currentId = world.getBlockId(pos);
        List<ResourceId> variants = BlockVariants.getVariantsFor(currentId);
        if (variants.isEmpty()) {
            return;
        }

        int currentIdx = Math.max(0, variants.indexOf(currentId));
        int selectedIdx = Math.floorMod(selections.getOrDefault(pos, currentIdx), variants.size());

        switch (actionId) {
            case "prev" -> {
                selections.put(pos, Math.floorMod(selectedIdx - 1, variants.size()));
                world.playSound(pos, CLICK_SOUND, 0.5f, 1.15f);
            }
            case "next" -> {
                selections.put(pos, Math.floorMod(selectedIdx + 1, variants.size()));
                world.playSound(pos, CLICK_SOUND, 0.5f, 1.25f);
            }
            case "confirm" -> {
                ResourceId targetId = variants.get(selectedIdx);
                if (targetId.equals(currentId)) {
                    return;
                }
                Direction facing = readHorizontalFacing(world.getBlockState(pos), currentId);
                DataTag savedStandData = null;
                BlockEntityInstance oldBe = world.getBlockEntity(pos).orElse(null);
                if (oldBe instanceof HologramArmorStandBlockEntity oldStand) {
                    savedStandData = new DataTag();
                    oldStand.save(savedStandData);
                }

                world.setBlock(pos, targetId);
                applyHorizontalFacing(world, pos, targetId, facing);

                if (savedStandData != null) {
                    BlockEntityInstance newBe = world.getBlockEntity(pos).orElse(null);
                    if (newBe instanceof HologramArmorStandBlockEntity newStand) {
                        newStand.load(savedStandData);
                        world.markDirty(pos);
                        world.syncBlockEntity(pos);
                    }
                }
                spawnTransformEffects(world, pos);
                selections.remove(pos);
            }
            default -> {
            }
        }
    }

    private static Direction readHorizontalFacing(BlockStateSnapshot state, ResourceId blockId) {
        Direction dir = Direction.NORTH;
        if (ModBlocks.ELECTRIC_FURNACE.equals(blockId)) {
            dir = state.get(ElectricFurnaceBlock.FACING);
        } else if (ModBlocks.FUEL_GENERATOR.equals(blockId)) {
            dir = state.get(FuelGeneratorBlock.FACING);
        } else if (ModBlocks.THERMAL_GENERATOR.equals(blockId)) {
            dir = state.get(ThermalGeneratorBlock.FACING);
        } else if (ModBlocks.HOLOGRAM_ARMOR_STAND.equals(blockId)
                || ModBlocks.HOLOGRAM_PLAYER_STAND.equals(blockId)
                || ModBlocks.HOLOGRAM_SLIM_STAND.equals(blockId)) {
            dir = state.get(HologramArmorStandBlock.FACING);
        }
        return (dir == Direction.UP || dir == Direction.DOWN) ? Direction.NORTH : dir;
    }

    private static void applyHorizontalFacing(WorldAccess world, BlockPos pos, ResourceId targetId, Direction facing) {
        if (ModBlocks.ELECTRIC_FURNACE.equals(targetId)) {
            world.setBlockStateProperty(pos, ElectricFurnaceBlock.FACING, facing);
        } else if (ModBlocks.FUEL_GENERATOR.equals(targetId)) {
            world.setBlockStateProperty(pos, FuelGeneratorBlock.FACING, facing);
        } else if (ModBlocks.THERMAL_GENERATOR.equals(targetId)) {
            world.setBlockStateProperty(pos, ThermalGeneratorBlock.FACING, facing);
        } else if (ModBlocks.HOLOGRAM_ARMOR_STAND.equals(targetId)
                || ModBlocks.HOLOGRAM_PLAYER_STAND.equals(targetId)
                || ModBlocks.HOLOGRAM_SLIM_STAND.equals(targetId)) {
            world.setBlockStateProperty(pos, HologramArmorStandBlock.FACING, facing);
        }
    }

    private static void spawnTransformEffects(WorldAccess world, BlockPos pos) {
        world.playSound(pos, SWITCH_SOUND, 0.7f, 1.35f);
        double cx = pos.x() + 0.5;
        double cy = pos.y() + 0.5;
        double cz = pos.z() + 0.5;
        for (int i = 0; i < 12; i++) {
            double angle = (Math.PI * 2.0 * i) / 12.0;
            double ox = Math.cos(angle) * 0.58;
            double oz = Math.sin(angle) * 0.58;
            double oy = ((i % 3) - 1) * 0.25;
            world.spawnParticle(
                    i % 2 == 0 ? SPARK_PARTICLE : ROD_PARTICLE,
                    cx + ox, cy + oy, cz + oz,
                    Math.cos(angle) * 0.04, 0.06, Math.sin(angle) * 0.04
            );
        }
    }
}
