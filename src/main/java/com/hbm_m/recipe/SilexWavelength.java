package com.hbm_m.recipe;

import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Explicit HBM laser crystals only; material tags never confer a wavelength. */
public enum SilexWavelength {
    NULL(0x010101), IR(0xBB1010), VISIBLE(0x40FF40), UV(0x0A1FC4), GAMMA(0xEF00FF), DRX(0xFF0000);
    private final int color;
    SilexWavelength(int color){this.color=color;}
    public int color(){return color;}
    public String id(){return name().toLowerCase(Locale.ROOT);}
    public long energyPerTick(){if(this==NULL)return 0;long cost=1250;for(int i=0;i<ordinal();i++)cost*=3;return cost;}
    public int speedFor(SilexWavelength required){return this==NULL||required==NULL||ordinal()<required.ordinal()?0:1<<(ordinal()-required.ordinal());}
    public static SilexWavelength parse(String value){try{return valueOf(value.toUpperCase(Locale.ROOT));}catch(RuntimeException error){throw new IllegalArgumentException("Unknown SILEX wavelength: "+value,error);}}
    public static SilexWavelength forCrystal(ItemStack stack){
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());if(!id.getNamespace().equals("hbm_m"))return NULL;
        return switch(id.getPath()){case "laser_crystal_co2"->IR;case "laser_crystal_bismuth"->VISIBLE;case "laser_crystal_cmb"->UV;case "laser_crystal_dnt"->GAMMA;case "laser_crystal_digamma"->DRX;default->NULL;};
    }
}
