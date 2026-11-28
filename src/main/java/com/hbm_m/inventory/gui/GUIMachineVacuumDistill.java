package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.MachineVacuumDistillMenu;import com.hbm_m.inventory.fluid.tank.FluidTank;import net.minecraft.core.BlockPos;import net.minecraft.network.chat.Component;import net.minecraft.world.entity.player.Inventory;import net.minecraft.world.level.material.Fluid;
public final class GUIMachineVacuumDistill extends GUIOilProcessing<MachineVacuumDistillMenu>{
 public GUIMachineVacuumDistill(MachineVacuumDistillMenu m,Inventory inv,Component title){super(m,inv,title,true);}
 @Override public FluidTank[] tanks(){return menu.getBlockEntity().getAllTanks();}@Override public BlockPos machinePos(){return menu.getBlockEntity().getBlockPos();}@Override public boolean paused(){return menu.getBlockEntity().isRecoveryPaused();}@Override public long energy(){return menu.getEnergyLong();}@Override public long capacity(){return menu.getMaxEnergyLong();}@Override public Fluid selected(){return menu.getBlockEntity().getSelectedFluid();}@Override public java.util.List<Fluid> feeds(){return com.hbm_m.recipe.VacuumDistillRecipes.all().stream().map(r->r.input()).toList();}
}

