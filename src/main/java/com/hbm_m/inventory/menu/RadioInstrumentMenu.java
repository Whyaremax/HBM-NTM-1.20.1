package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import dev.architectury.registry.menu.MenuRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Slotless configuration for the actual opened radio instrument. */
public final class RadioInstrumentMenu extends AbstractContainerMenu {
    private final BlockEntity instrument;

    public RadioInstrumentMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv.player.level().getBlockEntity(buf.readBlockPos()));
    }
    public RadioInstrumentMenu(int id, BlockEntity entity) {
        super(ModMenuTypes.RADIO_INSTRUMENT_MENU.get(), id);
        if (!(entity instanceof RadioTorchBlockEntity)
                && !(entity instanceof RBMKPanelBlockEntity panel
                     && (panel.gauges() != null || panel.controls() != null || panel.readouts() != null)))
            throw new IllegalArgumentException("Radio instrument is not present");
        instrument = entity;
    }
    public static void open(ServerPlayer player, BlockEntity entity) {
        var provider = new SimpleMenuProvider((id, inv, p) -> new RadioInstrumentMenu(id, entity),
                entity.getBlockState().getBlock().getName());
        MenuRegistry.openExtendedMenu(player, provider, buf -> buf.writeBlockPos(entity.getBlockPos()));
    }
    public BlockEntity instrument() { return instrument; }
    public boolean apply(Player player, int row, String a, String b, String c, String d, String e, int flags) {
        if (player.level().isClientSide || player.containerMenu != this || !stillValid(player)) return false;
        if (instrument instanceof RadioTorchBlockEntity torch) return torch.configure(row, a, b, flags);
        var panel = (RBMKPanelBlockEntity) instrument;
        if (panel.controls() != null) return panel.configureControl(row, a, b, c, d, e, flags);
        if (panel.readouts() != null) return panel.configureReadout(row, a, b, c, d, e, flags);
        return panel.configureGauge(row, a, b, c, d, e, flags);
    }
    @Override public boolean stillValid(Player player) {
        var world = player.level();
        var pos = instrument.getBlockPos();
        return !player.isSpectator() && !instrument.isRemoved() && instrument.getLevel() == world
                && player.distanceToSqr(pos.getCenter()) <= 64 && world.hasChunkAt(pos) && world.getBlockEntity(pos) == instrument;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
