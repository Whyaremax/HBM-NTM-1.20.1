package com.hbm_m.recipe;

import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.item.ModItems;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

/** Guaranteed full ash from one real fuel, not a crafting recipe or an EMC invoice. */
public final class SolidFuelHeaterAsh {
    private SolidFuelHeaterAsh(){}
    public static int fullItems(SolidFuelHeaterFuel.Fuel fuel){return fuel.baseTime()/MachineAshpitBlockEntity.FUEL_ASH_THRESHOLD;}
    public static int remainder(SolidFuelHeaterFuel.Fuel fuel){return fuel.baseTime()%MachineAshpitBlockEntity.FUEL_ASH_THRESHOLD;}
    public static Optional<ItemStack> fullOutput(SolidFuelHeaterFuel.Fuel fuel){
        int count=fullItems(fuel);if(count<1)return Optional.empty();
        return Optional.of(new ItemStack(switch(fuel.ashKind()){
            case WOOD->ModItems.WOOD_ASH_POWDER.get();case COAL->ModItems.COAL_ASH_POWDER.get();case MISC->ModItems.MISC_ASH_POWDER.get();
        },count));
    }
}
