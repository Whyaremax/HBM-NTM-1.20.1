package com.hbm_m.blockentity;

import com.hbm_m.armormod.item.WeatherCharmItem;
import com.hbm_m.armormod.item.GoldenWireCutterItem;
import com.hbm_m.handler.WeatherPedestals;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class PedestalBlockEntity extends BlockEntity {
    private ItemStack display = ItemStack.EMPTY;

    public PedestalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEDESTAL.get(), pos, state);
    }

    public ItemStack displayedItem() { return display.copy(); }
    public boolean hasItem() { return !display.isEmpty(); }
    public boolean hasWireCutter() { return display.getItem() instanceof GoldenWireCutterItem && !display.isEmpty(); }

    /** Takes ownership of the incoming stack and returns the previous one. */
    public ItemStack replaceItem(ItemStack next) {
        if (!(level instanceof ServerLevel server)) return ItemStack.EMPTY;
        ItemStack previous = display;
        display = next;
        refreshCoverage(server);
        scheduleWireCutter(server);
        setChanged();
        server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        return previous;
    }

    private void refreshCoverage(ServerLevel level) {
        var mode = display.getItem() instanceof WeatherCharmItem charm ? charm.mode() : WeatherCharmItem.Mode.NONE;
        WeatherPedestals.update(level, worldPosition, mode);
    }

    private void clearCoverage() {
        if (level instanceof ServerLevel server) WeatherPedestals.update(server, worldPosition, WeatherCharmItem.Mode.NONE);
    }

    public void scheduleWireCutter(ServerLevel server) {
        if (!hasWireCutter()) return;
        int interval = GoldenWireCutterItem.PEDESTAL_INTERVAL;
        int delay = interval - (int) (server.getGameTime() % interval);
        server.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
    }

    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            refreshCoverage(server);
            scheduleWireCutter(server);
        }
    }

    @Override public void onChunkUnloaded() {
        clearCoverage();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        clearCoverage();
        super.setRemoved();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        display = ItemStack.of(tag.getCompound("DisplayedItem"));
        if (level instanceof ServerLevel server && !isRemoved()) {
            refreshCoverage(server);
            scheduleWireCutter(server);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveDisplay(tag);
    }

    private CompoundTag saveDisplay(CompoundTag tag) {
        // The packet must contain a nonempty root even when the display is cleared.
        tag.put("DisplayedItem", hasItem() ? display.save(new CompoundTag()) : new CompoundTag());
        return tag;
    }

    @Override public CompoundTag getUpdateTag() { return saveDisplay(new CompoundTag()); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(worldPosition, worldPosition.offset(1, 2, 1));
    }
}
