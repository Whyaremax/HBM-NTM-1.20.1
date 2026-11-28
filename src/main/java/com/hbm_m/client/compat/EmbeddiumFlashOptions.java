package com.hbm_m.client.compat;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.embeddedt.embeddium.api.OptionPageConstructionEvent;
import org.embeddedt.embeddium.client.gui.options.StandardOptions;

/** Public Embeddium API integration; loaded reflectively only when present. */
public final class EmbeddiumFlashOptions {
    private static boolean registered;
    private static final OptionStorage<ModClothConfig> STORAGE = new OptionStorage<>() {
        @Override public ModClothConfig getData() { return ModClothConfig.get(); }
        @Override public void save() { ModClothConfig.saveClient(); }
    };

    private EmbeddiumFlashOptions() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        OptionPageConstructionEvent.BUS.addListener(event -> {
            if (!event.getId().equals(StandardOptions.Pages.QUALITY)) return;
            var option = OptionImpl.createBuilder(boolean.class, STORAGE)
                    .setId(ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "nuclear_flashes"))
                    .setName(Component.translatable("option.hbm_m.nuclear_flashes"))
                    .setTooltip(Component.translatable("option.hbm_m.nuclear_flashes.tooltip"))
                    .setControl(TickBoxControl::new)
                    .setBinding((config, value) -> config.enableNuclearFlashes = value,
                            config -> config.enableNuclearFlashes)
                    .setImpact(OptionImpact.HIGH)
                    .build();
            event.addGroup(OptionGroup.createBuilder()
                    .setId(ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "accessibility"))
                    .add(option).build());
        });
    }
}
