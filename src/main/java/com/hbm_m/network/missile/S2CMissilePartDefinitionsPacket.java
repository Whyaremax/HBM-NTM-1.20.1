package com.hbm_m.network.missile;

import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartDefinitionManager;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.S2CPacket;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Server-authoritative snapshot of every reloadable custom-missile part definition.
 *
 * <p>The definition JSON is server data, so a dedicated client does not load it through its
 * resource manager. Without this packet the client sees every part as unknown, loses all dynamic
 * descriptions, and incorrectly hides the assembly button for valid component stacks.</p>
 */
public final class S2CMissilePartDefinitionsPacket implements S2CPacket {
    public static final int WIRE_VERSION = 1;
    private static final int MAX_DEFINITIONS = 4_096;

    private final Map<ResourceLocation, MissilePartDefinition> definitions;

    public S2CMissilePartDefinitionsPacket(Map<ResourceLocation, MissilePartDefinition> definitions) {
        this.definitions = Map.copyOf(definitions);
    }

    public Map<ResourceLocation, MissilePartDefinition> definitions() {
        return definitions;
    }

    public static S2CMissilePartDefinitionsPacket decode(FriendlyByteBuf buffer) {
        int wireVersion = buffer.readVarInt();
        if (wireVersion != WIRE_VERSION) {
            throw new IllegalArgumentException("Unsupported missile-part snapshot version " + wireVersion);
        }

        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_DEFINITIONS) {
            throw new IllegalArgumentException("Invalid missile-part snapshot size " + count);
        }

        Map<ResourceLocation, MissilePartDefinition> decoded = new LinkedHashMap<>(count);
        for (int index = 0; index < count; index++) {
            MissilePartDefinition definition = MissilePartDefinition.read(buffer);
            if (decoded.put(definition.id(), definition) != null) {
                throw new IllegalArgumentException("Duplicate missile-part definition " + definition.id());
            }
        }
        return new S2CMissilePartDefinitionsPacket(decoded);
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        if (definitions.size() > MAX_DEFINITIONS) {
            throw new IllegalStateException("Too many missile-part definitions: " + definitions.size());
        }
        buffer.writeVarInt(WIRE_VERSION);
        buffer.writeVarInt(definitions.size());
        definitions.values().stream()
                .sorted(Comparator.comparing(definition -> definition.id().toString()))
                .forEach(definition -> definition.write(buffer));
    }

    public static void handle(S2CMissilePartDefinitionsPacket message, PacketContext context) {
        context.queue(() -> MissilePartDefinitionManager.installClientSnapshot(message.definitions));
    }

    public static void sendTo(ServerPlayer player) {
        ModPacketHandler.sendToPlayer(player, ModPacketHandler.MISSILE_PART_DEFINITIONS,
                new S2CMissilePartDefinitionsPacket(MissilePartDefinitionManager.all()));
    }
}
