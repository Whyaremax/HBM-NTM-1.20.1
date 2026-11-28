package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBreederBlockEntity;
import com.hbm_m.recipe.FusionBreederRecipes;
import java.util.ArrayList;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
/** Source rows with a neutron-work threshold, not fictitious FE or fixed processing time. */
public final class FusionBreederJeiCategory implements IRecipeCategory<FusionBreederJeiCategory.Display>{
    public record Display(ResourceLocation id,Ingredient itemInput,ItemStack itemOutput,Fluid fluidInput,int inputAmount,Fluid fluidOutput,int outputAmount){public Display{itemOutput=itemOutput.copy();}@Override public ItemStack itemOutput(){return itemOutput.copy();}}
    public static final RecipeType<Display> RECIPE_TYPE=RecipeType.create("hbm_m","fusion_breeder",Display.class);
    public static final int HEIGHT=140;
    public static final List<String> NOTE_KEYS=List.of("jei.hbm_m.fusion_breeder.live","jei.hbm_m.fusion_breeder.priority","jei.hbm_m.fusion_breeder.recovery","jei.hbm_m.fusion_breeder.reset");
    private final IDrawable background,icon;
    public FusionBreederJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(166,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.BREEDER_FUSION.get()));}
    public static List<Display> recipes(){var rows=new ArrayList<Display>();for(var row:FusionBreederRecipes.solids()){var inputs=FusionBreederRecipes.boundInputs(row);if(!inputs.isEmpty())rows.add(new Display(row.id(),Ingredient.of(inputs.toArray(ItemStack[]::new)),row.itemOutput(),Fluids.EMPTY,0,row.fluidOutput(),row.fluidAmount()));}for(var row:FusionBreederRecipes.liquids())rows.add(new Display(row.id(),Ingredient.EMPTY,ItemStack.EMPTY,row.input(),row.inputAmount(),row.output(),row.outputAmount()));return List.copyOf(rows);}
    @Override public RecipeType<Display> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return ModBlocks.BREEDER_FUSION.get().getName();}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,Display row,IFocusGroup focuses){if(row.itemInput.getItems().length>0)builder.addSlot(RecipeIngredientRole.INPUT,18,12).addIngredients(row.itemInput);if(row.inputAmount>0)fluid(builder,RecipeIngredientRole.INPUT,18,row.fluidInput,row.inputAmount);if(!row.itemOutput.isEmpty())builder.addSlot(RecipeIngredientRole.OUTPUT,118,12).addItemStack(row.itemOutput());if(row.outputAmount>0)fluid(builder,RecipeIngredientRole.OUTPUT,140,row.fluidOutput,row.outputAmount);}
    private static void fluid(IRecipeLayoutBuilder builder,RecipeIngredientRole role,int x,Fluid fluid,int amount){builder.addSlot(role,x,12).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new FluidStack(fluid,amount));}
    @Override public void draw(Display row,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){var font=Minecraft.getInstance().font;graphics.drawString(font,"→",82,16,0x404040,false);int y=36;y=note(graphics,Component.translatable("jei.hbm_m.fusion_breeder.work",(int)MachineFusionBreederBlockEntity.CAPACITY),y);for(var key:NOTE_KEYS)y=note(graphics,Component.translatable(key),y);if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("Fusion breeder required notes escape JEI canvas");}
    private static int note(GuiGraphics graphics,Component value,int y){var font=Minecraft.getInstance().font;for(var line:font.split(value,160)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}return y;}
}
