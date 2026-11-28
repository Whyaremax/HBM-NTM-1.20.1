package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.MachineSolderingStationBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if forge {
import net.minecraftforge.items.SlotItemHandler;
//?}

public class MachineSolderingStationMenu extends AbstractContainerMenu {

    private final MachineSolderingStationBlockEntity blockEntity;
    private final ContainerData data;

    /** First player-inventory slot index (after all machine slots). */
    private static final int MACHINE_SLOTS = MachineSolderingStationBlockEntity.SLOTS; // 11

    public MachineSolderingStationMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, getBlockEntity(inv, buf),new SimpleContainerData(16));
    }

    public MachineSolderingStationMenu(int id, Inventory inv, MachineSolderingStationBlockEntity be) {
        this(id,inv,be,be.getData());
    }
    private MachineSolderingStationMenu(int id, Inventory inv, MachineSolderingStationBlockEntity be,ContainerData data) {
        super(ModMenuTypes.SOLDERING_STATION_MENU.get(), id);
        this.blockEntity = be;
        this.data=data;checkContainerDataCount(data,16);addDataSlots(data);

        //? if forge {
        var h = be.getItemHandler();
        // ── Machine slots (0-10) ─────────────────────────────────────────────
        // Inputs row 1 — toppings (slots 0-2)
        for (int j = 0; j < 3; j++)
            addSlot(new SlotItemHandler(h, j, 17 + j * 18, 18));
        // Inputs row 2 — PCB (slots 3-5)
        for (int j = 0; j < 3; j++)
            addSlot(new SlotItemHandler(h, 3 + j, 17 + j * 18, 36));
        // Output (slot 6) — extraction only
        addSlot(new SlotItemHandler(h, 6, 107, 27) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
        });
        addSlot(new SlotItemHandler(h, 7, 152, 72){@Override public int getMaxStackSize(){return 1;}@Override public boolean mayPlace(ItemStack stack){return com.hbm_m.api.energy.ItemEnergyAccess.getHbmProvider(stack).isPresent();}}); // Functional battery
        addSlot(new SlotItemHandler(h, 8,  17, 63){@Override public int getMaxStackSize(){return 1;}@Override public boolean mayPlace(ItemStack stack){return stack.getItem() instanceof com.hbm_m.item.liquids.FluidIdentifierItem;}}); // Fluid-ID
        // Original positions are retained, but upgrade effects are not ported. Legacy contents remain recoverable.
        addSlot(new SlotItemHandler(h, 9,  89, 63){@Override public boolean mayPlace(ItemStack stack){return false;}});
        addSlot(new SlotItemHandler(h, 10, 107, 63){@Override public boolean mayPlace(ItemStack stack){return false;}});
        //?}

        // ── Player inventory (11-37) ─────────────────────────────────────────
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));

        // ── Hotbar (38-46) ───────────────────────────────────────────────────
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col, 8 + col * 18, 180));
    }

    public static MachineSolderingStationMenu create(int id, Inventory inv, MachineSolderingStationBlockEntity be) {
        return new MachineSolderingStationMenu(id, inv, be);
    }

    private static MachineSolderingStationBlockEntity getBlockEntity(Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof MachineSolderingStationBlockEntity s) return s;
        throw new IllegalStateException("No MachineSolderingStationBlockEntity at " + pos);
    }

    public MachineSolderingStationBlockEntity getBlockEntity() { return blockEntity; }
    public long getEnergyStored(){return ContainerDataCodec.readLong(data,0);}
    public long getMaxEnergyStored(){return ContainerDataCodec.readLong(data,4);}
    public int getProgress(){return (data.get(8)&65535)|((data.get(9)&65535)<<16);}
    public int getMaxProgress(){return (data.get(10)&65535)|((data.get(11)&65535)<<16);}
    public boolean isCollisionPrevention(){return data.get(12)!=0;}
    public boolean isActive(){return data.get(14)!=0;}

    @Override
    public boolean stillValid(Player player) {
        var level=blockEntity.getLevel();var pos=blockEntity.getBlockPos();
        return level == player.level()&&!player.isSpectator()&&!blockEntity.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==blockEntity
            && player.distanceToSqr(blockEntity.getBlockPos().getCenter()) <= 64;
    }

    // ── Shift-click routing ──────────────────────────────────────────────────

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        if(index<0||index>=slots.size())return result;
        Slot slot = slots.get(index);
        if (!slot.hasItem()||!slot.mayPickup(player)) return result;

        ItemStack stack = slot.getItem();
        result = stack.copy();

        if (index < MACHINE_SLOTS) {
            // From machine → player inventory
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // From player → machine
            if (!moveItemStackTo(stack, 7, 8, false)    // battery
             && !moveItemStackTo(stack, 8, 9, false)    // fluid-ID
             && !moveItemStackTo(stack, 9, 11, false)   // upgrades
             && !moveItemStackTo(stack, 0, 3, false)    // toppings
             && !moveItemStackTo(stack, 3, 6, false))   // PCB/secondary
                return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if(stack.getCount()==result.getCount())return ItemStack.EMPTY;
        slot.onTake(player,stack);
        return result;
    }
}
