package com.ccparking.client;

import com.ccparking.compat.Compat;
import com.ccparking.menu.PaymentScreenHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class PaymentScreen extends ModScreen<PaymentScreenHandler> {
    private static final ResourceLocation TEXTURE = Compat.id("textures/gui/payment_station.png");
    private Button payButton;

    public PaymentScreen(PaymentScreenHandler menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        payButton = addRenderableWidget(Button.builder(Component.translatable("gui.ccparking.pay"), button -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, PaymentScreenHandler.PAY_BUTTON);
            }
        }).bounds(leftPos + 116, topPos + 56, 52, 20).build());
        payButton.active = menu.canPay();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        payButton.active = menu.canPay();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        int seconds = menu.getParkedSeconds();
        Component time = Component.translatable("gui.ccparking.time", seconds / 60, seconds % 60);
        Component fee = Component.translatable("gui.ccparking.fee", menu.getFee());

        switch (menu.getStatus()) {
            case INVALID -> line(graphics, Component.translatable("gui.ccparking.insert"), 22, 0x404040);
            case UNPAID -> {
                line(graphics, time, 20, 0x404040);
                line(graphics, fee, 32, 0x0A6B2E);
            }
            case OVERSTAYED -> {
                line(graphics, Component.translatable("gui.ccparking.overstayed"), 20, 0xA02020);
                line(graphics, fee, 32, 0x0A6B2E);
            }
            case WRONG_LOT -> {
                line(graphics, Component.translatable("gui.ccparking.wrong_lot"), 20, 0xA02020);
                line(graphics, Component.translatable("gui.ccparking.wrong_lot_hint"), 32, 0x404040);
            }
            case PAID -> {
                line(graphics, Component.translatable("gui.ccparking.paid"), 20, 0x0A6B2E);
                line(graphics, Component.translatable("gui.ccparking.take"), 32, 0x404040);
            }
        }
    }

    private void line(GuiGraphics graphics, Component text, int lineY, int color) {
        graphics.drawString(font, text, 48, lineY, color, false);
    }
}
