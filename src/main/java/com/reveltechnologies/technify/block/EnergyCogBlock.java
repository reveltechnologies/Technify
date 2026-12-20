package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockUseContext;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

import java.util.Optional;

/**
 * Energy Cog block. Consumes energy from a connected Technify system to spin a Create-style
 * cogwheel and output rotational Stress Units (SU) and RPM through Revel Lib's optional
 * {@code KineticOutput} capability.
 *
 * <p>Sneak-right-click with an empty hand to reverse the rotation direction.</p>
 */
public final class EnergyCogBlock {
    public static final BlockStateProperty<Boolean> POWERED = BlockStateProperty.bool("powered", false);

    public static final ResourceId COG_OFF_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_COG, "cog", "false");
    public static final ResourceId COG_ON_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_COG, "cog", "true");

    private static final BlockShape SHAPE = BlockShape.union(
            BlockShape.box(3, 0, 3, 13, 3, 13),
            BlockShape.box(1, 6, 1, 15, 10, 15),
            BlockShape.box(6, 2, 6, 10, 16, 10)
    );

    private EnergyCogBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .strength(2.5f, 4.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .noOcclusion()
                .waterloggable()
                .shape(SHAPE)
                .mapColorRgb(0x303846)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.ENERGY_COG)
                        .texture(ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cog_on"))
                        .stateTexture("powered", "false", ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cog_off"))
                        .stateTexture("powered", "true", ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cog_on"))
                        .baseGroup("Base")
                        .partGroup("cog", "Cog")
                        .build())
                .dropsSelf()
                .addStateProperty(POWERED)
                .lightLevelProvider(state -> state.get(POWERED) ? 8 : 0)
                .blockEntity(ModBlockEntities.ENERGY_COG)
                .behavior(new BlockBehavior() {
                    @Override
                    public InteractionResult onUse(BlockUseContext context) {
                        return handleUse(context);
                    }
                })
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    private static InteractionResult handleUse(BlockUseContext context) {
        InteractionResult padResult = BlockVariants.tryOpenTechPad(context);
        if (padResult != InteractionResult.PASS) {
            return padResult;
        }
        if (!context.isSneaking() || !context.heldItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        Optional<BlockEntityInstance> beOpt = context.world().getBlockEntity(context.pos());
        if (beOpt.isEmpty() || !(beOpt.get() instanceof EnergyCogBlockEntity cog)) {
            return InteractionResult.PASS;
        }
        if (!context.isClientSide()) {
            cog.toggleReversed();
            context.world().markDirty(context.pos());
            context.world().syncBlockEntity(context.pos());
        }
        return InteractionResult.SUCCESS;
    }
}
