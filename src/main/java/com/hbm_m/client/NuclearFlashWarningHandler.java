package com.hbm_m.client;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class NuclearFlashWarningHandler {
    private static boolean promptedThisSession;

    private NuclearFlashWarningHandler() { }

    @SubscribeEvent
    public static void onTitleInitialized(ScreenEvent.Init.Post event) {
        // The headed smoke harness uses Quick Play and captures the bomb GUI;
        // do not let the production first-launch prompt intercept that run.
        if (Boolean.getBoolean("hbm_m.clientSmoke")) return;
        if (!(event.getScreen() instanceof TitleScreen title)
                || promptedThisSession || ModClothConfig.get().rememberNuclearFlashChoice) return;
        promptedThisSession = true;
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.screen == title) client.setScreen(new NuclearFlashWarningScreen(title));
        });
    }
}
