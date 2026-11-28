package com.hbm_m.blockentity.machines;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.MachineHydrotreaterMenu;
import com.hbm_m.recipe.HydrotreatingRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
public final class MachineHydrotreaterBlockEntity extends PressureOilFacilityBlockEntity {
    private HydrotreatingRecipes.Entry cachedRecipe;private Operation cachedOperation;
    public MachineHydrotreaterBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.HYDROTREATER_BE.get(),pos,state,false);}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineHydrotreaterBlockEntity be){be.tickFacility(level);}
    public @Nullable HydrotreatingRecipes.Entry getCurrentRecipe(){return HydrotreatingRecipes.resolve(getSelectedFluid());}
    @Override protected @Nullable Operation operation(Fluid fluid){var row=HydrotreatingRecipes.resolve(fluid);if(row==null)return null;if(cachedRecipe!=row){cachedRecipe=row;cachedOperation=new Operation(0,row.hydrogenAmount(),row.hydrogenPressure(),20000,List.of(new Product(row.first(),row.firstAmount()),new Product(row.second(),row.secondAmount())));}return cachedOperation;}
    @Override protected boolean due(long now){return now>=0&&now%2==0;}@Override public int getCadenceTicks(){return 2;}
    @Override protected AbstractContainerMenu machineMenu(int id,Inventory inv,Player player){return new MachineHydrotreaterMenu(id,inv,this);}
}
