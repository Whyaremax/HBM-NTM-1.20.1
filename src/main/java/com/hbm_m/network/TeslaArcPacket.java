package com.hbm_m.network;

import com.hbm_m.client.render.TeslaArcRenderer;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.TeslaDischarge;
import dev.architectury.networking.NetworkManager.PacketContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public record TeslaArcPacket(Vec3 source, List<Vec3> targets) implements S2CPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("tesla_arcs");

    public TeslaArcPacket {
        targets = List.copyOf(targets);
        if (targets.size() > TeslaDischarge.ARC_LIMIT) throw new IllegalArgumentException("Too many Tesla arcs");
    }

    @Override public void write(FriendlyByteBuf buf) {
        put(buf, source);
        buf.writeByte(targets.size());
        for (var target : targets) put(buf, target);
    }
    private static void put(FriendlyByteBuf buf, Vec3 v) { buf.writeDouble(v.x).writeDouble(v.y).writeDouble(v.z); }
    private static Vec3 get(FriendlyByteBuf buf) { return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()); }

    public static TeslaArcPacket decode(FriendlyByteBuf buf) {
        var source = get(buf);
        int count = buf.readUnsignedByte();
        if (count > TeslaDischarge.ARC_LIMIT) throw new IllegalArgumentException("Invalid Tesla arc count");
        var targets = new ArrayList<Vec3>(count);
        for (int i = 0; i < count; i++) targets.add(get(buf));
        return new TeslaArcPacket(source, targets);
    }

    public static void handle(TeslaArcPacket message, PacketContext context) {
        context.queue(() -> TeslaArcRenderer.accept(message));
    }
}
