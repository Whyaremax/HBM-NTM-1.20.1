package com.hbm_m.client.overlay;
import com.hbm_m.blockentity.machines.icf.IcfLaserPartBlockEntity;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
/** Original laser HUD, including physical assembled-port forwarding; it is not a fictitious laser GUI. */
public final class IcfLookOverlay{
    public static boolean smokeRendered;private IcfLookOverlay(){}
    public static void printLaser(List<Component> lines,MachineIcfControllerBlockEntity be){lines.add(Component.translatable("gui.hbm_m.icf_laser.energy",be.getEnergyStored(),be.getMaxEnergyStored()));lines.add(Component.translatable("gui.hbm_m.icf_laser.power",be.getBeamPower(),be.getLaserLength()));lines.add(Component.translatable("gui.hbm_m.icf_laser.cells_emitters",be.getCellCount(),be.getEmitterCount()));lines.add(Component.translatable("gui.hbm_m.icf_laser.capacitors_turbos",be.getCapacitorCount(),be.getTurbochargerCount()));lines.add(Component.translatable("gui.hbm_m.icf_laser.assembled",Component.translatable(be.isAssembled()?"gui.yes":"gui.no")));if(be.isRecoveryPaused())lines.add(Component.translatable("gui.hbm_m.icf_laser.paused"));}
    public static void renderLaser(GuiGraphics graphics,Level level,BlockPos at){var block=level.getBlockEntity(at);BlockPos core=block instanceof IcfLaserPartBlockEntity part?part.getControllerPos():at;if(core==null||!level.hasChunkAt(core)||!(level.getBlockEntity(core) instanceof MachineIcfControllerBlockEntity be))return;var lines=new java.util.ArrayList<Component>();printLaser(lines,be);ILookOverlay.printGeneric(graphics,be.getBlockState().getBlock().getName(),0xffff00,0x404000,bounded(net.minecraft.client.Minecraft.getInstance(),lines));if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeRendered=true;}
    /** Preserve every metric: wrap against the real right-hand HUD anchor, rather than drawing beyond the viewport. */
    public static List<Component> bounded(net.minecraft.client.Minecraft client,List<Component> raw){int width=client.getWindow().getGuiScaledWidth()-(client.getWindow().getGuiScaledWidth()/2+8)-4;var result=new java.util.ArrayList<Component>();for(var line:raw)for(var part:client.font.getSplitter().splitLines(line,width,net.minecraft.network.chat.Style.EMPTY))result.add(Component.literal(part.getString()));if(Boolean.getBoolean("hbm_m.clientSmoke")){for(var line:result)if(client.font.width(line)>width)throw new AssertionError("ICF laser HUD exceeds actual right viewport edge");if(client.getWindow().getGuiScaledHeight()/2+Math.max(0,result.size()-1)*10+client.font.lineHeight>client.getWindow().getGuiScaledHeight()-2)throw new AssertionError("ICF laser HUD exceeds actual bottom viewport edge");}return result;}
}
