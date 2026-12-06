package com.ccparking.client;

import com.ccparking.ModContent;
import com.ccparking.block.ParkingBarrierArmBlock;
import com.ccparking.block.ParkingBarrierBlock;
import com.ccparking.block.ParkingBarrierBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

/** Draws the swinging arm, one block-long segment at a time. */
public class ParkingBarrierRenderer implements BlockEntityRenderer<ParkingBarrierBlockEntity> {
    private static final float PIVOT_HEIGHT = 13f / 16f;
    private final BlockRenderManager blockRenderer;

    public ParkingBarrierRenderer(BlockEntityRendererFactory.Context context) {
        this.blockRenderer = context.getRenderManager();
    }

    @Override
    public void render(ParkingBarrierBlockEntity barrier, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        BlockState state = barrier.getCachedState();
        if (!state.isOf(ModContent.PARKING_BARRIER) || barrier.getLength() == 0) {
            return;
        }
        Direction arm = state.get(ParkingBarrierBlock.FACING).rotateYClockwise();
        float yaw = switch (arm) {
            case NORTH -> 90;
            case WEST -> 180;
            case SOUTH -> 270;
            default -> 0;
        };
        BlockState segment = ModContent.PARKING_BARRIER_ARM.getDefaultState()
                .with(ParkingBarrierArmBlock.DISPLAY, true);

        matrices.push();
        matrices.translate(0.5, PIVOT_HEIGHT, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90 * barrier.getProgress(tickDelta)));

        // Half segment from the pivot to the edge of the post block.
        matrices.push();
        matrices.scale(0.5f, 1, 1);
        matrices.translate(0, -0.5, -0.5);
        blockRenderer.renderBlockAsEntity(segment, matrices, vertexConsumers, light, overlay);
        matrices.pop();

        for (int i = 0; i < barrier.getLength(); i++) {
            matrices.push();
            matrices.translate(0.5 + i, -0.5, -0.5);
            blockRenderer.renderBlockAsEntity(segment, matrices, vertexConsumers, light, overlay);
            matrices.pop();
        }
        matrices.pop();
    }

    @Override
    public boolean rendersOutsideBoundingBox(ParkingBarrierBlockEntity barrier) {
        return true;
    }
}
