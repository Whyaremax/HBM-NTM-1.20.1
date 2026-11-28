package com.hbm_m.client;

import com.hbm_m.config.ModClothConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** First-launch accessibility choice shown before entering a world. */
public final class NuclearFlashWarningScreen extends Screen {
    private final Screen parent;
    private Checkbox remember;

    public NuclearFlashWarningScreen(Screen parent) {
        super(Component.translatable("screen.hbm_m.flash_warning.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int buttonY = height / 2 + 34;
        remember = new Checkbox(center - 100, buttonY - 28, 200, 20,
                Component.translatable("screen.hbm_m.flash_warning.remember"), false);
        addRenderableWidget(remember);
        addRenderableWidget(Button.builder(Component.translatable("screen.hbm_m.flash_warning.no_flash"),
                        button -> choose(false))
                .pos(center - 154, buttonY).size(150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.hbm_m.flash_warning.yes"),
                        button -> choose(true))
                .pos(center + 4, buttonY).size(150, 20).build());
    }

    private void choose(boolean flashes) {
        ModClothConfig.get().enableNuclearFlashes = flashes;
        ModClothConfig.get().rememberNuclearFlashChoice = remember.selected();
        if (remember.selected()) ModClothConfig.saveClient();
        minecraft.setScreen(parent);
    }

    @Override
    public void onClose() {
        // Safe session default. Do not persist unless the player explicitly
        // checked Remember my choice.
        ModClothConfig.get().enableNuclearFlashes = false;
        ModClothConfig.get().rememberNuclearFlashChoice = false;
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 72, 0xFFFF5555);
        graphics.drawCenteredString(font,
                Component.translatable("screen.hbm_m.flash_warning.line1"), width / 2, height / 2 - 44, 0xFFFFFFFF);
        graphics.drawCenteredString(font,
                Component.translatable("screen.hbm_m.flash_warning.line2"), width / 2, height / 2 - 30, 0xFFD0D0D0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
