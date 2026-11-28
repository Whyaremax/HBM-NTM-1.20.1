package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.crates.CrateType;
import com.hbm_m.blockentity.crates.TungstenCrateBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

public class TungstenCrateMenu extends BaseCrateMenu {
    private int beamLow, beamHigh;

    public TungstenCrateMenu(int containerId, Inventory inv, FriendlyByteBuf extraData) {
        this(containerId, inv, extraData.readBlockPos());
    }

    private TungstenCrateMenu(int containerId, Inventory inv, BlockPos pos) {
        this(containerId, inv, inv.player.level().getBlockEntity(pos));
    }

    public TungstenCrateMenu(int containerId, Inventory inv, BlockEntity entity) {
        super(ModMenuTypes.TUNGSTEN_CRATE_MENU.get(), containerId, inv,
                entity instanceof TungstenCrateBlockEntity be ? be
                        : new TungstenCrateBlockEntity(BlockPos.ZERO, ModBlocks.CRATE_TUNGSTEN.get().defaultBlockState()),
                CrateType.TUNGSTEN);
        // Container data packets carry 16 bits each. Keep the full 10M invoice.
        this.addDataSlot(beamWord(0));
        this.addDataSlot(beamWord(16));
    }

    private DataSlot beamWord(int shift) {
        return new DataSlot() {
            @Override public int get() {
                return level.isClientSide() ? (shift == 0 ? beamLow : beamHigh)
                        : (((TungstenCrateBlockEntity) blockEntity).getBeamExposure() >>> shift) & 0xffff;
            }

            @Override public void set(int value) {
                if (shift == 0) beamLow = value & 0xffff;
                else beamHigh = value & 0xffff;
            }
        };
    }

    public int getBeamExposure() {
        return level.isClientSide() ? beamLow | (beamHigh << 16)
                : ((TungstenCrateBlockEntity) blockEntity).getBeamExposure();
    }

    @Override
    protected Block getBlock() {
        return ModBlocks.CRATE_TUNGSTEN.get();
    }
}
