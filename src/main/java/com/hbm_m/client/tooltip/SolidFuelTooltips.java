package com.hbm_m.client.tooltip;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;import com.hbm_m.item.ModItems;import net.minecraft.ChatFormatting;import net.minecraft.network.chat.Component;import net.minecraft.world.item.ItemStack;import net.minecraft.world.item.crafting.RecipeType;import net.minecraftforge.common.ForgeHooks;
/** Display actual consumer contracts, not inferred heat from compatibility tags or forged item NBT. */
public final class SolidFuelTooltips{
 private SolidFuelTooltips(){}
 public static void append(ItemStack stack,java.util.List<Component> lines){if(!stack.is(ModItems.SOLID_FUEL.get())&&!stack.is(ModItems.SOLID_FUEL_BF.get()))return;int furnace=ForgeHooks.getBurnTime(stack,RecipeType.SMELTING);lines.add(Component.translatable("tooltip.hbm_m.solid_fuel.furnace",furnace,furnace/200).withStyle(ChatFormatting.GRAY));lines.add(Component.translatable("tooltip.hbm_m.solid_fuel.rotary",MachineRotaryFurnaceBlockEntity.fuelTicks(stack),MachineRotaryFurnaceBlockEntity.fuelHeat(stack)).withStyle(ChatFormatting.GRAY));}
}
