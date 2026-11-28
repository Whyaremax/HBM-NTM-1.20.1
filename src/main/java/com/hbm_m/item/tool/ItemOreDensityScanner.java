package com.hbm_m.item.tool;

import com.hbm_m.worldgen.BedrockOreDensity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;

/**
 * 1:1-Aequivalent zu {@code ItemOreDensityScanner} aus dem 1.7.10-Original: zeigt alle 5 Ticks
 * die Bedrock-Erz-Dichte jeder der 6 Kategorien an der Spielerposition als Actionbar-Text an,
 * plus den daraus resultierenden Gesamt-Tier und das benoetigte Bohr-Fluid (siehe
 * {@link BedrockOreDensity}).
 */
public class ItemOreDensityScanner extends Item {

    public record Reading(java.util.List<Double> densities,double total,int tier,net.minecraft.world.level.material.Fluid fluid,int fluidAmount){
        public Reading{densities=java.util.List.copyOf(densities);}
        public double density(BedrockOreDensity.Type type){return densities.get(type.ordinal());}
    }
    /** Same immutable server reading used by the HUD, source generator and audit tests. */
    public static Reading readAt(int x,int z){
        var densities=new java.util.ArrayList<Double>();double total=0;
        for(var type:BedrockOreDensity.Type.values()){double value=BedrockOreDensity.getDensity(x,z,type);densities.add(value);total+=value;}
        total/=BedrockOreDensity.Type.values().length;
        return new Reading(densities,total,BedrockOreDensity.getTier(total),BedrockOreDensity.getBoreFluid(total),BedrockOreDensity.getBoreFluidAmountMb(total));
    }

    public ItemOreDensityScanner(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (level.getGameTime() % 5 != 0) return;

        int x = player.getBlockX();
        int z = player.getBlockZ();
        var reading=readAt(x,z);

        StringBuilder line = new StringBuilder();
        for (BedrockOreDensity.Type type : BedrockOreDensity.Type.values()) {
            double density = reading.density(type);
            line.append(typeLabel(type)).append(": ").append(formatDensity(density)).append("  ");
        }

        int tier = reading.tier();
        int fluidAmount = reading.fluidAmount();
        String fluidName = fluidAmount <= 0 ? "none"
                : net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(reading.fluid()).getPath();

        line.append(ChatFormatting.YELLOW).append("Tier ").append(tier);
        if (fluidAmount > 0) {
            line.append(" - ").append(fluidAmount).append("mB ").append(fluidName);
        }

        player.displayClientMessage(Component.literal(line.toString()), true);
    }

    private static String typeLabel(BedrockOreDensity.Type type) {
        return switch (type) {
            case LIGHT -> "Light";
            case HEAVY -> "Heavy";
            case RARE -> "Rare";
            case ACTINIDE -> "Actinide";
            case NONMETAL -> "NonMetal";
            case CRYSTAL -> "Crystal";
        };
    }

    private static String formatDensity(double density) {
        ChatFormatting color;
        if (density <= 0.1) color = ChatFormatting.DARK_RED;
        else if (density <= 0.35) color = ChatFormatting.RED;
        else if (density <= 0.75) color = ChatFormatting.GOLD;
        else if (density >= 1.9) color = ChatFormatting.AQUA;
        else if (density >= 1.65) color = ChatFormatting.BLUE;
        else if (density >= 1.25) color = ChatFormatting.GREEN;
        else color = ChatFormatting.YELLOW;
        return color + String.valueOf((int) (density * 100) / 100D) + ChatFormatting.RESET;
    }
}
