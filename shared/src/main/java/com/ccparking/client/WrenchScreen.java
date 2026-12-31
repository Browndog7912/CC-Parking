package com.ccparking.client;

import com.ccparking.CCParking;
import com.ccparking.ClientPlatform;
import com.ccparking.FeeCalculator;
import com.ccparking.ParkingSettings;
import com.ccparking.block.MachineBlockEntity;
import com.ccparking.menu.WrenchScreenHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

public class WrenchScreen extends ModScreen<WrenchScreenHandler> {
    private EditBox lotField;
    private EditBox priceField;
    private EditBox freeField;
    private EditBox graceField;
    private ParkingSettings settings = new ParkingSettings("", 0, 0, 1, false);
    private boolean computerControl;
    private boolean built;

    public WrenchScreen(WrenchScreenHandler menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /** The menu's values arrive just after the screen opens, so the widgets are built once they have. */
    @Override
    protected void containerTick() {
        super.containerTick();
        if (!built && menu.isReady()) {
            rebuildWidgets();
        }
    }

    @Override
    protected void init() {
        built = menu.isReady();
        if (built) {
            if (minecraft != null && minecraft.level != null
                    && minecraft.level.getBlockEntity(menu.machinePos()) instanceof MachineBlockEntity machine) {
                settings = machine.settings();
            }
            computerControl = settings.computerControl();
            imageHeight = (menu.isDispenser() ? 138 : 78) + (CCParking.hasComputerCraft() ? 22 : 0);
        }
        super.init();
        if (!built) {
            return;
        }

        // init() runs again when the window is resized, so keep anything already typed.
        lotField = field(leftPos + 8, topPos + 30, 160, ParkingSettings.MAX_LOT_LENGTH,
                lotField != null ? lotField.getValue() : settings.lot(), "gui.ccparking.lot.hint");

        if (menu.isDispenser()) {
            priceField = field(leftPos + 118, topPos + 54, 50, 5,
                    priceField != null ? priceField.getValue() : FeeCalculator.formatPrice(settings.priceCents()),
                    "gui.ccparking.price.hint");
            priceField.setFilter(text -> text.matches("\\d{0,2}(\\.\\d{0,2})?"));
            freeField = field(leftPos + 118, topPos + 72, 50, 5,
                    freeField != null ? freeField.getValue() : Integer.toString(settings.freeMinutes()),
                    "gui.ccparking.free.hint");
            freeField.setFilter(text -> text.matches("\\d{0,5}"));
            graceField = field(leftPos + 118, topPos + 90, 50, 5,
                    graceField != null ? graceField.getValue() : Integer.toString(settings.graceMinutes()),
                    "gui.ccparking.grace.hint");
            graceField.setFilter(text -> text.matches("\\d{0,5}"));
        }

        if (CCParking.hasComputerCraft()) {
            addRenderableWidget(Button.builder(controlLabel(), button -> {
                computerControl = !computerControl;
                button.setMessage(controlLabel());
            }).bounds(leftPos + 8, topPos + imageHeight - 48, 160, 20)
                    .tooltip(Tooltip.create(Component.translatable("gui.ccparking.control.hint")))
                    .build());
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.ccparking.save"), button -> save())
                .bounds(leftPos + 58, topPos + imageHeight - 26, 60, 20)
                .build());
        setInitialFocus(lotField);
    }

    private Component controlLabel() {
        return Component.translatable(computerControl ? "gui.ccparking.control.on" : "gui.ccparking.control.off");
    }

    private EditBox field(int fieldX, int fieldY, int width, int maxLength, String value, String hint) {
        EditBox field = new EditBox(font, fieldX, fieldY, width, 16, Component.empty());
        field.setMaxLength(maxLength);
        field.setValue(value);
        field.setTooltip(Tooltip.create(Component.translatable(hint)));
        return addRenderableWidget(field);
    }

    private void save() {
        if (!built) {
            return;
        }
        int price = settings.priceCents();
        int free = settings.freeMinutes();
        int grace = settings.graceMinutes();
        if (menu.isDispenser()) {
            price = FeeCalculator.parsePrice(priceField.getValue(), price);
            free = minutes(freeField.getValue(), free);
            grace = minutes(graceField.getValue(), grace);
        }
        ClientPlatform.get().sendSettings(menu.containerId,
                new ParkingSettings(lotField.getValue(), price, free, grace, computerControl));
        onClose();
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
                && getFocused() instanceof EditBox field
                && (field.keyPressed(keyCode, scanCode, modifiers) || field.canConsumeInput())) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF000000);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // No super call: there is no inventory here to label.
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        if (!built) {
            return;
        }
        label(graphics, "gui.ccparking.lot", 20);
        if (menu.isDispenser()) {
            label(graphics, "gui.ccparking.price", 58);
            label(graphics, "gui.ccparking.free", 76);
            label(graphics, "gui.ccparking.grace", 94);
        }
    }

    private void label(GuiGraphics graphics, String key, int labelY) {
        graphics.drawString(font, Component.translatable(key), 8, labelY, 0x404040, false);
    }
}
