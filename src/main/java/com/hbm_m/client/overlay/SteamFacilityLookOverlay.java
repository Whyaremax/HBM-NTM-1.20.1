package com.hbm_m.client.overlay;

import com.hbm_m.blockentity.machines.MachineChungusBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Original no-GUI machines report the actual synchronized power and tank state at the crosshair. */
public final class SteamFacilityLookOverlay {
    private SteamFacilityLookOverlay() {}
    public static boolean smokeRendered;
    public static void render(GuiGraphics graphics, Level level, BlockPos controller) {
        var be = level.getBlockEntity(controller); var lines = new ArrayList<Component>();
        if (be instanceof MachinePoweredCondenserBlockEntity condenser) {
            lines.add(Component.translatable("gui.hbm_m.steam_facility.energy", condenser.getEnergyStored(), condenser.getMaxEnergyStored()));
            for (var tank : condenser.getTanks()) lines.add(Component.translatable("gui.hbm_m.steam_facility.fluid", tank.getTankType().getFluidType().getDescription(), tank.getFill(), tank.getMaxFill()));
        } else if (be instanceof MachineIndustrialTurbineBlockEntity turbine) {
            lines.add(Component.translatable("gui.hbm_m.steam_facility.energy", turbine.getEnergyStored(), turbine.getMaxEnergyStored()));
            lines.add(Component.translatable("gui.hbm_m.steam_facility.flywheel", turbine.getFlywheelEnergy(), turbine.getFlywheelMaxEnergy()));
            for (var tank : turbine.getAllTanks()) lines.add(Component.translatable("gui.hbm_m.steam_facility.fluid", tank.getTankType().getFluidType().getDescription(), tank.getFill(), tank.getMaxFill()));
        } else if (be instanceof MachineChungusBlockEntity turbine) {
            lines.add(Component.translatable(turbine.isOperational() ? "chat.hbm_m.chungus.on" : "chat.hbm_m.chungus.off"));
            lines.add(Component.translatable("gui.hbm_m.steam_facility.energy", turbine.getEnergyStored(), turbine.getMaxEnergyStored()));
            lines.add(Component.translatable("gui.hbm_m.steam_facility.flywheel", turbine.getFlywheelEnergy(), turbine.getFlywheelMaxEnergy()));
            lines.add(Component.translatable("gui.hbm_m.chungus.selected", turbine.getSelectedGrade().label()));
            if (turbine.isGradeSwitchPending()) lines.add(Component.translatable("gui.hbm_m.chungus.pending"));
            for (var tank : turbine.getAllTanks()) lines.add(Component.translatable("gui.hbm_m.steam_facility.fluid", tank.getTankType().getFluidType().getDescription(), tank.getFill(), tank.getMaxFill()));
        } else if (be instanceof MachineLargeTurbineBlockEntity turbine) {
            lines.add(Component.translatable("gui.hbm_m.steam_facility.energy", turbine.getEnergyStored(), turbine.getMaxEnergyStored()));
            for (var tank : turbine.getTanks()) lines.add(Component.translatable("gui.hbm_m.steam_facility.fluid", tank.getTankType().getFluidType().getDescription(), tank.getFill(), tank.getMaxFill()));
        } else if (be instanceof MachineSolarBoilerBlockEntity boiler) {
            lines.add(Component.translatable("gui.hbm_m.solar.heat", boiler.getHeatInput(), boiler.getActiveMirrorCount()));
            for (var tank : boiler.getTanks()) lines.add(Component.translatable("gui.hbm_m.steam_facility.fluid", tank.getTankType().getFluidType().getDescription(), tank.getFill(), tank.getMaxFill()));
        } else if (be instanceof MachineSolarMirrorsBlockEntity mirror) {
            lines.add(Component.translatable("gui.hbm_m.solar.mirror_heat", mirror.getHeatContribution()));
            var target = mirror.getTargetPos();
            if (target != null) lines.add(Component.translatable("gui.hbm_m.solar.target", target.getX(), target.getY(), target.getZ()));
            else lines.add(Component.translatable("message.hbm_m.solar_tool.select_first"));
        } else return;
        ILookOverlay.printGeneric(graphics, level.getBlockState(controller).getBlock().getName(), 0xffff00, 0x404000, lines);
        if (Boolean.getBoolean("hbm_m.clientSmoke")) smokeRendered = true;
    }
}
