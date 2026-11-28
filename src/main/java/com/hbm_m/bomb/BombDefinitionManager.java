//? if forge {
package com.hbm_m.bomb;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Loads namespaced {@code hbm_bombs/*.json} resources atomically on every datapack reload. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BombDefinitionManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static volatile Map<ResourceLocation, BombDefinition> definitions = Map.of();

    public BombDefinitionManager() {
        super(GSON, "hbm_bombs");
    }

    @SubscribeEvent
    public static void registerReloadListener(AddReloadListenerEvent event) {
        event.addListener(new BombDefinitionManager());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resources,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, BombDefinition> loaded = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : resources.entrySet()) {
            BombDefinition definition = BombDefinition.fromJson(entry.getKey(), entry.getValue().getAsJsonObject());
            loaded.put(entry.getKey(), definition);
        }
        definitions = Map.copyOf(loaded);
        MainRegistry.LOGGER.info("Loaded {} versioned HBM bomb definitions", definitions.size());
    }

    public static Optional<BombDefinition> find(ResourceLocation id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public static BombDefinition require(ResourceLocation id) {
        BombDefinition result = definitions.get(id);
        if (result == null) throw new IllegalStateException("Bomb definition is unavailable: " + id);
        return result;
    }

    public static Map<ResourceLocation, BombDefinition> all() {
        return definitions;
    }
}
//?}
