package com.hbm_m.client.gui;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.recipe.PlasmaForgeRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
/** Canonical recipe previews never expose Forge's synthetic empty-tag barrier. */
public final class PlasmaForgeGuiRendering{
    private PlasmaForgeGuiRendering(){}
    public static List<ItemStack> bound(net.minecraft.world.item.crafting.Ingredient ingredient){var items=new ArrayList<ItemStack>();for(var stack:ingredient.getItems())if(!stack.isEmpty()&&!stack.is(Items.BARRIER)&&ingredient.test(stack))items.add(stack.copy());return List.copyOf(items);}
    public static List<Component> tooltip(PlasmaForgeRecipe recipe){var lines=new ArrayList<Component>();lines.add(recipe.getOutput().getHoverName());lines.add(Component.translatable("gui.hbm_m.plasma_forge.ignition",recipe.getIgnitionPlasma()));lines.add(Component.translatable("gui.hbm_m.plasma_forge.cost",recipe.getDuration(),recipe.getPowerConsumption()));for(var input:recipe.getItemInputs()){var stacks=bound(input.ingredient());if(!stacks.isEmpty())lines.add(Component.literal(input.count()+" × ").append(stacks.get(0).getHoverName()));}var fluid=recipe.getFluidInput();if(fluid!=null)lines.add(Component.translatable("gui.hbm_m.plasma_forge.fluid",fluid.amount(),FluidType.forFluid(fluid.fluid()).getLocalizedName(),fluid.pressure()));if(recipe.getBlueprintPool()!=null)lines.add(Component.translatable("gui.hbm_m.plasma_forge.blueprint",recipe.getBlueprintPool()));return lines;}
}
