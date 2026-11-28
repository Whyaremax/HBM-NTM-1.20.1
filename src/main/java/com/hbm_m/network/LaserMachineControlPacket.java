package com.hbm_m.network;
import com.hbm_m.inventory.menu.MachineFelMenu;
import com.hbm_m.inventory.menu.MachineSilexMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Explicit, idempotent states; only the matching live nearby machine menu can control its BE. */
public record LaserMachineControlPacket(BlockPos pos, int action, boolean enabled) implements C2SPacket {
    public static final int FEL_POWER = 0, SILEX_RECOVERY = 1;
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("hbm_m", "laser_machine_control");
    public static LaserMachineControlPacket decode(FriendlyByteBuf buffer) { return new LaserMachineControlPacket(buffer.readBlockPos(), buffer.readUnsignedByte(), buffer.readBoolean()); }
    @Override public void write(FriendlyByteBuf buffer) { buffer.writeBlockPos(pos); buffer.writeByte(action); buffer.writeBoolean(enabled); }
    public static boolean apply(ServerPlayer player, BlockPos pos, int action, boolean enabled) {
        if (action == FEL_POWER && player.containerMenu instanceof MachineFelMenu menu
                && menu.stillValid(player) && menu.getBlockEntity().getBlockPos().equals(pos)) {
            menu.getBlockEntity().setOn(enabled); return menu.getBlockEntity().isOn() == enabled;
        }
        if (action == SILEX_RECOVERY && player.containerMenu instanceof MachineSilexMenu menu
                && menu.stillValid(player) && menu.getBlockEntity().getBlockPos().equals(pos))
            return menu.getBlockEntity().setRecoveryPaused(enabled);
        return false;
    }
    public static void handle(LaserMachineControlPacket message, PacketContext context) {
        context.queue(() -> { if (context.getPlayer() instanceof ServerPlayer player) apply(player, message.pos, message.action, message.enabled); });
    }
    public static void send(BlockPos pos, int action, boolean enabled) { ModPacketHandler.sendToServer(ID, new LaserMachineControlPacket(pos, action, enabled)); }
}
