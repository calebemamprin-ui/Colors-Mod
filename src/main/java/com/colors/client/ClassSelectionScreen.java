package com.colors.client;

import com.colors.data.PlayerClass;
import com.colors.network.ChooseClassPacket;
import com.colors.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ClassSelectionScreen extends Screen {
    private enum Stage { MAIN, COLOR, META }

    private Stage stage = Stage.MAIN;

    public ClassSelectionScreen() {
        super(Component.literal("Escolha sua origem"));
    }

    @Override
    protected void init() {
        int startY = this.height / 2 - 30;
        switch (stage) {
            case MAIN -> {
                addButton(Component.literal("Color"), startY, null, b -> goTo(Stage.COLOR));
                addButton(Component.literal("Humano"), startY + 26,
                        PlayerClass.HUMAN.statsDescription(), b -> choose(PlayerClass.HUMAN));
                addButton(Component.literal("Meta Humano"), startY + 52, null, b -> goTo(Stage.META));
            }
            case COLOR -> {
                addClassButton(PlayerClass.RED, startY);
                addClassButton(PlayerClass.BLUE, startY + 26);
                addClassButton(PlayerClass.GREEN, startY + 52);
                addButton(Component.literal("Voltar"), startY + 84, null, b -> goTo(Stage.MAIN));
            }
            case META -> {
                addClassButton(PlayerClass.JET_HUMAN, startY);
                addClassButton(PlayerClass.BYN, startY + 26);
                addClassButton(PlayerClass.RIN, startY + 52);
                addButton(Component.literal("Voltar"), startY + 84, null, b -> goTo(Stage.MAIN));
            }
        }
    }

    private void addClassButton(PlayerClass playerClass, int y) {
        addButton(playerClass.coloredName(), y, playerClass.statsDescription(), b -> choose(playerClass));
    }

    private void addButton(Component label, int y, Component tooltip, Button.OnPress action) {
        Button.Builder builder = Button.builder(label, action).bounds(this.width / 2 - 100, y, 200, 20);
        if (tooltip != null) {
            builder.tooltip(Tooltip.create(tooltip));
        }
        this.addRenderableWidget(builder.build());
    }

    private void goTo(Stage newStage) {
        this.stage = newStage;
        this.rebuildWidgets();
    }

    private void choose(PlayerClass playerClass) {
        ModNetwork.CHANNEL.sendToServer(new ChooseClassPacket(playerClass.ordinal()));
        ClientClassData.awaitingChoice = false;
        this.onClose();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 80, 0xFFFFFF);
        String subtitle = switch (stage) {
            case MAIN -> "Essa escolha \u00e9 permanente!";
            case COLOR -> "Escolha seu Color";
            case META -> "Escolha seu Meta Humano";
        };
        graphics.drawCenteredString(this.font, subtitle, this.width / 2, this.height / 2 - 62, 0xAAAAAA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
