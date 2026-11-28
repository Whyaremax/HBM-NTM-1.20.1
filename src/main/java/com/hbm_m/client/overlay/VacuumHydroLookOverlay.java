package com.hbm_m.client.overlay;

import com.hbm_m.blockentity.machines.*;
import com.hbm_m.main.MainRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/** Explicit Oil-only usability HUD; all metrics fit above the vanilla survival HUD. */
public final class VacuumHydroLookOverlay {
    public static final int RESERVED_BOTTOM=60;
    public static int smokeFrames;
    public static boolean vacuumRendered,hydroRendered;
    private static boolean vacuumBoundsLogged,hydroBoundsLogged;
    private VacuumHydroLookOverlay(){}

    public record Layout(int x,int titleY,int bodyY,int bottom,int maximumWidth,
            List<FormattedCharSequence> title,List<FormattedCharSequence> rows) {
        public Layout { title=List.copyOf(title);rows=List.copyOf(rows); }
    }

    /** Uses the actual font, right-side anchor and complete wrapped strings; no metrics are elided. */
    public static Layout layout(Minecraft client,Component title,List<Component> raw,int width,int height){
        int x=width/2+8,maximumWidth=width-x-4;
        var heading=client.font.split(title,maximumWidth);
        var lines=new ArrayList<FormattedCharSequence>();
        for(var line:raw)lines.addAll(client.font.split(line,maximumWidth));
        int bodyHeight=lines.isEmpty()?0:(lines.size()-1)*10+client.font.lineHeight;
        int bodyY=Math.min(height/2,height-RESERVED_BOTTOM-bodyHeight);
        int titleY=bodyY-heading.size()*10;
        return new Layout(x,titleY,bodyY,bodyY+bodyHeight,maximumWidth,heading,lines);
    }

    public static void checkBounds(Minecraft client,Layout layout,int width,int height){
        if(layout.x()<0||layout.titleY()<2||layout.bottom()>height-RESERVED_BOTTOM)
            throw new AssertionError("Oil HUD title/metrics escape reserved survival viewport: "+layout+" viewport="+width+"x"+height);
        for(var line:layout.title())if(client.font.width(line)>layout.maximumWidth())
            throw new AssertionError("Oil HUD title escapes right viewport");
        for(var line:layout.rows())if(client.font.width(line)>layout.maximumWidth())
            throw new AssertionError("Oil HUD metric escapes right viewport");
        if(layout.x()+layout.maximumWidth()>width-4)
            throw new AssertionError("Oil HUD actual right anchor escapes viewport");
    }

    public static void resetSmoke(){
        smokeFrames=0;vacuumRendered=hydroRendered=vacuumBoundsLogged=hydroBoundsLogged=false;
    }

    public static void render(GuiGraphics graphics,Level level,BlockPos pos){
        var client=Minecraft.getInstance();
        if(client.screen!=null||!client.options.getCameraType().isFirstPerson()||client.options.hideGui
                ||client.gameMode!=null&&client.gameMode.getPlayerMode()==GameType.SPECTATOR)return;
        var be=level.getBlockEntity(pos);
        com.hbm_m.inventory.fluid.tank.FluidTank[] tanks;
        long energy,max;String key;boolean vacuum;
        if(be instanceof MachineVacuumDistillBlockEntity machine){
            tanks=machine.getAllTanks();energy=machine.getEnergyStored();max=machine.getMaxEnergyStored();key="vacuum_distill";vacuum=true;
        }else if(be instanceof MachineHydrotreaterBlockEntity machine){
            tanks=machine.getAllTanks();energy=machine.getEnergyStored();max=machine.getMaxEnergyStored();key="hydrotreater";vacuum=false;
        }else return;
        var raw=new ArrayList<Component>();
        raw.add(Component.translatable("gui.hbm_m.oil_processing.energy",energy,max));
        for(var tank:tanks)raw.add(Component.literal(tank.getTankType().getFluidType().getDescription().getString()+": ")
                .append(Component.translatable("gui.hbm_m.oil_processing.fluid",tank.getFill(),tank.getMaxFill(),tank.getPressure())));
        int width=client.getWindow().getGuiScaledWidth(),height=client.getWindow().getGuiScaledHeight();
        var layout=layout(client,Component.translatable("container.hbm_m."+key),raw,width,height);
        if(Boolean.getBoolean("hbm_m.clientSmoke"))checkBounds(client,layout,width,height);
        int y=layout.titleY();
        for(var line:layout.title()){
            graphics.drawString(client.font,line,layout.x()+1,y+1,0x404000,false);
            graphics.drawString(client.font,line,layout.x(),y,0xffff00,false);y+=10;
        }
        y=layout.bodyY();
        for(var line:layout.rows()){graphics.drawString(client.font,line,layout.x(),y,0xffffff,true);y+=10;}
        if(Boolean.getBoolean("hbm_m.clientSmoke")){
            smokeFrames++;
            if(vacuum)vacuumRendered=true;else hydroRendered=true;
            if(vacuum?!vacuumBoundsLogged:!hydroBoundsLogged){
                if(vacuum)vacuumBoundsLogged=true;else hydroBoundsLogged=true;
                MainRegistry.LOGGER.info("HBM_OIL_HUD_BOUNDS_PASS kind={} x={} titleY={} bodyY={} bottom={} maximumBottom={} rows={} reservedBottom60=true actualDraw=true",
                        key,layout.x(),layout.titleY(),layout.bodyY(),layout.bottom(),height-RESERVED_BOTTOM,layout.rows().size());
            }
        }
    }
}
