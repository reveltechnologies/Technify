package com.reveltechnologies.technify.screen;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.ui.ButtonWidget;
import com.reveltechnologies.revel_lib.api.ui.LabelWidget;
import com.reveltechnologies.revel_lib.api.ui.PanelWidget;
import com.reveltechnologies.revel_lib.api.ui.ScreenHandler;
import com.reveltechnologies.revel_lib.api.ui.ScreenSettings;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.block.EnergyRouterBlockEntity;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Top-down Tech Pad configuration screen for {@link EnergyRouterBlock}.
 * Shows a live preview of the block's upper view with a fixed Back input channel and
 * green/red toggle buttons for Front, Left, and Right outputs. Changes remain local to the UI
 * draft until the player clicks Confirm.
 */
public final class EnergyRouterScreen implements ScreenHandler {
    private static final ResourceId BG_TEXTURE =
            ResourceId.of(TechnifyMod.MOD_ID, "textures/gui/tech_pad_ui.png");
    private static final ResourceId CLICK_SOUND = ResourceId.minecraft("ui.button.click");
    private static final ResourceId CONFIRM_SOUND = ResourceId.minecraft("block.beacon.power_select");
    private static final ResourceId SPARK_PARTICLE = ResourceId.minecraft("electric_spark");

    private static final int COLOR_GREEN = 0x22C55E;
    private static final int COLOR_RED = 0xEF4444;
    private static final int CHANNEL_ON_FILL = 0x38C6FF;
    private static final int CHANNEL_ON_BORDER = 0x66F0FF;
    private static final int CHANNEL_OFF_FILL = 0x121620;
    private static final int CHANNEL_OFF_BORDER = 0x222836;

    private record Draft(boolean front, boolean left, boolean right) {
    }

    private final Map<BlockPos, Draft> drafts = new ConcurrentHashMap<>();

    @Override
    public void writeSyncData(WorldAccess world, BlockPos pos, DataTag out) {
        boolean liveFront = true;
        boolean liveLeft = false;
        boolean liveRight = false;

        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        if (beOpt.isPresent() && beOpt.get() instanceof EnergyRouterBlockEntity router) {
            liveFront = router.isOutFront();
            liveLeft = router.isOutLeft();
            liveRight = router.isOutRight();
        }

        final boolean initF = liveFront;
        final boolean initL = liveLeft;
        final boolean initR = liveRight;
        Draft draft = drafts.computeIfAbsent(pos, ignored -> new Draft(initF, initL, initR));
        boolean isDirty = (draft.front != liveFront) || (draft.left != liveLeft) || (draft.right != liveRight);

        out.putBoolean("draftFront", draft.front);
        out.putBoolean("draftLeft", draft.left);
        out.putBoolean("draftRight", draft.right);
        out.putBoolean("isDirty", isDirty);
    }

    @Override
    public ScreenSettings buildScreen(WorldAccess world, BlockPos pos, DataTag data) {
        boolean draftFront = data.getBoolean("draftFront", true);
        boolean draftLeft = data.getBoolean("draftLeft", false);
        boolean draftRight = data.getBoolean("draftRight", false);
        boolean isDirty = data.getBoolean("isDirty", false);

        return ScreenSettings.builder("screen.technify.energy_router")
                .size(200, 152)
                .backgroundTexture(BG_TEXTURE)
                .syncIntervalTicks(2)
                .showPlayerInventory(false)
                .addWidget(LabelWidget.colored("header_lbl", 29, 18, "TECH PAD // ROUTER", 0x66E0FF))
                // Top-down block preview (48x48 centered at x=76, y=48)
                .addWidget(new PanelWidget("top_base", 76, 48, 48, 48, 0x1A1E28, 0x3C465A))
                // Fixed Back input channel (always cyan, not editable)
                .addWidget(new PanelWidget("top_back", 95, 76, 10, 20, CHANNEL_ON_FILL, CHANNEL_ON_BORDER))
                // Dynamic Front / Left / Right output channels mirroring draft buttons
                .addWidget(new PanelWidget(
                        "top_front", 95, 48, 10, 18,
                        draftFront ? CHANNEL_ON_FILL : CHANNEL_OFF_FILL,
                        draftFront ? CHANNEL_ON_BORDER : CHANNEL_OFF_BORDER
                ))
                .addWidget(new PanelWidget(
                        "top_left", 76, 67, 18, 10,
                        draftLeft ? CHANNEL_ON_FILL : CHANNEL_OFF_FILL,
                        draftLeft ? CHANNEL_ON_BORDER : CHANNEL_OFF_BORDER
                ))
                .addWidget(new PanelWidget(
                        "top_right", 106, 67, 18, 10,
                        draftRight ? CHANNEL_ON_FILL : CHANNEL_OFF_FILL,
                        draftRight ? CHANNEL_ON_BORDER : CHANNEL_OFF_BORDER
                ))
                // Central glowing hub
                .addWidget(new PanelWidget("top_hub", 93, 65, 14, 14, 0x66E0FF, 0xA8F4FF))
                // Green/Red output toggle buttons
                .addWidget(ButtonWidget.colored(
                        "btn_front", 80, 31, 40, 14, "FRONT", "toggle_front",
                        draftFront ? COLOR_GREEN : COLOR_RED
                ))
                .addWidget(ButtonWidget.colored(
                        "btn_left", 24, 63, 44, 18, "LEFT", "toggle_left",
                        draftLeft ? COLOR_GREEN : COLOR_RED
                ))
                .addWidget(ButtonWidget.colored(
                        "btn_right", 132, 63, 44, 18, "RIGHT", "toggle_right",
                        draftRight ? COLOR_GREEN : COLOR_RED
                ))
                .addWidget(LabelWidget.colored("back_lbl", 76, 100, "BACK (INPUT)", 0x66E0FF))
                .addWidget(new ButtonWidget("confirm_btn", 60, 118, 80, 18, "Confirm", "confirm", isDirty))
                .build();
    }

    @Override
    public void onButtonClick(WorldAccess world, BlockPos pos, String actionId) {
        Optional<BlockEntityInstance> beOpt = world.getBlockEntity(pos);
        if (beOpt.isEmpty() || !(beOpt.get() instanceof EnergyRouterBlockEntity router)) {
            return;
        }

        Draft current = drafts.computeIfAbsent(
                pos,
                ignored -> new Draft(router.isOutFront(), router.isOutLeft(), router.isOutRight())
        );

        switch (actionId) {
            case "toggle_front" -> {
                drafts.put(pos, new Draft(!current.front, current.left, current.right));
                world.playSound(pos, CLICK_SOUND, 0.5f, !current.front ? 1.35f : 0.9f);
            }
            case "toggle_left" -> {
                drafts.put(pos, new Draft(current.front, !current.left, current.right));
                world.playSound(pos, CLICK_SOUND, 0.5f, !current.left ? 1.35f : 0.9f);
            }
            case "toggle_right" -> {
                drafts.put(pos, new Draft(current.front, current.left, !current.right));
                world.playSound(pos, CLICK_SOUND, 0.5f, !current.right ? 1.35f : 0.9f);
            }
            case "confirm" -> {
                router.setRouting(world, pos, current.front, current.left, current.right);
                drafts.remove(pos);
                world.playSound(pos, CONFIRM_SOUND, 0.7f, 1.35f);
                for (int i = 0; i < 8; i++) {
                    double angle = (Math.PI * 2.0 * i) / 8.0;
                    world.spawnParticle(
                            SPARK_PARTICLE,
                            pos.x() + 0.5 + Math.cos(angle) * 0.45,
                            pos.y() + 0.3,
                            pos.z() + 0.5 + Math.sin(angle) * 0.45,
                            0.0, 0.05, 0.0
                    );
                }
            }
            default -> {
            }
        }
    }
}
