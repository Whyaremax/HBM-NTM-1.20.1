package com.hbm_m.recipe;

import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Ingredient;

/** Original one-ingot dense wire forms; casting uses the existing exact 1000mB mold. */
public final class IcfFoundationMaterials {
    private IcfFoundationMaterials(){}
    public static void registerSmelting(){
        for(var material:new MaterialType[]{MaterialType.NEODYMIUM,MaterialType.MAGNETIZED_TUNGSTEN,MaterialType.DINEUTRONIUM})
            for(String form:new String[]{"ingots/","dusts/","wires/dense/"})
                CrucibleSmeltingRecipes.register(Ingredient.of(TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("forge",form+material.name))),material,1000);
        CrucibleSmeltingRecipes.register(Ingredient.of(TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge","ingots/watz_mud"))),MaterialType.MUD,1000);
        CrucibleSmeltingRecipes.register(Ingredient.of(ModItems.PLATE_CAST_CMB.get()),MaterialType.CMB,2000);
        CrucibleSmeltingRecipes.register(Ingredient.of(ModItems.PLATE_WELDED_CMB.get()),MaterialType.CMB,4000);
        CrucibleSmeltingRecipes.register(Ingredient.of(ModItems.WIRE_DENSE_COMBINE_STEEL.get()),MaterialType.CMB,1000);
    }
}
