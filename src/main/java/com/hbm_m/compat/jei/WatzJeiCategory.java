package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import java.util.Arrays;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
/** Original twelve kind-preserving irradiation/depletion entries, not a claim of direct reactor electricity. */
public final class WatzJeiCategory extends JeiGenericRecipeCategory<WatzFuelDefinition> {
    public static final RecipeType<WatzFuelDefinition> RECIPE_TYPE=RecipeType.create("hbm_m","watz",WatzFuelDefinition.class);
    private final IDrawable expanded;
    public WatzJeiCategory(IGuiHelper helper){super(helper,new ItemStack[]{new ItemStack(ModBlocks.WATZ_POWERPLANT.get())});expanded=helper.createBlankDrawable(JeiNeiTextures.RECIPE_WIDTH,140);}
    public static List<WatzFuelDefinition> recipes(){return Arrays.asList(WatzFuelDefinition.values());}
    @Override public RecipeType<WatzFuelDefinition> getRecipeType(){return RECIPE_TYPE;}
    @Override public Component getTitle(){return Component.translatable("jei.hbm_m.watz");}
    @Override public IDrawable getBackground(){return expanded;}
    @Override public int getHeight(){return 140;}
    @Override protected int getInputCount(WatzFuelDefinition recipe){return 1;}
    @Override protected int getOutputCount(WatzFuelDefinition recipe){return 1;}
    @Override protected boolean hasBlueprintTemplate(WatzFuelDefinition recipe){return false;}
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder,WatzFuelDefinition recipe,int offset){addItemSlot(builder,RecipeIngredientRole.INPUT,48,24).addItemStack(WatzPellets.stack(recipe,WatzPelletItem.State.FRESH,1));}
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder,WatzFuelDefinition recipe,int offset){addItemSlot(builder,RecipeIngredientRole.OUTPUT,120,24).addItemStack(WatzPellets.stack(recipe,WatzPelletItem.State.DEPLETED,1));}
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder,WatzFuelDefinition recipe,int offset){}
    @Override public void draw(WatzFuelDefinition recipe,IRecipeSlotsView slots,GuiGraphics graphics,double x,double y){background.draw(graphics,0,0);graphics.fill(0,65,getWidth(),getHeight(),0xffc6c6c6);super.draw(recipe,slots,graphics,x,y);}
    public static List<Component> notes(WatzFuelDefinition recipe){return List.of(Component.translatable("jei.hbm_m.watz.yield",JeiNeiRendering.formatShortNumber((long)recipe.yield())),Component.translatable("jei.hbm_m.watz.passive",recipe.passive()),Component.translatable("jei.hbm_m.watz.heat",recipe.heatEmission()),Component.translatable("jei.hbm_m.watz.no_fe"));}
    @Override protected void drawRecipeExtras(WatzFuelDefinition recipe,GuiGraphics graphics){var font=Minecraft.getInstance().font;int y=65;for(var note:notes(recipe))for(var line:font.split(note,getWidth()-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=12;}if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-3>getHeight())throw new AssertionError("WATZ JEI required notes escape category height");}
}
