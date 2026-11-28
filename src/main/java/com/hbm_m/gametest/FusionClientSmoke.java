package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.client.model.FusionAssetChecks;
import com.hbm_m.client.overlay.FusionLookOverlay;
import com.hbm_m.client.render.implementations.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.*;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tool.BlowtorchItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ClientSoundManager;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Real input, original construction and finite, paid fusion; no synthetic thermal or game clock. */
public final class FusionClientSmoke {
    private static int phase,ticks,after,selected,placement,steamStage;
    private static BlockPos core,kly,boiler,turbine,condenser;
    private static Vec3 returnPos;private static float yaw,pitch;private static boolean gravity;
    private static final ItemStack[] previous=new ItemStack[36];
    private static final AtomicBoolean ready=new AtomicBoolean(),done=new AtomicBoolean();
    private static final java.util.concurrent.atomic.AtomicInteger selectorFrames=new java.util.concurrent.atomic.AtomicInteger();
    private static final java.util.function.Consumer<net.minecraftforge.client.event.ScreenEvent.Render.Post> SELECTOR_RENDER_PROBE=event->{if(event.getScreen() instanceof GUIFusionRecipeSelector)selectorFrames.incrementAndGet();};
    private static final AtomicLong suppliedFe=new AtomicLong(),suppliedAir=new AtomicLong();
    private static volatile boolean supply;
    private static volatile double pausedProgress,pausedBonus;
    private static volatile long pausedEnergy;
    private static final ResourceLocation DO=ResourceLocation.fromNamespaceAndPath("hbm_m","fusion/do");
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private FusionClientSmoke(){}

    public static boolean verify(Minecraft client){
        if(phase==99)return true;
        if(++ticks>1900)throw new AssertionError("Fusion client timeout phase="+phase+" placement="+placement+" screen="+client.screen+" FE="+suppliedFe+" AIR="+suppliedAir+" hit="+client.hitResult);
        var server=client.getSingleplayerServer();if(server==null||client.level==null||client.player==null)return false;
        var uuid=client.player.getUUID();
        if(supply)server.execute(()->{var level=server.getPlayerList().getPlayer(uuid).serverLevel();var t=(MachineFusionTorusBlockEntity)level.getBlockEntity(core);if(t.getInventory().getStackInSlot(2).getCount()>=64){supply=false;return;}var e=level.getBlockEntity(kly.west(2)).getCapability(ForgeCapabilities.ENERGY,Direction.WEST).orElseThrow(AssertionError::new);var air=fluid(level,kly.east(2),Direction.EAST);int accepted=e.receiveEnergy((int)Math.min(1000000,75000000-suppliedFe.get()),false);suppliedFe.addAndGet(accepted);suppliedAir.addAndGet(air.fill(new FluidStack(ModFluids.AIR.getSource(),(int)Math.min(10000,750000-suppliedAir.get())),EXECUTE));});
        if(phase==0){
            require(client.gameMode!=null&&client.gameMode.getPlayerMode()==GameType.SURVIVAL,"Fusion construction evidence requires an actual Survival client, without changing player mode");
            phase=1;after=ticks+25;client.setScreen(null);FusionTorusRenderer.resetSmoke();FusionKlystronRenderer.resetSmoke();net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SELECTOR_RENDER_PROBE);
            returnPos=client.player.position();yaw=client.player.getYRot();pitch=client.player.getXRot();selected=client.player.getInventory().selected;
            core=client.player.blockPosition().offset(320,16,-320);kly=core.north(12);boiler=core.east(12);turbine=core.offset(24,0,8);condenser=turbine.south(6);
            server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var l=p.serverLevel();require(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"Fusion construction server is not in Survival");p.closeContainer();gravity=p.isNoGravity();p.setNoGravity(true);for(int i=0;i<36;i++){previous[i]=p.getInventory().getItem(i).copy();p.getInventory().setItem(i,ItemStack.EMPTY);}for(int x=-24;x<=30;x++)for(int z=-23;z<=22;z++)for(int y=-1;y<=7;y++)l.setBlockAndUpdate(core.offset(x,y,z),(y==-1?Blocks.STONE_BRICKS:Blocks.AIR).defaultBlockState());
                p.getInventory().setItem(0,new ItemStack(ModBlocks.STRUCT_TORUS_CORE.get()));var torch=new ItemStack(ModItems.BLOWTORCH.get());var cap=torch.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);for(int i=0;i<5;i++)require(cap.fill(new FluidStack(ModFluids.GAS.getSource(),50),EXECUTE)==50,"Actual torch refill failed");p.getInventory().setItem(1,torch);p.getInventory().setItem(2,new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3));p.getInventory().setItem(3,new ItemStack(ModBlocks.KLYSTRON.get()));p.getInventory().setItem(4,new ItemStack(ModBlocks.BOILER_FUSION.get()));p.getInventory().setItem(5,new ItemStack(ModBlocks.COLLECTOR.get(),2));p.getInventory().setItem(6,new ItemStack(ModBlocks.COUPLER.get()));p.getInventory().setItem(7,new ItemStack(ModBlocks.FUSION_COMPONENT.get()));p.teleportTo(l,core.getX()+.5,core.getY(),core.getZ()-2.5,0,20);ready.set(true);});
        }else if(phase==1&&ready.get()&&ticks>=after){select(client,0);use(client,core.below(),Direction.UP);phase=2;
        }else if(phase==2&&client.level.getBlockEntity(core) instanceof FusionTorusCoreBlockEntity){move(client,core.offset(-17,8,-20),-40,15);phase=3;after=ticks+15;
        }else if(phase==3&&ready.get()&&ticks>=after&&FusionTorusCoreRenderer.smokePreview&&FusionTorusCoreRenderer.smokeCells==925){
            capture(client,"hbm-fusion-preview.png");phase=4;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var l=p.serverLevel();var weld=core.offset(0,4,-6);for(var cell:FusionTorusAssembly.layout()){var at=core.offset(cell.offset());if(cell.kind()!=FusionTorusAssembly.Kind.CORE&&!at.equals(weld))l.setBlockAndUpdate(at,FusionTorusAssembly.component(cell.kind()).defaultBlockState());}p.teleportTo(l,weld.getX()+.5,weld.getY()+1,weld.getZ()-2,0,35);ready.set(true);});after=ticks+15;
        }else if(phase==4&&ready.get()&&ticks>=after){select(client,7);use(client,core.offset(0,3,-6),Direction.UP);phase=5;after=ticks+8;
        }else if(phase==5&&ticks>=after&&client.level.getBlockState(core.offset(0,4,-6)).is(ModBlocks.FUSION_COMPONENT.get())){select(client,1);use(client,core.offset(0,4,-6),Direction.UP);phase=6;
        }else if(phase==6&&torus(client)!=null){
            FusionAssetChecks.verify(client);phase=7;placement=0;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var torch=p.getInventory().getItem(1);var item=(BlowtorchItem)torch.getItem();require(p.getInventory().getItem(0).isEmpty()&&p.getInventory().getItem(7).isEmpty(),"Actual Survival core/raw-coil placement did not consume its two items");require(item.getFuel(torch,ModFluids.GAS.getSource())==0&&item.getWeldCredit(torch)==3000&&p.getInventory().getItem(2).isEmpty(),"Physical coil weld did not consume exact gas/steel and preserve second-weld credit");require(((MachineFusionTorusBlockEntity)p.serverLevel().getBlockEntity(core)).getConnectionMask()==0,"Disconnected vessel acquired false flange connections");ready.set(true);});
        }else if(phase==7&&ready.get()){preparePlacement(client);phase=8;after=ticks+12;
        }else if(phase==8&&ready.get()&&ticks>=after){var pos=placementCore();var facing=placementFacing();select(client,placementSlot());use(client,pos.relative(facing,placementOffset()).below(),Direction.UP);phase=9;after=ticks+8;
        }else if(phase==9&&ticks>=after&&client.level.getBlockEntity(placementCore()) instanceof FusionMachineBlockEntity){if(++placement<5)phase=7;else{phase=10;move(client,kly.north(6),0,18);after=ticks+15;}}
        else if(phase==10&&ready.get()&&ticks>=after){server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);require(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"Fusion attachment construction left Survival");for(int slot=3;slot<=6;slot++)require(p.getInventory().getItem(slot).isEmpty(),"Actual Survival attachment placement did not consume inventory slot "+slot);MainRegistry.LOGGER.info("HBM_FUSION_SURVIVAL_PLACEMENT_PASS serverAndClientSurvival=true consumedCore1=true consumedRawCoil1=true consumedKlystron1=true consumedBoiler1=true consumedCollectors2=true consumedCoupler1=true paidWelding=true");});select(client,8);use(client,kly.north(3),Direction.NORTH);phase=11;}
        else if(phase==11&&client.screen instanceof GUIFusionKlystron gui){checkKly(gui);target(gui,312345);phase=12;}
        else if(phase==12&&client.screen instanceof GUIFusionKlystron gui&&gui.getMenu().getOutputTarget()==312345){require(gui.getMenu().getMaxEnergyStored()==31234500,"Klystron64-bit dynamic capacity telemetry truncated");gui.mouseClicked(gui.recoveryX(),gui.recoveryY(),0);phase=13;}
        else if(phase==13&&client.screen instanceof GUIFusionKlystron gui&&gui.getMenu().getBlockEntity().isRecoveryPaused()){gui.mouseClicked(gui.recoveryX(),gui.recoveryY(),0);target(gui,0);phase=14;}
        else if(phase==14&&client.screen instanceof GUIFusionKlystron gui&&!gui.getMenu().getBlockEntity().isRecoveryPaused()&&gui.getMenu().getOutputTarget()==0){close(client);outer(client);phase=15;after=ticks+12;}
        else if(phase==15&&ready.get()&&ticks>=after){select(client,8);use(client,core.offset(-5,4,-5),Direction.UP);phase=16;}
        else if(phase==16&&client.screen instanceof GUIFusionTorus gui){checkTorus(gui);require(client.player.distanceToSqr(Vec3.atCenterOf(core))>64,"Torus fixture failed to exercise original32-block access beyond vanilla8");selectorFrames.set(0);gui.mouseClicked(gui.selectorX(),gui.selectorY(),0);phase=17;after=ticks+8;park(client);}
        else if(phase==17&&ticks>=after&&client.screen instanceof GUIFusionRecipeSelector gui&&selectorFrames.get()>0){require(gui.fitsViewport()&&gui.getRecipeCount()==10,"Original source phase selector does not fit/show10recipes");capture(client,"hbm-fusion-selector.png");MainRegistry.LOGGER.info("HBM_FUSION_SELECTOR_RENDER_PASS completedActualScreenFrames={} source10Icons=true viewport=true",selectorFrames.get());gui.getSearch().setValue("fusion/do");require(gui.getRecipeCount()==1,"Actual fusion selector search did not resolve resource ID");gui.mouseClicked(gui.getGuiLeft()+16,gui.getGuiTop()+26,0);phase=18;}
        else if(phase==18&&client.screen instanceof GUIFusionRecipeSelector gui&&DO.equals(torus(client).getSelectedRecipeId())){gui.mouseClicked(gui.getGuiLeft()+160,gui.getGuiTop()+62,0);phase=19;}
        else if(phase==19&&client.screen instanceof GUIFusionRecipeSelector gui&&torus(client).getSelectedRecipeId()==null){gui.mouseClicked(gui.getGuiLeft()+16,gui.getGuiTop()+26,0);phase=20;}
        else if(phase==20&&client.screen instanceof GUIFusionRecipeSelector gui&&DO.equals(torus(client).getSelectedRecipeId())){gui.onClose();phase=21;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var l=p.serverLevel();var t=(MachineFusionTorusBlockEntity)l.getBlockEntity(core);require(t.getTemperature()==293,"Cold-start fixture altered initial temperature");var fluids=fluid(l,core.above(4),Direction.UP);for(var f:new net.minecraft.world.level.material.Fluid[]{ModFluids.PERFLUOROMETHYL_COLD.getSource(),ModFluids.DEUTERIUM.getSource(),ModFluids.OXYGEN.getSource()})require(fluids.fill(new FluidStack(f,4000),EXECUTE)==4000,"Torus physical port rejected finite source fuel/coolant");var e=l.getBlockEntity(core.above(4)).getCapability(ForgeCapabilities.ENERGY,Direction.UP).orElseThrow(AssertionError::new);require(e.receiveEnergy(10000000,false)==10000000&&!e.canExtract(),"Fusion magnet input missing or vessel falsely generates FE");t.getInventory().setStackInSlot(2,new ItemStack(ModItems.PELLET_CHARGED.get(),62));require(fluid(l,boiler.relative(Direction.EAST,-1).south(),Direction.SOUTH).fill(new FluidStack(Fluids.WATER,8),EXECUTE)==8,"Fusion boiler physical port rejected vanilla water");l.setBlockAndUpdate(turbine,ModBlocks.STEAM_TURBINE.get().defaultBlockState());l.setBlockAndUpdate(condenser,ModBlocks.STEAM_CONDENSER.get().defaultBlockState());MainRegistry.LOGGER.info("HBM_FUSION_CLIENT_BASELINE pellets62=preloaded capacity fixture; only next2 are earned through source processing");ready.set(true);});}
        else if(phase==21&&ready.get()&&torus(client).getTemperature()<=123&&client.screen instanceof GUIFusionTorus gui){require(gui.getMenu().getEnergyStored()==10000000,"Torus64-bit energy telemetry truncated");checkTorus(gui);close(client);move(client,kly.north(6),0,18);phase=22;after=ticks+12;}
        else if(phase==22&&ready.get()&&ticks>=after){use(client,kly.north(3),Direction.NORTH);phase=23;}
        else if(phase==23&&client.screen instanceof GUIFusionKlystron gui){target(gui,250000);phase=24;}
        else if(phase==24&&client.screen instanceof GUIFusionKlystron gui&&gui.getMenu().getOutputTarget()==250000){phase=25;server.execute(()->{var l=server.getPlayerList().getPlayer(uuid).serverLevel();var e=l.getBlockEntity(kly.west(2)).getCapability(ForgeCapabilities.ENERGY,Direction.WEST).orElseThrow(AssertionError::new);require(e.receiveEnergy(25000000,false)==25000000,"Klystron initial finite25M charge rejected");require(fluid(l,kly.east(2),Direction.EAST).fill(new FluidStack(ModFluids.AIR.getSource(),150000),EXECUTE)==150000,"Klystron initial150k realAIR charge rejected");suppliedFe.set(25000000);suppliedAir.set(150000);supply=true;});}
        else if(phase==25&&client.screen instanceof GUIFusionKlystron gui&&gui.getMenu().getOutput()==250000){checkKly(gui);park(client);capture(client,"hbm-fusion-klystron-gui.png");close(client);move(client,core.offset(-24,14,-30),-39,18);phase=26;after=ticks+10;}
        else if(phase==26&&ready.get()&&ticks>=after&&FusionTorusRenderer.smokeMagnet&&FusionTorusRenderer.smokePlasma&&FusionTorusRenderer.smokeUvMotion&&FusionTorusRenderer.smokeBoltMask==15&&FusionTorusRenderer.smokeLayers==3&&FusionKlystronRenderer.smokeMotion){require(ClientSoundManager.isSoundActive(core,"machine")&&!ClientSoundManager.isSoundActive(kly,"machine"),"Expected only the torus channel at the distant reactor view");capture(client,"hbm-fusion-world.png");outer(client);phase=260;after=ticks+5;}
        else if (phase == 260 && ready.get() && ticks >= after) {
            require(ClientSoundManager.isSoundActive(core, "machine") && ClientSoundManager.isSoundActive(kly, "machine"),
                    "Both fusion loops must have audio channels near the reactor");
            move(client, core.west(55), -90, 0);
            phase = 261;
            after = ticks + 5;
        } else if (phase == 261 && ready.get() && ticks >= after) {
            require(torus(client) != null && torus(client).getMagnetSpeed() > 0
                            && client.level.getBlockEntity(kly) instanceof MachineFusionKlystronBlockEntity klystron
                            && klystron.getFanSpeed() > 0,
                    "Fusion audio distance check requires both machines loaded and spinning");
            require(!ClientSoundManager.isSoundActive(core, "machine") && !ClientSoundManager.isSoundActive(kly, "machine"),
                    "Fusion loops kept audio channels outside their distance limits");
            outer(client);
            phase = 262;
            after = ticks + 5;
        } else if (phase == 262 && ready.get() && ticks >= after) {
            require(ClientSoundManager.isSoundActive(core, "machine") && ClientSoundManager.isSoundActive(kly, "machine"),
                    "Fusion loops did not restart when the listener returned");
            MainRegistry.LOGGER.info("HBM_FUSION_AUDIO_RANGE_PASS");
            phase = 27;
            after = ticks + 5;}
        else if(phase==27&&ready.get()&&ticks>=after){use(client,core.offset(-5,4,-5),Direction.UP);phase=28;}
        else if(phase==28&&client.screen instanceof GUIFusionTorus gui&&gui.getMenu().isActive()){checkTorus(gui);gui.mouseClicked(gui.recoveryX(),gui.recoveryY(),0);phase=29;}
        else if(phase==29&&client.screen instanceof GUIFusionTorus gui&&gui.getMenu().getBlockEntity().isRecoveryPaused()){phase=30;after=ticks+8;ready.set(false);server.execute(()->{var t=(MachineFusionTorusBlockEntity)server.getPlayerList().getPlayer(uuid).serverLevel().getBlockEntity(core);pausedProgress=t.getProgress();pausedBonus=t.getBonus();pausedEnergy=t.getEnergyStored();ready.set(true);});}
        else if(phase==30&&ready.get()&&ticks>=after&&client.screen instanceof GUIFusionTorus gui){phase=31;ready.set(false);server.execute(()->{var t=(MachineFusionTorusBlockEntity)server.getPlayerList().getPlayer(uuid).serverLevel().getBlockEntity(core);require(t.getProgress()==pausedProgress&&t.getBonus()==pausedBonus&&t.getEnergyStored()==pausedEnergy,"Recovery changed paid fusion work/energy");require(t.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN)
                    .orElseThrow(AssertionError::new).receiveEnergy(2_000_000,false)==2_000_000,"Solenoid refill rejected");ready.set(true);});park(client);capture(client,"hbm-fusion-torus-gui.png");gui.mouseClicked(gui.recoveryX(),gui.recoveryY(),0);}
        else if(phase==31&&ready.get()&&client.screen instanceof GUIFusionTorus gui&&!gui.getMenu().getBlockEntity().isRecoveryPaused()){close(client);phase=32;}
        else if(phase==32&&torus(client).getInventory().getStackInSlot(2).getCount()==64){supply=false;phase=33;ready.set(false);server.execute(()->{var l=server.getPlayerList().getPlayer(uuid).serverLevel();var t=(MachineFusionTorusBlockEntity)l.getBlockEntity(core);require(t.getInventory().getStackInSlot(2).getCount()==64&&t.getProcessTanks()[0].getFill()==3000&&t.getProcessTanks()[1].getFill()==3000&&t.getEnergyStored()==5_550_000,"100 DO ticks did not match the fuel, coproduct and two startup charges");require(t.getCoolantTanks()[0].getFill()+t.getCoolantTanks()[1].getFill()==4000,"Cryogenic coolant was lost or created");ready.set(true);});move(client,kly.north(6),0,18);after=ticks+12;}
        else if(phase==33&&ready.get()&&ticks>=after){use(client,kly.north(3),Direction.NORTH);phase=34;}
        else if(phase==34&&client.screen instanceof GUIFusionKlystron gui){target(gui,0);phase=35;}
        else if(phase==35&&client.screen instanceof GUIFusionKlystron gui&&gui.getMenu().getOutputTarget()==0){close(client);phase=36;ready.set(false);server.execute(()->{var l=server.getPlayerList().getPlayer(uuid).serverLevel();var k=(MachineFusionKlystronBlockEntity)l.getBlockEntity(kly);long paid=suppliedFe.get()-k.getEnergyStored(),air=suppliedAir.get()-k.getAirTank().getFill();require(paid>0&&paid%250000==0&&air==paid/250000*2500,"Klystron finiteFE/AIR invoice failed");var b=(MachineFusionBoilerBlockEntity)l.getBlockEntity(boiler);require(b.getTanks()[0].isEmpty()&&b.getTanks()[1].getFill()==8&&b.getEnergyStored()==0,"Actual plasma boiler did not convert exactly8water without generating FE");var steam=fluid(l,boiler,null).drain(new FluidStack(ModFluids.SUPERHOTSTEAM.getSource(),8),EXECUTE);require(fluid(l,turbine,null).fill(steam,EXECUTE)==8,"Real turbine rejected earned fusion steam");ready.set(true);});}
        else if(phase==36&&ready.get()){phase=37;steamStage=0;after=ticks+5;}
        else if(phase==37&&ticks>=after&&client.level.getBlockEntity(turbine) instanceof MachineSteamTurbineBlockEntity t&&t.getTanks()[0].isEmpty()&&!t.getTanks()[1].isEmpty()){phase=38;ready.set(false);server.execute(()->{var l=server.getPlayerList().getPlayer(uuid).serverLevel();var cap=fluid(l,turbine,null);var steam=cap.drain(Integer.MAX_VALUE,EXECUTE);if(steamStage<2)require(cap.fill(steam,EXECUTE)==steam.getAmount(),"Real turbine could not receive its next pressure stage");else{var generator=(MachineSteamTurbineBlockEntity)l.getBlockEntity(turbine);require(steam.getFluid()==ModFluids.SPENTSTEAM.getSource()&&steam.getAmount()==8&&generator.getEnergyStored()==1904,"Three normally ticking steam passes failed1904FE conservation");var e=generator.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);int total=0;for(int i=0;i<16;i++)total+=e.extractEnergy(1904-total,false);require(total==1904&&generator.getEnergyStored()==0,"Actual fusion electricity cannot leave ordinaryFE capability");require(fluid(l,condenser,null).fill(steam,EXECUTE)==8,"Condenser rejected conserved spent steam");}ready.set(true);});}
        else if(phase==38&&ready.get()){if(++steamStage<3){phase=37;after=ticks+5;}else phase=39;}
        else if(phase==39&&client.level.getBlockEntity(condenser) instanceof MachineSteamCondenserBlockEntity c&&c.getTanks()[1].getFill()==8){phase=40;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var l=p.serverLevel();var water=fluid(l,condenser,null).drain(8,EXECUTE);require(water.getFluid()==Fluids.WATER&&water.getAmount()==8,"Fusion steam loop did not recover exactly8vanilla water");p.teleportTo(l,boiler.getX()+.5,boiler.getY()+3.5,boiler.getZ()-3.5,0,45);ready.set(true);});FusionLookOverlay.smokeRendered=false;after=ticks+15;}
        else if(phase==40&&ready.get()&&ticks>=after&&FusionLookOverlay.smokeRendered&&client.hitResult instanceof BlockHitResult hit&&client.level.getBlockEntity(hit.getBlockPos()) instanceof UniversalMachinePartBlockEntity p&&boiler.equals(p.getControllerPos())){capture(client,"hbm-fusion-hud.png");phase=41;}
        else if(phase==41&&!ClientSoundManager.isSoundActive(core,"machine")&&!ClientSoundManager.isSoundActive(kly,"machine")){if(ModList.get().isLoaded("jei")&&!verifyJei())return false;phase=42;net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(SELECTOR_RENDER_PROBE);done.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();for(int i=0;i<36;i++)p.getInventory().setItem(i,previous[i]);p.getInventory().selected=selected;p.setNoGravity(gravity);p.teleportTo(p.serverLevel(),returnPos.x,returnPos.y,returnPos.z,yaw,pitch);done.set(true);});}
        else if(phase==42&&done.get()&&client.player.position().distanceTo(returnPos)<2){client.player.getInventory().selected=selected;phase=99;MainRegistry.LOGGER.info("HBM_FUSION_CLIENT_SMOKE_PASS realSurvivalCore=true source925Guide=true physicalRawCoilWeld=true gas250Steel3Casts=true originalAttachments5=true menus39and37=true viewport=true telemetry64=true source32BlockAccess=true selector10=true nullSelectionRoundtrip=true actualColdStart=true dynamicPlasma3Layers=true flanges15=true magnetRotor=true actualLoopsStopped=true finiteKlystronInvoices=true baseline62NetEarned2=true noVesselFE=true actualThreeSteamPasses1904FE=true vanillaWater8Recovered=true actualPhysicalHUD=true inventoryRestored=true");return true;}
        return false;
    }
    private static void preparePlacement(Minecraft client){var pos=placementCore();var f=placementFacing();move(client,pos.relative(f,placementOffset()+3),f.toYRot()+180,18);}
    private static BlockPos placementCore(){return switch(placement){case 0->kly;case 1->boiler;case 2->core.west(10);case 3->core.south(10);default->core.offset(22,0,-10);};}
    private static Direction placementFacing(){return switch(placement){case 1->Direction.EAST;case 2->Direction.WEST;case 3->Direction.SOUTH;default->Direction.NORTH;};}
    private static int placementOffset(){return switch(placement){case 0->3;case 1->4;case 2,3->1;default->0;};}
    private static int placementSlot(){return switch(placement){case 0->3;case 1->4;case 2,3->5;default->6;};}
    private static void move(Minecraft client,BlockPos pos,float y,float p){ready.set(false);var s=client.getSingleplayerServer();var id=client.player.getUUID();s.execute(()->{var player=s.getPlayerList().getPlayer(id);player.closeContainer();player.teleportTo(player.serverLevel(),pos.getX()+.5,pos.getY(),pos.getZ()+.5,y,p);ready.set(true);});}
    private static void outer(Minecraft client){move(client,core.offset(-6,6,-6),-45,45);}
    private static MachineFusionTorusBlockEntity torus(Minecraft c){return c.level.getBlockEntity(core) instanceof MachineFusionTorusBlockEntity t?t:null;}
    private static IFluidHandler fluid(ServerLevel l,BlockPos p,Direction side){return l.getBlockEntity(p).getCapability(ForgeCapabilities.FLUID_HANDLER,side).orElseThrow(AssertionError::new);}
    private static void select(Minecraft c,int slot){c.player.getInventory().selected=slot;c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft c,BlockPos p,Direction side){c.gameMode.useItemOn(c.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(p).add(Vec3.atLowerCornerOf(side.getNormal()).scale(.5)),side,p,false));}
    private static void target(GUIFusionKlystron gui,long value){gui.getTargetField().setFocused(true);gui.getTargetField().setValue(Long.toString(value));gui.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER,0,0);}
    private static void checkKly(GUIFusionKlystron g){require(g.getMenu().slots.size()==37&&g.fitsViewport()&&!g.getTitle().getString().contains("container.")&&!g.getTitle().getString().contains("WIP"),"Original Klystron GUI/title escaped viewport");}
    private static void checkTorus(GUIFusionTorus g){require(g.getMenu().slots.size()==39&&g.fitsViewport()&&!g.getTitle().getString().contains("container.")&&!g.getTitle().getString().contains("WIP"),"Original Torus compressed inventory gap/title escaped viewport");}
    private static void close(Minecraft c){c.player.closeContainer();c.setScreen(null);}
    private static void park(Minecraft c){org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4);}
    private static void capture(Minecraft c,String file){Screenshot.grab(c.gameDirectory,file,c.getMainRenderTarget(),message->MainRegistry.LOGGER.info("HBM_FUSION_CAPTURE {} {}",file,message.getString()));}
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static boolean verifyJei(){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyFusionClientSmoke").invoke(null);}catch(ReflectiveOperationException error){throw new AssertionError("Fusion actual JEI verification failed",error);}}
}
