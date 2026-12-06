package com.ccparking.client;

import com.ccparking.CCParking;
import com.ccparking.screen.PaymentScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class PaymentScreen extends HandledScreen<PaymentScreenHandler> {
    private static final Identifier TEXTURE = CCParking.id("textures/gui/payment_station.png");
    private ButtonWidget payButton;

    public PaymentScreen(PaymentScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        payButton = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.ccparking.pay"), button -> {
            if (client != null && client.interactionManager != null) {
                client.interactionManager.clickButton(handler.syncId, PaymentScreenHandler.PAY_BUTTON);
            }
        }).dimensions(x + 116, y + 56, 52, 20).build());
        payButton.active = handler.canPay();
    }

    @Override
    protected void handledScreenTick() {
        payButton.active = handler.canPay();
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.drawTexture(TEXTURE, x, y, 0, 0, backgroundWidth, backgroundHeight);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        super.drawForeground(context, mouseX, mouseY);
        int seconds = handler.getParkedSeconds();
        Text time = Text.translatable("gui.ccparking.time", seconds / 60, seconds % 60);
        Text fee = Text.translatable("gui.ccparking.fee", handler.getFee());

        switch (handler.getStatus()) {
            case INVALID -> line(context, Text.translatable("gui.ccparking.insert"), 22, 0x404040);
            case UNPAID -> {
                line(context, time, 20, 0x404040);
                line(context, fee, 32, 0x0A6B2E);
            }
            case OVERSTAYED -> {
                line(context, Text.translatable("gui.ccparking.overstayed"), 20, 0xA02020);
                line(context, fee, 32, 0x0A6B2E);
            }
            case WRONG_LOT -> {
                line(context, Text.translatable("gui.ccparking.wrong_lot"), 20, 0xA02020);
                line(context, Text.translatable("gui.ccparking.wrong_lot_hint"), 32, 0x404040);
            }
            case PAID -> {
                line(context, Text.translatable("gui.ccparking.paid"), 20, 0x0A6B2E);
                line(context, Text.translatable("gui.ccparking.take"), 32, 0x404040);
            }
        }
    }

    private void line(DrawContext context, Text text, int lineY, int color) {
        context.drawText(textRenderer, text, 48, lineY, color, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
