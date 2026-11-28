package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import com.hbm_m.recipe.SolidFuelHeaterProfiles;
import com.hbm_m.recipe.SolidFuelHeaterAsh;
import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Informational quotes from the real fuel resolver, never RecipeManager/EMC conversions. */
public final class SolidFuelHeaterJeiCategory implements IRecipeCategory<SolidFuelHeaterJeiCategory.Display> {
    public static final int WIDTH=210,HEIGHT=154,NOTES_Y=34,LINE_STEP=9;
    public static final RecipeType<Display> RECIPE_TYPE=RecipeType.create("hbm_m","solid_fuel_heating",Display.class);
    public record Display(ItemStack input,boolean oven,SolidFuelHeaterFuel.Fuel quote,SolidFuelHeaterProfiles.Profile profile){
        public Display{input=input.copyWithCount(1);}
        public Display(ItemStack input,boolean oven,SolidFuelHeaterFuel.Fuel quote){this(input,oven,quote,SolidFuelHeaterProfiles.current(oven));}
        public ItemStack machine(){return new ItemStack(oven?ModBlocks.HEATING_OVEN.get():ModBlocks.FIREBOX.get());}
        public long unclippedHeat(){return ((long)quote.burnTicks()+1)*quote.heatPerTick();}
        public String key(){return BuiltInRegistries.ITEM.getKey(input.getItem())+"/"+(oven?"oven":"firebox");}
    }
    private final IDrawable background,icon,slot;
    public SolidFuelHeaterJeiCategory(IGuiHelper helper){
        background=helper.createBlankDrawable(WIDTH,HEIGHT);slot=JeiNeiTextures.createItemSlotBackground(helper);
        icon=helper.createDrawableIngredient(VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.FIREBOX.get()));
    }
    public static List<Display> recipes(){
        return recipes(SolidFuelHeaterProfiles.current(false),SolidFuelHeaterProfiles.current(true));
    }
    /** One immutable profile per machine for the whole catalog: capacity, fuel, ash and containers cannot mix epochs. */
    public static List<Display> recipes(SolidFuelHeaterProfiles.Profile firebox,SolidFuelHeaterProfiles.Profile heatingOven){
        var rows=new ArrayList<Display>();
        for(var item:BuiltInRegistries.ITEM){
            if(item==Items.AIR)continue;var input=item.getDefaultInstance();if(input.isEmpty())continue;
            for(boolean oven:new boolean[]{false,true}){var profile=oven?heatingOven:firebox;var quote=SolidFuelHeaterFuel.resolve(input,profile);if(quote!=null)rows.add(new Display(input,oven,quote,profile));}
        }
        return List.copyOf(rows);
    }
    public static List<Component> notes(Display display){
        var fuel=display.quote();String prefix="jei.hbm_m.solid_heater.";
        var kind=Component.translatable(prefix+"ash_"+fuel.ashKind().name().toLowerCase(java.util.Locale.ROOT));
        return List.of(Component.translatable(prefix+"fuel",fuel.forgeTicks(),fuel.baseTime()),
                Component.translatable(prefix+"heat",fuel.burnTicks(),fuel.heatPerTick()),
                Component.translatable(prefix+"ash",fuel.baseTime(),kind),Component.translatable(prefix+"total",display.unclippedHeat()),
                Component.translatable(prefix+"capacity",display.profile().heatCap()),
                Component.translatable(prefix+"physical"),Component.translatable(prefix+"remainder",SolidFuelHeaterAsh.fullItems(fuel),SolidFuelHeaterAsh.remainder(fuel),MachineAshpitBlockEntity.FUEL_ASH_THRESHOLD));
    }
    @Override public RecipeType<Display> getRecipeType(){return RECIPE_TYPE;}
    @Override public Component getTitle(){return Component.translatable("jei.hbm_m.solid_heater.title");}
    @Override public IDrawable getBackground(){return background;}
    @Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,Display display,IFocusGroup focuses){
        builder.addSlot(RecipeIngredientRole.INPUT,20,12).setBackground(slot,-1,-1).addItemStack(display.input());
        builder.addSlot(RecipeIngredientRole.CATALYST,84,12).setBackground(slot,-1,-1).addItemStack(display.machine());
        builder.addSlot(RecipeIngredientRole.CATALYST,106,12).setBackground(slot,-1,-1).addItemStack(new ItemStack(ModBlocks.ASHPIT.get()));
        SolidFuelHeaterAsh.fullOutput(display.quote()).ifPresent(output->builder.addSlot(RecipeIngredientRole.OUTPUT,180,12).setBackground(slot,-1,-1).addItemStack(output));
        if(!display.quote().container().isEmpty())builder.addSlot(RecipeIngredientRole.OUTPUT,136,12).setBackground(slot,-1,-1).addItemStack(display.quote().container());
    }
    @Override public void draw(Display display,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){
        var font=Minecraft.getInstance().font;int y=NOTES_Y;
        for(var note:notes(display))for(var line:font.split(note,WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=LINE_STEP;}
        if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-LINE_STEP+font.lineHeight>HEIGHT)throw new AssertionError("Solid fuel quote exceeds actual JEI canvas: "+display.key()+" bottom="+(y-LINE_STEP+font.lineHeight)+" height="+HEIGHT);
        SolidFuelHeaterJeiClientSmoke.rendered(display,slots,graphics);
        SolidFuelHeaterProfileJeiClientSmoke.rendered(display,slots,graphics);
    }
}
