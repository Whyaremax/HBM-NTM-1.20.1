package com.hbm_m.item.industrial;

import com.hbm_m.item.ModItems;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class WatzPellets {
    private WatzPellets(){}
    public static String path(WatzFuelDefinition definition,WatzPelletItem.State state){return "watz_pellet_"+(state==WatzPelletItem.State.DEPLETED?"depleted_":"")+definition.id();}
    public static Map<String,RegistrySupplier<Item>> registerAll(DeferredRegister<Item> registry){
        var result=new LinkedHashMap<String,RegistrySupplier<Item>>();
        for(var definition:WatzFuelDefinition.values())for(var state:WatzPelletItem.State.values()){
            var path=path(definition,state);result.put(path,registry.register(path,()->new WatzPelletItem(new Item.Properties(),definition,state)));
        }return Collections.unmodifiableMap(result);
    }
    public static ItemStack stack(WatzFuelDefinition definition,WatzPelletItem.State state,int count){
        if(definition==null||state==null||count<=0)return ItemStack.EMPTY;
        var supplier=ModItems.WATZ_PELLETS.get(path(definition,state));
        if(supplier==null)throw new IllegalStateException("Unregistered WATZ pellet "+definition+"/"+state);
        return new ItemStack(supplier.get(),count);
    }
}
