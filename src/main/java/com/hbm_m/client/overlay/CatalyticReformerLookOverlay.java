package com.hbm_m.client.overlay;
import com.hbm_m.blockentity.machines.MachineCatalyticReformerBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
/** Explicit usability addition; original reformer used its actual four-gauge GUI, not a look HUD. */
public final class CatalyticReformerLookOverlay{
    private CatalyticReformerLookOverlay(){}public static boolean smokeRendered;public static int smokeFrames;
    public static void render(GuiGraphics g,Level level,BlockPos core){if(net.minecraft.client.Minecraft.getInstance().screen!=null)return;if(!(level.getBlockEntity(core) instanceof MachineCatalyticReformerBlockEntity be))return;var lines=new java.util.ArrayList<Component>();lines.add(Component.translatable("gui.hbm_m.catalytic_reformer.energy",be.getEnergyStored(),be.getMaxEnergyStored()));var tanks=be.getAllTanks();for(int i=0;i<4;i++)lines.add(Component.translatable("gui.hbm_m.cracking_tower.tank",i==0?"→":"←",tanks[i].getTankType().getFluidType().getDescription(),tanks[i].getFill(),tanks[i].getMaxFill()));ILookOverlay.printGeneric(g,Component.translatable("gui.hbm_m.catalytic_reformer.short_title"),0xffff00,0x404000,IcfLookOverlay.bounded(net.minecraft.client.Minecraft.getInstance(),lines));if(Boolean.getBoolean("hbm_m.clientSmoke")){smokeRendered=true;smokeFrames++;}}
}
