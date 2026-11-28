package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.MachineTurbineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Original regular turbine:85% efficiency,6000mB/t and1MHE storage. */
public final class MachineTurbineBlockEntity extends MachineSteamTurbineBlockEntity {
    public static final double REGULAR_EFFICIENCY=.85D;
    public MachineTurbineBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.TURBINE_BE.get(),pos,state,64_000,128_000,REGULAR_EFFICIENCY,Integer.MAX_VALUE,6000);}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineTurbineBlockEntity be){if(!level.isClientSide)be.serverTick();}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.turbine");}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return MachineTurbineMenu.create(id,inventory,this);}
}
