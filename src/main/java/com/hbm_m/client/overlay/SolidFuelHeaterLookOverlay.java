package com.hbm_m.client.overlay;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
/** Source heaters have a GUI; this HUD is only an explicit modern legacy/unknown-state recovery warning. */
public final class SolidFuelHeaterLookOverlay {
    public static BlockPos smokeCore;
    public static int smokeFrames;
    private SolidFuelHeaterLookOverlay(){}
    public static void render(GuiGraphics graphics,Level level,BlockPos core){
        var client=Minecraft.getInstance();if(client.screen!=null||client.options.hideGui||!client.options.getCameraType().isFirstPerson()
                ||!(level.getBlockEntity(core) instanceof SolidFuelHeaterBlockEntity be)||!be.isLegacyRecoveryMode()&&be.isProcessingStateValid())return;
        int x=client.getWindow().getGuiScaledWidth()/2+8,y=client.getWindow().getGuiScaledHeight()/2;
        int width=client.getWindow().getGuiScaledWidth()-x-4;
        var title=be.getDisplayName();graphics.drawString(client.font,title,x,y-10,0xffff00,false);
        var warning=Component.translatable(be.isProcessingStateValid()?"gui.hbm_m.solid_fuel_heater.recovery":"gui.hbm_m.solid_fuel_heater.unknown_state");
        for(var line:client.font.split(warning,width)){graphics.drawString(client.font,line,x,y,0xffaa00,true);y+=10;}
        if(Boolean.getBoolean("hbm_m.clientSmoke")){if(client.font.width(title)>width||y-10+client.font.lineHeight>client.getWindow().getGuiScaledHeight()-2)throw new AssertionError("Solid heater recovery HUD escapedviewport");smokeCore=core.immutable();smokeFrames++;}
    }
}
