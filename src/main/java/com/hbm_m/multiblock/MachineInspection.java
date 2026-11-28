package com.hbm_m.multiblock;

import com.hbm_m.api.fluids.IFluidUserMK2;
import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.block.machines.icf.IcfVesselComponentBlock;
import com.hbm_m.blockentity.ExternalMachineBlockEntity;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.fusion.FusionComponentBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineIterBlockEntity;
import com.hbm_m.blockentity.machines.icf.IcfComponentBlockEntity;
import com.hbm_m.blockentity.machines.icf.IcfLaserPartBlockEntity;
import com.hbm_m.blockentity.machines.icf.MachineIcfBlockEntity;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRPartBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzComponentBlockEntity;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IMultiblockPart;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.jetbrains.annotations.Nullable;

/** Read-only machine information shared by the crosshair HUD and inspection plugins. */
public final class MachineInspection {
    private MachineInspection() {}

    public static @Nullable BlockEntity target(Level level, BlockPos position) {
        if (!level.hasChunkAt(position)) return null;
        BlockEntity part = level.getBlockEntity(position);
        if (part == null || part.isRemoved()) return null;

        BlockEntity controller;
        if (part instanceof FusionComponentBlockEntity torus) {
            controller = part.getBlockState().getValue(FusionComponentBlock.ASSEMBLED) ? torus.reactor() : null;
        } else if (part instanceof IcfComponentBlockEntity vessel) {
            controller = part.getBlockState().getValue(IcfVesselComponentBlock.ASSEMBLED) ? vessel.reactor() : null;
        } else if (part instanceof PWRPartBlockEntity vessel) {
            if (level.isClientSide) {
                controller = loaded(level, vessel.getControllerPos());
                if (!(controller instanceof PWRControllerBlockEntity pwr) || !pwr.assembled) return null;
            } else {
                controller = vessel.getOwner();
            }
        } else if (part instanceof WatzComponentBlockEntity watz) {
            var owner = watz.getController();
            controller = owner != null && owner.isAssembled() ? owner : null;
        } else if (part instanceof IcfLaserPartBlockEntity laser) {
            controller = loaded(level, laser.getControllerPos());
            if (!(controller instanceof MachineIcfControllerBlockEntity owner) || !owner.isAssembled()
                    || !level.isClientSide && !owner.ownsPosition(position, laser.originalKind())) return null;
        } else if (part instanceof IMultiblockPart) {
            BlockPos owner = MultiblockInteractionHelper.resolveControllerPos(level, position);
            controller = owner.equals(position) ? null : loaded(level, owner);
        } else {
            controller = part instanceof MachineFusionTorusBlockEntity || part instanceof MachineIcfBlockEntity
                    || part instanceof PWRControllerBlockEntity || part instanceof MachineWatzPowerplantBlockEntity
                    || part instanceof MachineIterBlockEntity ? part : null;
        }
        return controller == null || controller.isRemoved() ? null : controller;
    }

    private static @Nullable BlockEntity loaded(Level level, @Nullable BlockPos position) {
        return position != null && level.hasChunkAt(position) ? level.getBlockEntity(position) : null;
    }

    public static List<Component> telemetry(BlockEntity machine) {
        List<Component> lines = new ArrayList<>();
        if (machine instanceof MachineFusionTorusBlockEntity torus) {
            lines.add(running(torus.isActive()));
            lines.add(Component.translatable("gui.hbm_m.fusion.thermal", Long.toString(torus.getPlasmaEnergy())));
        } else if (machine instanceof MachineIcfBlockEntity icf) {
            lines.add(running(icf.isActive()));
            lines.add(Component.translatable("gui.hbm_m.icf.heat", Long.toString(icf.getHeat()),
                    Long.toString(icf.getMaxHeat())));
        } else if (machine instanceof PWRControllerBlockEntity pwr) {
            lines.add(Component.translatable("gui.hbm_m.pwr.heat", Long.toString(pwr.coreHeat),
                    Long.toString(pwr.coreHeatCapacity), Long.toString(pwr.hullHeat)));
            lines.add(Component.translatable("gui.hbm_m.pwr.flux", Double.toString(pwr.flux)));
        } else if (machine instanceof MachineIterBlockEntity iter) {
            lines.add(running(iter.isRunning()));
        }
        return lines;
    }

    public static @Nullable Component energy(BlockEntity machine) {
        if (machine instanceof IEnergyReceiver receiver) return energy(receiver.getEnergyStored(), receiver.getMaxEnergyStored());
        if (machine instanceof IEnergyProvider provider) return energy(provider.getEnergyStored(), provider.getMaxEnergyStored());
        return null;
    }

    private static @Nullable Component energy(long stored, long capacity) {
        return capacity > 0 ? Component.translatable("hud.hbm_m.machine_energy", Long.toString(stored), Long.toString(capacity)) : null;
    }

    public static List<Component> fluids(BlockEntity machine) {
        FluidTank[] tanks = machine instanceof IFluidUserMK2 user ? user.getAllTanks()
                : machine instanceof PWRControllerBlockEntity pwr ? pwr.getTanks() : FluidTank.EMPTY_ARRAY;
        List<Component> lines = new ArrayList<>();
        for (var tank : tanks) {
            var fluid = tank.isEmpty() ? tank.getTankType() : tank.getStoredFluid();
            if (fluid == net.minecraft.world.level.material.Fluids.EMPTY || fluid == com.hbm_m.inventory.fluid.ModFluids.NONE.getSource()) continue;
            lines.add(Component.translatable("gui.hbm_m.fusion.fluid", fluid.getFluidType().getDescription(),
                    Integer.toString(tank.getFill()), Integer.toString(tank.getMaxFill())));
        }
        return lines;
    }

    public static List<Component> items(BlockEntity machine) {
        var handler = ExternalMachineBlockEntity.machineCapability(machine, ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        if (handler == null) return List.of();
        List<Component> lines = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots() && lines.size() < 6; slot++) {
            var stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) lines.add(Component.translatable("hud.hbm_m.machine_item",
                    Integer.toString(stack.getCount()), stack.getItem().getDescription()));
        }
        return lines;
    }

    private static Component running(boolean active) {
        return Component.translatable(active ? "hud.hbm_m.machine_running" : "hud.hbm_m.machine_idle");
    }
}
