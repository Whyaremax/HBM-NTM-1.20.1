package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFluidTankBlock;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.blockentity.machines.MachineOreSlopperBlockEntity;
import com.hbm_m.client.model.SteamFacilityModelChecks;
import com.hbm_m.client.render.implementations.MachineOreSlopperRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineOreSlopper;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemBedrockOreBase;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.worldgen.BedrockOreDensity;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Actual Survival placement, native tank/duct water, finite FE, paid600-tick source composition and fluid recovery. */
public final class OreSlopperClientSmoke {
    private static int phase,ticks,after,selected,pausedProgress;
    private static long pausedEnergy;
    private static BlockPos pos,tankPos,port;
    private static Vec3 returnPos;private static float yaw,pitch;private static boolean gravity;
    private static final ItemStack[] previous=new ItemStack[36];
    private static final AtomicInteger paid=new AtomicInteger();
    private static final AtomicBoolean ready=new AtomicBoolean(),guiSaved=new AtomicBoolean(),worldSaved=new AtomicBoolean(),outputsSaved=new AtomicBoolean();
    private OreSlopperClientSmoke(){}
    public static boolean verify(Minecraft client){
        if(phase==30)return true;if(++ticks>1800)throw new AssertionError("Ore Slopper client timeout phase="+phase+" paid="+paid+" screen="+client.screen);
        var server=client.getSingleplayerServer();if(server==null||client.player==null||client.level==null)return false;var uuid=client.player.getUUID();
        if(phase>=9&&phase<13&&paid.get()<120000)server.execute(()->{var level=server.getPlayerList().getPlayer(uuid).serverLevel();var power=level.getBlockEntity(port).getCapability(ForgeCapabilities.ENERGY,Direction.EAST).orElseThrow(AssertionError::new);paid.addAndGet(power.receiveEnergy(120000-paid.get(),false));});
        if(phase==0){
            phase=1;after=ticks+30;client.setScreen(null);MachineOreSlopperRenderer.resetSmoke();returnPos=client.player.position();yaw=client.player.getYRot();pitch=client.player.getXRot();selected=client.player.getInventory().selected;pos=client.player.blockPosition().offset(176,12,-128);port=pos.east();tankPos=pos.offset(5,0,-1);
            server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var level=p.serverLevel();p.closeContainer();gravity=p.isNoGravity();p.setNoGravity(true);for(int i=0;i<36;i++){previous[i]=p.getInventory().getItem(i).copy();p.getInventory().setItem(i,ItemStack.EMPTY);}
                for(int x=-7;x<=10;x++)for(int z=-8;z<=8;z++)for(int y=-1;y<=8;y++)level.setBlockAndUpdate(pos.offset(x,y,z),(y==-1?Blocks.STONE_BRICKS:Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(tankPos,ModBlocks.FLUID_TANK.get().defaultBlockState().setValue(MachineFluidTankBlock.FACING,Direction.WEST));var tank=(MachineFluidTankBlockEntity)level.getBlockEntity(tankPos);
                tank.handleModeButton();tank.handleModeButton();tank.handleModeButton();if(tank.getMode()!=0||tank.getFluidTank().fillMb(Fluids.WATER,1500)!=1500)throw new AssertionError("Native finite water tank could not hold its1500mB source supply");
                for(int x=2;x<=4;x++){var at=pos.east(x);level.setBlockAndUpdate(at,ModBlocks.FLUID_DUCT.get().defaultBlockState());((FluidDuctBlockEntity)level.getBlockEntity(at)).setFluidType(Fluids.WATER);}
                var sample=ItemBedrockOreBase.create(-3144,-3760,1);var values=ItemBedrockOreBase.decode(sample).orElseThrow(AssertionError::new);for(double amount:values)if(amount!=2)throw new AssertionError("Original density example no longer yields six real2.0 fractions");
                p.getInventory().setItem(0,new ItemStack(ModBlocks.ORE_SLOPPER.get()));p.getInventory().setItem(1,sample);p.getInventory().setItem(2,new ItemStack(ModItems.BEDROCK_ORE_BASE.get()));p.teleportTo(level,pos.getX()+.5,pos.getY(),pos.getZ()-4,0,12);ready.set(true);
            });
        }else if(phase==1&&ready.get()&&ticks>=after){com.hbm_m.client.model.BedrockFragmentModelChecks.verify(client);select(client,0);use(client,pos.below(),Direction.UP);phase=2;
        }else if(phase==2&&client.level.getBlockEntity(pos) instanceof MachineOreSlopperBlockEntity placed&&placed.getTanks()[0].getFill()==1500){
            MainRegistry.LOGGER.info("HBM_ORE_SLOPPER_MODEL {}",SteamFacilityModelChecks.verify(client,ModBlocks.ORE_SLOPPER.get(),Set.of("Base","Slider","Hydraulics","Bucket","BladesLeft","BladesRight","Fan")));
            phase=3;ready.set(false);server.execute(()->{var level=server.getPlayerList().getPlayer(uuid).serverLevel();var be=(MachineOreSlopperBlockEntity)level.getBlockEntity(pos);if(!be.isFacilityReady())throw new AssertionError("Real Ore Slopper placement did not form its3x7x4 source body");var part=level.getBlockEntity(port);var power=part.getCapability(ForgeCapabilities.ENERGY,Direction.EAST).orElseThrow(AssertionError::new);var before=be.saveWithoutMetadata();if(power.receiveEnergy(100000,true)!=100000||!before.equals(be.saveWithoutMetadata()))throw new AssertionError("Slopper FE simulation mutated idle source state");paid.set(power.receiveEnergy(100000,false));if(paid.get()!=100000)throw new AssertionError("Physical Ore Slopper energy port cannot receive its finite100kHE charge");ready.set(true);});
        }else if(phase==3&&ready.get()&&client.level.getBlockEntity(pos) instanceof MachineOreSlopperBlockEntity be&&be.getTanks()[0].getFill()==1500&&be.getEnergyStored()==100000){select(client,8);use(client,pos.north(3),Direction.NORTH);phase=4;
        }else if(phase==4&&client.screen instanceof GUIMachineOreSlopper screen&&screen.getMenu().getEnergyStored()==100000){
            checkGui(screen);if(screen.getMenu().getMaxEnergyStored()!=100000||screen.getMenu().getMaxProgress()!=600||screen.getMenu().getBlockEntity().getTanks()[0].getStoredFluid()!=Fluids.WATER)throw new AssertionError("Slopper GUI lost its high-word energy/native-water/source duration contract");quick(client,40);if(!screen.getMenu().getSlot(2).getItem().isEmpty())throw new AssertionError("Uninitialised raw ore bypassed strict composition validation");quick(client,39);phase=5;
        }else if(phase==5&&client.screen instanceof GUIMachineOreSlopper screen&&screen.getMenu().isActive()&&screen.getMenu().getProgress()>=15){screen.mouseClicked(screen.recoveryButtonX(),screen.recoveryButtonY(),0);phase=6;
        }else if(phase==6&&client.screen instanceof GUIMachineOreSlopper screen&&screen.getMenu().getBlockEntity().isRecoveryPaused()){
            phase=7;after=ticks+10;ready.set(false);server.execute(()->{var level=server.getPlayerList().getPlayer(uuid).serverLevel();var be=(MachineOreSlopperBlockEntity)level.getBlockEntity(pos);pausedProgress=be.getProgress();pausedEnergy=be.getEnergyStored();var tank=(MachineFluidTankBlockEntity)level.getBlockEntity(tankPos);if(tank.getFluidTank().getFill()!=0||be.getTanks()[0].getFill()!=1500)throw new AssertionError("Native source tank/three real ducts did not transfer the exact finite1500mB");var fluid=level.getBlockEntity(port).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new);var before=be.saveWithoutMetadata();if(fluid.drain(new FluidStack(Fluids.WATER,500),IFluidHandler.FluidAction.SIMULATE).getAmount()!=500||!before.equals(be.saveWithoutMetadata()))throw new AssertionError("Paused slopper fluid simulation changed retained input");if(fluid.drain(new FluidStack(Fluids.WATER,500),IFluidHandler.FluidAction.EXECUTE).getAmount()!=500)throw new AssertionError("Real recovery button did not permit retained-water recovery");ready.set(true);});
        }else if(phase==7&&ready.get()&&ticks>=after&&client.screen instanceof GUIMachineOreSlopper screen){
            phase=8;ready.set(false);server.execute(()->{var be=(MachineOreSlopperBlockEntity)server.getPlayerList().getPlayer(uuid).serverLevel().getBlockEntity(pos);if(!be.isRecoveryPaused()||be.getProgress()!=pausedProgress||be.getEnergyStored()!=pausedEnergy||be.getTanks()[0].getFill()!=1000||be.getTanks()[1].getFill()!=0)throw new AssertionError("Paused recovery changed paid work/energy or voided a fluid");ready.set(true);});
            Screenshot.grab(client.gameDirectory,"hbm-ore-slopper-gui.png",client.getMainRenderTarget(),message->guiSaved.set(true));
        }else if(phase==8&&ready.get()&&client.screen instanceof GUIMachineOreSlopper screen){screen.mouseClicked(screen.recoveryButtonX(),screen.recoveryButtonY(),0);phase=9;
        }else if(phase==9&&client.screen instanceof GUIMachineOreSlopper screen&&!screen.getMenu().getBlockEntity().isRecoveryPaused()&&screen.getMenu().isActive()){
            client.player.closeContainer();client.setScreen(null);phase=10;after=ticks+12;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();p.teleportTo(p.serverLevel(),pos.getX()-7,pos.getY()+3,pos.getZ()-10,-35,12);ready.set(true);});
        }else if(phase==10&&ready.get()&&ticks>=after&&MachineOreSlopperRenderer.smokeSlider&&MachineOreSlopperRenderer.smokeBucket&&MachineOreSlopperRenderer.smokeBlades&&MachineOreSlopperRenderer.smokeFan&&MachineOreSlopperRenderer.smokeOre&&MachineOreSlopperRenderer.smokeParts.size()==7){Screenshot.grab(client.gameDirectory,"hbm-ore-slopper-world.png",client.getMainRenderTarget(),message->worldSaved.set(true));phase=11;
        }else if(phase==11&&client.level.getBlockEntity(pos) instanceof MachineOreSlopperBlockEntity be&&be.getTanks()[1].getFill()==1000){
            if(!MachineOreSlopperRenderer.smokeDust)throw new AssertionError("Source dumping animation never produced its visible inert dust particles");
            phase=12;after=ticks+8;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var machine=(MachineOreSlopperBlockEntity)p.serverLevel().getBlockEntity(pos);if(paid.get()!=120000||machine.getEnergyStored()!=0||!machine.getInventory().getStackInSlot(2).isEmpty()||machine.getTanks()[0].getFill()!=0||machine.getTanks()[1].getFill()!=1000||!machine.isFractionStateValid())throw new AssertionError("Slopper source cycle did not conserve120kHE/1500water/500recovered/1000slop");for(var type:BedrockOreDensity.Type.values()){int count=0;for(int slot=3;slot<=8;slot++){var stack=machine.getInventory().getStackInSlot(slot);if(stack.is(ItemBedrockOreBase.outputItem(type)))count+=stack.getCount();}if(count!=2||machine.getFraction(type)!=0)throw new AssertionError("Source density did not yield exactly two actual "+type+" bases with no invented fraction");}p.teleportTo(p.serverLevel(),pos.getX()+.5,pos.getY(),pos.getZ()-4,0,10);ready.set(true);});
        }else if(phase==12&&ready.get()&&ticks>=after){select(client,8);use(client,pos.north(3),Direction.NORTH);phase=13;
        }else if(phase==13&&client.screen instanceof GUIMachineOreSlopper screen&&screen.getMenu().getBlockEntity().getTanks()[1].getFill()==1000){checkGui(screen);phase=14;after=ticks+8;
        }else if(phase==14&&ticks>=after&&client.screen instanceof GUIMachineOreSlopper){Screenshot.grab(client.gameDirectory,"hbm-ore-slopper-outputs.png",client.getMainRenderTarget(),message->outputsSaved.set(true));for(int slot=3;slot<=8;slot++)quick(client,slot);phase=15;
        }else if(phase==15&&countBases(client)==12){
            client.player.closeContainer();client.setScreen(null);phase=16;ready.set(false);server.execute(()->{var level=server.getPlayerList().getPlayer(uuid).serverLevel();var machine=(MachineOreSlopperBlockEntity)level.getBlockEntity(pos);var output=level.getBlockEntity(port).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new).drain(new FluidStack(ModFluids.SLOP.getSource(),1000),IFluidHandler.FluidAction.EXECUTE);if(output.getFluid()!=ModFluids.SLOP.getSource()||output.getAmount()!=1000||machine.getTanks()[1].getFill()!=0)throw new AssertionError("Native-compatible physical port lost or relabeled earned SLOP");ready.set(true);});
        }else if(phase==16&&ready.get()&&guiSaved.get()&&worldSaved.get()&&outputsSaved.get()){
            if(ModList.get().isLoaded("jei")&&!verifyJei())return false;phase=17;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);for(int i=0;i<36;i++)p.getInventory().setItem(i,previous[i]);p.getInventory().selected=selected;p.teleportTo(p.serverLevel(),returnPos.x,returnPos.y,returnPos.z,yaw,pitch);p.setNoGravity(gravity);ready.set(true);});
        }else if(phase==17&&ready.get()&&client.player.position().distanceTo(returnPos)<2){client.player.getInventory().selected=selected;phase=30;MainRegistry.LOGGER.info("HBM_ORE_SLOPPER_CLIENT_SMOKE_PASS survivalPlacement=true full3x7x4=true originalParts7=true carriage=true hydraulics=true bucket=true carriedOre=true cutters=true fan=true itemBounds=true slots47=true viewport=true energy64=true nativeVanillaWaterTank=true actualDucts3=true recoveryToggle=true paidProgressPreserved=true genuineDensity=true rejectBlankNBT=true actual600ticks=true finite120kHE=true water1500recovery500slop1000=true sixBases2each=true noFractionLoss=true realGUIExtraction=true inventoryRestored=true");return true;}
        return false;
    }
    private static void checkGui(GUIMachineOreSlopper screen){if(screen.getMenu().slots.size()!=47||!screen.fitsViewport()||!screen.titleFitsPanel()||screen.getTitle().getString().contains("container.")||screen.getTitle().getString().contains("WIP"))throw new AssertionError("Ore Slopper original47-slot menu/title is malformed");}
    private static int countBases(Minecraft client){int count=0;for(var stack:client.player.getInventory().items)for(var type:BedrockOreDensity.Type.values())if(stack.is(ItemBedrockOreBase.outputItem(type)))count+=stack.getCount();return count;}
    private static void select(Minecraft client,int slot){client.player.getInventory().selected=slot;client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft client,BlockPos at,Direction side){client.gameMode.useItemOn(client.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(side.getNormal()).scale(.5)),side,at,false));}
    private static void quick(Minecraft client,int slot){client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId,slot,0,ClickType.QUICK_MOVE,client.player);}
    private static boolean verifyJei(){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyOreSlopperClientSmoke").invoke(null);}catch(ReflectiveOperationException error){throw new AssertionError("Ore Slopper JEI validation failed",error);}}
}
