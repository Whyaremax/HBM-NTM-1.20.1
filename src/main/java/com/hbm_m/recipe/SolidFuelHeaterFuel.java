package com.hbm_m.recipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

/** The original ModuleBurnTime family modifiers; recipe tags never assign item hazards. */
public final class SolidFuelHeaterFuel {
    public enum AshKind { WOOD, COAL, MISC }
    public record Fuel(int forgeTicks, int baseTime, int burnTicks, int heatPerTick, AshKind ashKind, ItemStack container) {
        public Fuel { container = container.copy(); }
        @Override public ItemStack container() { return container.copy(); }
        public long potentialTU() { return ((long) burnTicks + 1) * heatPerTick; }
    }
    private SolidFuelHeaterFuel() { }
    private static boolean tag(ItemStack stack, String path) {
        return stack.is(TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", path)));
    }
    public static @Nullable Fuel resolve(ItemStack stack, boolean oven) {
        return resolve(stack,SolidFuelHeaterProfiles.current(oven));
    }
    public static @Nullable Fuel resolve(ItemStack stack,SolidFuelHeaterProfiles.Profile profile){
        if (stack.isEmpty()) return null;
        int forge = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        if (forge <= 0) return null;
        var family=familyOf(stack);double time=profile.familyTime(family),heat=profile.baseHeat()*profile.familyHeat(family);
        if(time<=0||heat<1||heat>SolidFuelHeaterProfiles.MAX_HEAT||!Double.isFinite(heat))return null;
        // The source truncates family time BEFORE machine time. A zero family
        // duration/rate is disabled, whereas machine-time0 permits one paid
        // ignition epoch. Both bounded positive-duration operations fit int.
        long modified=(long)(forge*time);if(modified<1||modified>Integer.MAX_VALUE)return null;
        int base=(int)modified;long ticks=(long)(base*profile.burnTimeMultiplier());
        if(ticks<0||ticks>Integer.MAX_VALUE)return null;
        return new Fuel(forge,base,(int)ticks,(int)heat,ashKindOf(stack),stack.getCraftingRemainingItem());
    }
    public static SolidFuelHeaterProfiles.Family familyOf(ItemStack stack){
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = "hbm_m".equals(id.getNamespace()) ? id.getPath() : "";
        if (path.equals("solid_fuel_bf") || path.equals("solid_fuel_presto_bf") || path.equals("solid_fuel_presto_triplet_bf")) {
            return SolidFuelHeaterProfiles.Family.BALEFIRE;
        } else if (path.equals("solid_fuel") || path.equals("solid_fuel_presto") || path.equals("solid_fuel_presto_triplet")) {
            return SolidFuelHeaterProfiles.Family.SOLID;
        } else if (path.equals("rocket_fuel")) {
            return SolidFuelHeaterProfiles.Family.ROCKET;
        }
        if(coke(stack,path))return SolidFuelHeaterProfiles.Family.COKE;
        if(coal(stack,path))return SolidFuelHeaterProfiles.Family.COAL;
        if(lignite(stack,path))return SolidFuelHeaterProfiles.Family.LIGNITE;
        if(stack.is(ItemTags.LOGS))return SolidFuelHeaterProfiles.Family.LOG;
        if(wood(stack,path))return SolidFuelHeaterProfiles.Family.WOOD;
        // Legacy treeSapling affects ash, but is NOT a log/contains-Wood time
        // family. Never fold arbitrary furnace fuels or charcoal into coal.
        return SolidFuelHeaterProfiles.Family.NONE;
    }
    public static AshKind ashKindOf(ItemStack stack){
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());String path="hbm_m".equals(id.getNamespace())?id.getPath():"";
        if(coke(stack,path)||coal(stack,path)||lignite(stack,path))return AshKind.COAL;
        return stack.is(ItemTags.LOGS)||wood(stack,path)||stack.is(ItemTags.SAPLINGS)?AshKind.WOOD:AshKind.MISC;
    }
    private static boolean material(ItemStack stack,String material){
        for(String form:new String[]{"gems/","dusts/","nuggets/","ingots/","storage_blocks/","ores/"})if(tag(stack,form+material))return true;
        return false;
    }
    private static boolean coke(ItemStack stack,String path){return material(stack,"coke")||material(stack,"coal_coke")||material(stack,"lignite_coke")||material(stack,"petroleum_coke")
            ||tag(stack,"coal_coke")||path.equals("coke_coal")||path.equals("coke_lignite")||path.equals("coke_petroleum");}
    private static boolean coal(ItemStack stack,String path){return stack.is(Items.COAL)||material(stack,"coal")||path.equals("briquette_coal");}
    private static boolean lignite(ItemStack stack,String path){return material(stack,"lignite")||path.equals("lignite")||path.equals("lignite_powder")||path.equals("briquette_lignite");}
    private static boolean wood(ItemStack stack,String path){
        return stack.is(ItemTags.PLANKS)||stack.is(ItemTags.WOODEN_SLABS)||stack.is(ItemTags.WOODEN_STAIRS)||stack.is(ItemTags.WOODEN_FENCES)
                ||stack.is(ItemTags.FENCE_GATES)||stack.is(ItemTags.WOODEN_BUTTONS)||stack.is(ItemTags.WOODEN_DOORS)||stack.is(ItemTags.WOODEN_TRAPDOORS)
                ||stack.is(ItemTags.WOODEN_PRESSURE_PLATES)||tag(stack,"rods/wooden")||tag(stack,"chests/wooden")||tag(stack,"fences/wooden")
                ||tag(stack,"fence_gates/wooden")||tag(stack,"dusts/wood")||path.equals("briquette_wood")||path.equals("sawdust_powder");
    }
}
