package com.ccparking.client;

import com.ccparking.ModContent;
import com.ccparking.block.ParkingBarrierArmBlock;
import com.ccparking.block.ParkingBarrierBlock;
import com.ccparking.block.ParkingBarrierBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the swinging arm, one block-long segment at a time. */
public class ParkingBarrierRenderer implements BlockEntityRenderer<ParkingBarrierBlockEntity> {
    private static final float PIVOT_HEIGHT = 13f / 16f;
    private final BlockRenderDispatcher blockRenderer;

    public ParkingBarrierRenderer(BlockEntityRendererProvider.Context context) {
        this.blockRenderer = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(ParkingBarrierBlockEntity barrier, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light, int overlay) {
        BlockState state = barrier.getBlockState();
        if (!state.is(ModContent.PARKING_BARRIER) || barrier.getLength() == 0) {
            return;
        }
        Direction arm = state.getValue(ParkingBarrierBlock.FACING).getClockWise();
        float yaw = switch (arm) {
            case NORTH -> 90;
            case WEST -> 180;
            case SOUTH -> 270;
            default -> 0;
        };
        BlockState segment = ModContent.PARKING_BARRIER_ARM.defaultBlockState()
                .setValue(ParkingBarrierArmBlock.DISPLAY, true);

        poseStack.pushPose();
        poseStack.translate(0.5, PIVOT_HEIGHT, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(90 * barrier.getProgress(partialTick)));

        // Half segment from the pivot to the edge of the post block.
        poseStack.pushPose();
        poseStack.scale(0.5f, 1, 1);
        poseStack.translate(0, -0.5, -0.5);
        blockRenderer.renderSingleBlock(segment, poseStack, buffer, light, overlay);
        poseStack.popPose();

        for (int i = 0; i < barrier.getLength(); i++) {
            poseStack.pushPose();
            poseStack.translate(0.5 + i, -0.5, -0.5);
            blockRenderer.renderSingleBlock(segment, poseStack, buffer, light, overlay);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(ParkingBarrierBlockEntity barrier) {
        return true;
    }
}
