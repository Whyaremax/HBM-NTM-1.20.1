package com.hbm_m.client.gui;

import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.fml.ModList;

/** A private UV shader for JEI's native Forge fluids; never overrides a resource pack's shader. */
public final class JeiFluidShader {
    private static ShaderInstance shader;

    private JeiFluidShader() {}

    public static void register(RegisterShadersEvent event) throws IOException {
        if (!ModList.get().isLoaded("jei")) return;
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(MainRegistry.MOD_ID, "jei_fluid"),
                DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
    }

    public static void bind(Supplier<ShaderInstance> fallback) {
        var selected = shader;
        RenderSystem.setShader(selected == null ? fallback : () -> selected);
    }
}
