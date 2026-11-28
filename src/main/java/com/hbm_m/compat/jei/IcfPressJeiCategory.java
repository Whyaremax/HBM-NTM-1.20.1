package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.gui.PlasmaForgeGuiRendering;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.IcfFuel;
import com.hbm_m.recipe.IcfPressRecipes;
import java.util.List;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
/** Two genuine distinct components and one capsule; source press is passive, not a fabricated FE recipe. */
public final class IcfPressJeiCategory implements IRecipeCategory<IcfPressRecipes.Entry>{
    public static final RecipeType<IcfPressRecipes.Entry> RECIPE_TYPE=RecipeType.create("hbm_m","icf_press",IcfPressRecipes.Entry.class);
    public static final int WIDTH=190,HEIGHT=140;public static final List<String> NOTES=List.of("jei.hbm_m.icf.press.distinct","jei.hbm_m.icf.press.amount","jei.hbm_m.icf.press.passive","jei.hbm_m.icf.press.priority");
    private final IDrawable background,icon;
    public IcfPressJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(WIDTH,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.MACHINE_ICF_PRESS.get()));}
    public static List<ItemStack> solidInputs(IcfFuel fuel){return PlasmaForgeGuiRendering.bound(IcfPressRecipes.solidInputs(fuel)).stream().filter(stack->IcfPressRecipes.fuelForSolid(stack)==fuel).toList();}
    private static boolean bound(IcfFuel fuel){return IcfPressRecipes.fluidForFuel(fuel)!=null||!solidInputs(fuel).isEmpty();}
    public static List<IcfPressRecipes.Entry> recipes(){return IcfPressRecipes.all().stream().filter(row->bound(row.primary())&&bound(row.secondary())).toList();}
    @Override public RecipeType<IcfPressRecipes.Entry> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return Component.translatable("container.hbm_m.icf_press");}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,IcfPressRecipes.Entry row,IFocusGroup focuses){builder.addSlot(RecipeIngredientRole.INPUT,82,6).addItemStack(new ItemStack(ModItems.ICF_PELLET_EMPTY.get()));input(builder,row.primary(),44);input(builder,row.secondary(),120);builder.addSlot(RecipeIngredientRole.OUTPUT,82,58).addItemStack(row.output());if(row.muon())builder.addSlot(RecipeIngredientRole.CATALYST,8,6).addItemStack(new ItemStack(ModItems.PARTICLE_MUON.get()));}
    private static void input(IRecipeLayoutBuilder builder,IcfFuel fuel,int x){var fluid=IcfPressRecipes.fluidForFuel(fuel);var slot=builder.addSlot(RecipeIngredientRole.INPUT,x,32);if(fluid!=null)slot.setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new FluidStack(fluid,IcfPressRecipes.FLUID_PER_COMPONENT));else slot.addItemStacks(solidInputs(fuel));}
    @Override public void draw(IcfPressRecipes.Entry row,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){IcfJeiClientSmoke.rendered("1");var font=Minecraft.getInstance().font;graphics.drawString(font,"+",87,35,0x404040,false);int y=82;for(var key:NOTES)y=note(graphics,Component.translatable(key),y);if(row.muon())y=note(graphics,Component.translatable("jei.hbm_m.icf.press.muon",IcfPressRecipes.MUON_CREDIT),y);if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("ICF press notes escape actual JEI canvas");}
    private static int note(GuiGraphics graphics,Component text,int y){var font=Minecraft.getInstance().font;for(var line:font.split(text,WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}return y;}
}
