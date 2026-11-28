package com.hbm_m.mixin.client;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Gui.class)
public interface GuiSubtitleAccessor {
    @Accessor("subtitleOverlay")
    SubtitleOverlay hbm$getSubtitleOverlay();
}
