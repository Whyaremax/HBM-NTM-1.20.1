package com.hbm_m.client.overlay;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBoilerBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionCollectorBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionCouplerBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.inventory.fluid.FluidType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
/** Original no-GUI fusion extraction equipment reports real loaded endpoint state at physical parts. */
public final class FusionLookOverlay {
    private FusionLookOverlay(){}public static boolean smokeRendered;
    public static void render(GuiGraphics graphics,Level level,BlockPos controller){var be=level.getBlockEntity(controller);var lines=new java.util.ArrayList<Component>();if(be instanceof MachineFusionBoilerBlockEntity boiler){lines.add(Component.translatable("gui.hbm_m.fusion.thermal",boiler.getPlasmaEnergySync()));for(var tank:boiler.getTanks())lines.add(Component.translatable("gui.hbm_m.fusion.fluid",FluidType.forFluid(tank.getTankType()).getLocalizedName(),tank.getFill(),tank.getMaxFill()));}else if(be instanceof MachineFusionCollectorBlockEntity collector)lines.add(Component.translatable("gui.hbm_m.fusion.connected",collector.isConnected()?Component.translatable("gui.yes"):Component.translatable("gui.no")));else if(be instanceof MachineFusionCouplerBlockEntity coupler)lines.add(Component.translatable("gui.hbm_m.fusion.connected",coupler.isConnected()?Component.translatable("gui.yes"):Component.translatable("gui.no")));else return;ILookOverlay.printGeneric(graphics,level.getBlockState(controller).getBlock().getName(),0xffff00,0x404000,lines);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeRendered=true;}
}
