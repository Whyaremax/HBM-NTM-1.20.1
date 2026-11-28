//? if forge {
package com.hbm_m.missile.part;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.network.missile.S2CMissilePartDefinitionsPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Atomically reloads namespaced {@code hbm_missile_parts/*.json} definitions. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MissilePartDefinitionManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static volatile Map<ResourceLocation, MissilePartDefinition> definitions = Map.of();
    private static volatile long clientSnapshotGeneration;
    private static volatile int clientSnapshotSize;

    public MissilePartDefinitionManager() {
        super(GSON, "hbm_missile_parts");
    }

    @SubscribeEvent
    public static void registerReloadListener(AddReloadListenerEvent event) {
        event.addListener(new MissilePartDefinitionManager());
    }

    /** Forge's login/reload datapack synchronization point has a fully usable client channel. */
    @SubscribeEvent
    public static void synchronizeDefinitions(OnDatapackSyncEvent event) {
        if (definitions.isEmpty()) {
            MainRegistry.LOGGER.warn("Missile-part datapack sync ran before definitions were loaded");
            return;
        }
        for (var player : event.getPlayers()) {
            S2CMissilePartDefinitionsPacket.sendTo(player);
        }
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, MissilePartDefinition> loaded = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : resources.entrySet()) {
            MissilePartDefinition definition = MissilePartDefinition.fromJson(entry.getKey(), entry.getValue().getAsJsonObject());
            loaded.put(entry.getKey(), definition);
        }
        definitions = validateSnapshot(loaded);
        MainRegistry.LOGGER.info("Loaded {} versioned HBM missile-part definitions", definitions.size());
    }

    /** Installs the authoritative server snapshot on a multiplayer client. */
    public static void installClientSnapshot(Map<ResourceLocation, MissilePartDefinition> snapshot) {
        definitions = validateSnapshot(snapshot);
        clientSnapshotSize = definitions.size();
        clientSnapshotGeneration++;
        MainRegistry.LOGGER.info("Received {} authoritative HBM missile-part definitions", definitions.size());
    }

    public static Optional<MissilePartDefinition> find(ResourceLocation id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public static MissilePartDefinition require(ResourceLocation id) {
        MissilePartDefinition result = definitions.get(id);
        if (result == null) throw new IllegalStateException("Missile part definition unavailable: " + id);
        return result;
    }

    public static Map<ResourceLocation, MissilePartDefinition> all() {
        return definitions;
    }

    /** Monotonic client diagnostic; server reloads do not change it. */
    public static long clientSnapshotGeneration() {
        return clientSnapshotGeneration;
    }

    public static int clientSnapshotSize() {
        return clientSnapshotSize;
    }

    private static Map<ResourceLocation, MissilePartDefinition> validateSnapshot(
            Map<ResourceLocation, MissilePartDefinition> snapshot) {
        Map<ResourceLocation, MissilePartDefinition> copy = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, MissilePartDefinition> entry : snapshot.entrySet()) {
            ResourceLocation id = entry.getKey();
            MissilePartDefinition definition = entry.getValue();
            if (id == null || definition == null || !id.equals(definition.id())) {
                throw new IllegalStateException("Missile-part snapshot contains a mismatched definition for " + id);
            }
            copy.put(id, definition);
        }
        for (String expected : MissilePartIds.ALL) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, expected);
            if (!copy.containsKey(id)) {
                throw new IllegalStateException("Missing built-in missile part definition " + id);
            }
        }
        return Map.copyOf(copy);
    }
}
//?}
