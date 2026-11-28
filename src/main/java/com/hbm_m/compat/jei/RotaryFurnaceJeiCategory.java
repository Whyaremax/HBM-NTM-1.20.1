package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.forge.ForgeTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
/** All source bills, with auxiliary fluid and actual molten output connected to basin casting. */
public final class RotaryFurnaceJeiCategory extends JeiGenericRecipeCategory<RotaryFurnaceRecipes.Entry>{
    public static final RecipeType<RotaryFurnaceRecipes.Entry> RECIPE_TYPE=RecipeType.create("hbm_m","rotary_furnace",RotaryFurnaceRecipes.Entry.class);
    private final IDrawable expanded;
    public RotaryFurnaceJeiCategory(IGuiHelper helper){super(helper,new ItemStack[]{new ItemStack(ModBlocks.ROTARY_FURNACE.get())});expanded=helper.createBlankDrawable(166,154);}
    public static List<RotaryFurnaceRecipes.Entry> recipes(){return RotaryFurnaceRecipes.all().stream().filter(RotaryFurnaceRecipes.Entry::isAvailable).toList();}
    @Override public RecipeType<RotaryFurnaceRecipes.Entry> getRecipeType(){return RECIPE_TYPE;}
    @Override public Component getTitle(){return Component.translatable("container.hbm_m.rotary_furnace");}
    @Override public IDrawable getBackground(){return expanded;}
    @Override public int getHeight(){return 154;}
    @Override protected int getInputCount(RotaryFurnaceRecipes.Entry r){return r.ingredients().size()+(r.fluid()==null?0:1);}
    @Override protected int getOutputCount(RotaryFurnaceRecipes.Entry r){return 1;}
    @Override protected boolean hasBlueprintTemplate(RotaryFurnaceRecipes.Entry r){return false;}
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder,RotaryFurnaceRecipes.Entry r,int offset){int[][] positions=JeiNeiLayout.getGenericInputSlotPositions(getInputCount(r));int i=0;for(var ingredient:r.ingredients()){JeiIngredientSlots.addCountedIngredient(addItemSlot(builder,RecipeIngredientRole.INPUT,positions[i][0],positions[i++][1]),ingredient.ingredient(),ingredient.count());}if(r.fluid()!=null)addItemSlot(builder,RecipeIngredientRole.INPUT,positions[i][0],positions[i][1]).setCustomRenderer(ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(ForgeTypes.FLUID_STACK,new FluidStack(r.fluid(),r.fluidAmount()));}
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder,RotaryFurnaceRecipes.Entry r,int offset){addItemSlot(builder,RecipeIngredientRole.OUTPUT,120,24).addIngredient(MoltenMaterialJeiIngredient.TYPE,new MoltenMaterialJeiIngredient(r.output(),r.amountMb()));}
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder,RotaryFurnaceRecipes.Entry r,int offset){}
    @Override public void draw(RotaryFurnaceRecipes.Entry recipe,mezz.jei.api.gui.ingredient.IRecipeSlotsView slots,GuiGraphics graphics,double x,double y){background.draw(graphics,0,0);graphics.fill(0,65,getWidth(),getHeight(),0xffc6c6c6);super.draw(recipe,slots,graphics,x,y);}
    @Override protected void drawRecipeExtras(RotaryFurnaceRecipes.Entry r,GuiGraphics graphics){var font=Minecraft.getInstance().font;int y=65;for(var note:List.of(Component.translatable("jei.hbm_m.rotary.steam",r.steamPerTick(),r.duration()),Component.translatable("jei.hbm_m.rotary.fuel"),Component.translatable("jei.hbm_m.rotary.cast")))for(var line:font.split(note,160)){graphics.drawString(font,line,3,y,0x404040,false);y+=12;}if(Boolean.getBoolean("hbm_m.clientSmoke")&&y>154)throw new AssertionError("Rotary JEI notes escape panel");}
}
