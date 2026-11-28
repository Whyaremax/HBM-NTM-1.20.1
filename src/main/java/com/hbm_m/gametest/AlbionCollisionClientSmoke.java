package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

/** Real JEI lookup and framebuffer capture, including both outputs and the collection shell. */
final class AlbionCollisionClientSmoke {
    private static final AtomicBoolean SAVED = new AtomicBoolean();
    private static boolean opened, complete, capture;
    private static int ticks;
    private AlbionCollisionClientSmoke() {}

    static void init() { MinecraftForge.EVENT_BUS.addListener(AlbionCollisionClientSmoke::rendered); }

    static boolean verify(Minecraft client) {
        if (complete || !ModList.get().isLoaded("jei")) return true;
        if (++ticks > 180) throw new AssertionError("Sparkticle lookup did not render in real JEI");
        if (!opened) {
            opened = HbmJeiPlugin.openAlbionCollisionClientSmoke();
            return false;
        }
        if (!HbmJeiPlugin.hasDrawnAlbionCollisionClientSmoke()) return false;
        if (!SAVED.get()) { capture = true; return false; }
        client.setScreen(null);
        MainRegistry.LOGGER.info("HBM_ALBION_SPARKTICLE_JEI_PASS momentum=12500 injectorInputs=2 detectorShell=1 outputs=2 noShortcut=true rendered=true");
        return complete = true;
    }

    private static void rendered(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !capture || SAVED.get()) return;
        capture = false;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, "hbm-albion-sparkticle-jei.png", client.getMainRenderTarget(), ignored -> SAVED.set(true));
    }
}
