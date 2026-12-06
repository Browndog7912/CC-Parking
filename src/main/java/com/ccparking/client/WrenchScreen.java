package com.ccparking.client;

import com.ccparking.CCParking;
import com.ccparking.FeeCalculator;
import com.ccparking.ParkingSettings;
import com.ccparking.screen.WrenchScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class WrenchScreen extends HandledScreen<WrenchScreenHandler> {
    private TextFieldWidget lotField;
    private TextFieldWidget priceField;
    private TextFieldWidget freeField;
    private TextFieldWidget graceField;
    private boolean computerControl;

    public WrenchScreen(WrenchScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundHeight = (handler.isDispenser() ? 138 : 78) + (CCParking.hasComputerCraft() ? 22 : 0);
        this.computerControl = handler.getSettings().computerControl();
    }

    @Override
    protected void init() {
        super.init();
        ParkingSettings settings = handler.getSettings();

        // init() runs again when the window is resized, so keep anything already typed.
        lotField = field(x + 8, y + 30, 160, ParkingSettings.MAX_LOT_LENGTH,
                lotField != null ? lotField.getText() : settings.lot(), "gui.ccparking.lot.hint");

        if (handler.isDispenser()) {
            priceField = field(x + 118, y + 54, 50, 5,
                    priceField != null ? priceField.getText() : FeeCalculator.formatPrice(settings.priceCents()),
                    "gui.ccparking.price.hint");
            priceField.setTextPredicate(text -> text.matches("\\d{0,2}(\\.\\d{0,2})?"));
            freeField = field(x + 118, y + 72, 50, 5,
                    freeField != null ? freeField.getText() : Integer.toString(settings.freeMinutes()),
                    "gui.ccparking.free.hint");
            freeField.setTextPredicate(text -> text.matches("\\d{0,5}"));
            graceField = field(x + 118, y + 90, 50, 5,
                    graceField != null ? graceField.getText() : Integer.toString(settings.graceMinutes()),
                    "gui.ccparking.grace.hint");
            graceField.setTextPredicate(text -> text.matches("\\d{0,5}"));
        }

        if (CCParking.hasComputerCraft()) {
            addDrawableChild(ButtonWidget.builder(controlLabel(), button -> {
                computerControl = !computerControl;
                button.setMessage(controlLabel());
            }).dimensions(x + 8, y + backgroundHeight - 48, 160, 20)
                    .tooltip(Tooltip.of(Text.translatable("gui.ccparking.control.hint")))
                    .build());
        }

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.ccparking.save"), button -> save())
                .dimensions(x + 58, y + backgroundHeight - 26, 60, 20)
                .build());
        setInitialFocus(lotField);
    }

    private Text controlLabel() {
        return Text.translatable(computerControl ? "gui.ccparking.control.on" : "gui.ccparking.control.off");
    }

    private TextFieldWidget field(int fieldX, int fieldY, int width, int maxLength, String value, String hint) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, fieldX, fieldY, width, 16, Text.empty());
        field.setMaxLength(maxLength);
        field.setText(value);
        field.setTooltip(Tooltip.of(Text.translatable(hint)));
        return addDrawableChild(field);
    }

    private void save() {
        ParkingSettings old = handler.getSettings();
        int price = old.priceCents();
        int free = old.freeMinutes();
        int grace = old.graceMinutes();
        if (handler.isDispenser()) {
            price = FeeCalculator.parsePrice(priceField.getText(), price);
            free = minutes(freeField.getText(), free);
            grace = minutes(graceField.getText(), grace);
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(handler.syncId);
        new ParkingSettings(lotField.getText(), price, free, grace, computerControl).write(buf);
        ClientPlayNetworking.send(WrenchScreenHandler.SAVE_PACKET, buf);
        close();
    }

    private static int minutes(String text, int fallback) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        // Without this, typing "e" in a text box would close the screen.
        if (keyCode != GLFW.GLFW_KEY_ESCAPE && keyCode != GLFW.GLFW_KEY_TAB
                && getFocused() instanceof TextFieldWidget field
                && (field.keyPressed(keyCode, scanCode, modifiers) || field.isActive())) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFF000000);
        context.fill(x + 1, y + 1, x + backgroundWidth - 1, y + backgroundHeight - 1, 0xFFC6C6C6);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        // No super call: there is no inventory here to label.
        context.drawText(textRenderer, title, titleX, titleY, 0x404040, false);
        label(context, "gui.ccparking.lot", 20);
        if (handler.isDispenser()) {
            label(context, "gui.ccparking.price", 58);
            label(context, "gui.ccparking.free", 76);
            label(context, "gui.ccparking.grace", 94);
        }
    }

    private void label(DrawContext context, String key, int labelY) {
        context.drawText(textRenderer, Text.translatable(key), 8, labelY, 0x404040, false);
    }
}
