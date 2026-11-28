package com.hbm_m.blockentity.machines;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.MachineVacuumDistillMenu;
import com.hbm_m.recipe.VacuumDistillRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
public final class MachineVacuumDistillBlockEntity extends PressureOilFacilityBlockEntity {
    private VacuumDistillRecipes.Entry cachedRecipe;private Operation cachedOperation;
    public MachineVacuumDistillBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.VACUUM_DISTILL_BE.get(),pos,state,true);}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineVacuumDistillBlockEntity be){be.tickFacility(level);}
    public @Nullable VacuumDistillRecipes.Entry getCurrentRecipe(){return VacuumDistillRecipes.resolve(getSelectedFluid());}
    @Override protected @Nullable Operation operation(Fluid fluid){var row=VacuumDistillRecipes.resolve(fluid);if(row==null)return null;if(cachedRecipe!=row){cachedRecipe=row;cachedOperation=new Operation(2,0,0,10000,row.outputs().stream().map(output->new Product(output.fluid(),output.amount())).toList());}return cachedOperation;}
    @Override protected boolean due(long now){return now>=0;}@Override public int getCadenceTicks(){return 1;}
    @Override protected AbstractContainerMenu machineMenu(int id,Inventory inv,Player player){return new MachineVacuumDistillMenu(id,inv,this);}
}
