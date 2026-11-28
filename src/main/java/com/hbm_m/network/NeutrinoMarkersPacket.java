package com.hbm_m.network;

import com.hbm_m.client.NeutrinoMarkerRenderer;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.satellite.NeutrinoTarget;
import dev.architectury.networking.NetworkManager.PacketContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record NeutrinoMarkersPacket(ResourceLocation dimension, int frequency, List<Marker> markers) implements S2CPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("neutrino_markers");
    public static final int BATCH_LIMIT = 32;
    public static final int LIFETIME_TICKS = 300;
    public record Marker(BlockPos pos, NeutrinoTarget target) {}

    public NeutrinoMarkersPacket {
        markers = List.copyOf(markers);
        if (markers.size() > BATCH_LIMIT) throw new IllegalArgumentException("Too many Neutrino Lens markers");
    }

    @Override public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(dimension);
        buf.writeVarInt(frequency);
        buf.writeVarInt(markers.size());
        for (var marker : markers) {
            buf.writeBlockPos(marker.pos());
            buf.writeEnum(marker.target());
        }
    }

    public static NeutrinoMarkersPacket decode(FriendlyByteBuf buf) {
        var dimension = buf.readResourceLocation();
        int frequency = buf.readVarInt();
        int size = buf.readVarInt();
        if (size < 0 || size > BATCH_LIMIT) throw new IllegalArgumentException("Invalid Neutrino Lens marker count");
        var list = new ArrayList<Marker>(size);
        for (int i = 0; i < size; i++) list.add(new Marker(buf.readBlockPos(), buf.readEnum(NeutrinoTarget.class)));
        return new NeutrinoMarkersPacket(dimension, frequency, list);
    }

    public static void handle(NeutrinoMarkersPacket packet, PacketContext context) {
        context.queue(() -> NeutrinoMarkerRenderer.accept(packet));
    }
}
