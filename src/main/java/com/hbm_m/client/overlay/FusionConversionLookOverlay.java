package com.hbm_m.client.overlay;
import com.hbm_m.blockentity.machines.fusion.MachineFusionMhdtBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.util.EnergyFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
/** Physical MHD overlay reports measured production, never a fictitious recipe/heat bank. */
public final class FusionConversionLookOverlay{
    private FusionConversionLookOverlay(){}public static boolean smokeRendered;
    public static void render(GuiGraphics graphics,Level level,BlockPos controller){if(!(level.getBlockEntity(controller) instanceof MachineFusionMhdtBlockEntity be))return;var lines=new java.util.ArrayList<Component>();lines.add(Component.translatable("gui.hbm_m.fusion_mhdt.plasma",EnergyFormatter.format(be.getPlasmaEnergySync()),EnergyFormatter.format(be.getMinimumPlasma())));lines.add(Component.translatable("gui.hbm_m.fusion_mhdt.generated",EnergyFormatter.format(be.getLastGeneratedPower())));lines.add(Component.translatable("gui.hbm_m.fusion_mhdt.stored",be.getEnergyStored(),be.getMaxEnergyStored()));for(var tank:be.getTanks())lines.add(Component.translatable("gui.hbm_m.fusion.fluid",FluidType.forFluid(tank.getTankType()).getLocalizedName(),tank.getFill(),tank.getMaxFill()));if(be.getPlasmaEnergySync()>0&&!be.hasMinimumPlasma())lines.add(Component.translatable("gui.hbm_m.fusion_mhdt.low_plasma").withStyle(net.minecraft.ChatFormatting.GOLD));if(!be.isCool())lines.add(Component.translatable("gui.hbm_m.fusion_mhdt.cooling").withStyle(net.minecraft.ChatFormatting.RED));if(be.isRecoveryPaused())lines.add(Component.translatable("gui.hbm_m.fusion.recovery_state",Component.translatable("gui.yes")));ILookOverlay.printGeneric(graphics,level.getBlockState(controller).getBlock().getName(),0xffff00,0x404000,lines);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeRendered=true;}
}
