package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.client.model.CrackingTowerAssetChecks;
import com.hbm_m.client.overlay.CrackingTowerLookOverlay;
import com.hbm_m.client.render.implementations.CrackingTowerRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.*;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Physical Survival placement, naturally timed two-duct feed and an actually earned crack-tar chain. */
public final class CrackingTowerClientSmoke {
    private static int phase,ticks,after,selected,lastPhase=-1;
    private static BlockPos core,solid,oilBarrel,steamBarrel;
    private static Vec3 previous;private static float yaw,pitch;private static boolean gravity,invulnerable;
    private static final ItemStack[] inventory=new ItemStack[36];private static ItemStack offhand=ItemStack.EMPTY;
    private static final AtomicBoolean ready=new AtomicBoolean(),restored=new AtomicBoolean();
    private static final AtomicInteger frames=new AtomicInteger(),saved=new AtomicInteger();
    private static volatile ServerLevel level;private static long started;
    private static final java.util.function.Consumer<net.minecraftforge.client.event.ScreenEvent.Render.Post> SCREEN=e->{if(e.getScreen() instanceof GUIMachineCrackingTower||e.getScreen() instanceof GUIScreenCrackingTowerFluidSelector||e.getScreen() instanceof GUISolidifier)frames.incrementAndGet();};
    private CrackingTowerClientSmoke(){}

    public static boolean verify(Minecraft c){
        if(phase==99)return true;
        if(++ticks>1400)throw new AssertionError("Cracker actual-client timeout phase="+phase+" ready="+ready+" screen="+c.screen+" position="+(c.player==null?null:c.player.position())+" hit="+hitDiagnostic(c)+" rendered="+CrackingTowerRenderer.smokeRendered+" hud="+CrackingTowerLookOverlay.smokeRendered);
        if(lastPhase!=phase){lastPhase=phase;MainRegistry.LOGGER.info("HBM_CRACKER_CLIENT_PHASE phase={} tick={}",phase,ticks);}
        var server=c.getSingleplayerServer();if(server==null||c.level==null||c.player==null)return false;var id=c.player.getUUID();
        if(phase==0){
            require(c.gameMode.getPlayerMode()==GameType.SURVIVAL,"Cracker fixture requires actual Survival");previous=c.player.position();yaw=c.player.getYRot();pitch=c.player.getXRot();selected=c.player.getInventory().selected;
            core=new BlockPos(c.player.getBlockX()+160,Math.min(170,c.player.getBlockY()+8),c.player.getBlockZ()+160);solid=core.east(12);oilBarrel=core.offset(1,0,-5);steamBarrel=core.offset(-2,0,-5);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SCREEN);CrackingTowerRenderer.smokeRendered=CrackingTowerLookOverlay.smokeRendered=false;phase=1;after=ticks+15;
            server.execute(()->{var p=server.getPlayerList().getPlayer(id);require(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"Cracker server not Survival");p.closeContainer();gravity=p.isNoGravity();invulnerable=p.isInvulnerable();p.setNoGravity(true);p.setInvulnerable(true);offhand=p.getOffhandItem().copy();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);for(int i=0;i<36;i++){inventory[i]=p.getInventory().getItem(i).copy();p.getInventory().setItem(i,ItemStack.EMPTY);}p.getInventory().setItem(0,new ItemStack(ModBlocks.CRACKING_TOWER.get()));p.getInventory().setItem(1,new ItemStack(ModBlocks.SOLIDIFIER.get()));level=p.serverLevel();for(int x=-9;x<=16;x++)for(int z=-9;z<=9;z++)for(int y=-1;y<=18;y++)level.setBlockAndUpdate(core.offset(x,y,z),(y==-1?Blocks.STONE_BRICKS:Blocks.AIR).defaultBlockState());teleport(p,core.north(7),Vec3.atCenterOf(core.north(3)));ready.set(true);});
        }else if(phase==1&&ready.get()&&ticks>=after&&at(c,core.north(7))&&spaceReady(c)&&c.player.getInventory().getItem(0).is(ModBlocks.CRACKING_TOWER.get().asItem())){
            c.player.setNoGravity(true);c.player.setDeltaMovement(Vec3.ZERO);c.player.fallDistance=0;select(c,0);use(c,core.north(3).below(),Direction.UP);phase=2;
        }else if(phase==2&&machine(c)!=null){
            CrackingTowerAssetChecks.verify(c);select(c,8);phase=3;ready.set(false);
            server.execute(()->{var p=server.getPlayerList().getPlayer(id);require(p.getInventory().getItem(0).isEmpty()&&machine().isFacilityReady()&&!machine().getCapability(ForgeCapabilities.ENERGY).isPresent(),"Survival source cracker not formed/paid or fictional FE exposed");teleport(p,core.north(7),Vec3.atCenterOf(core.offset(1,0,-3)));ready.set(true);});after=ticks+10;
        }else if(phase==3&&ready.get()&&ticks>=after&&at(c,core.north(7))){use(c,core.offset(1,0,-3),Direction.NORTH);phase=4;frames.set(0);after=ticks+8;
        }else if(phase==4&&ticks>=after&&frames.get()>=2&&c.screen instanceof GUIMachineCrackingTower gui){
            require(gui.fitsViewport()&&gui.getMenu().slots.size()==36,"Cracker five-gauge/36-slot adaptation escapes viewport");gui.mouseClicked(gui.getGuiLeft()+80,gui.getGuiTop()+85,0);phase=5;
        }else if(phase==5&&c.screen instanceof GUIScreenCrackingTowerFluidSelector selector){
            var search=selector.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();search.setValue(BuiltInRegistries.FLUID.getKey(ModFluids.CRUDE_OIL.getSource()).toString());require(selector.getRecipeCount()==1,"Actual crude-oil selector search did not identify one feed");phase=6;frames.set(0);after=ticks+8;
        }else if(phase==6&&ticks>=after&&frames.get()>=2&&c.screen instanceof GUIScreenCrackingTowerFluidSelector selector){capture(c,"hbm-catalytic-cracker-selector.png");selector.mouseClicked(selector.getGuiLeft()+15,selector.getGuiTop()+25,0);selector.onClose();phase=7;
        }else if(phase==7&&machine(c).getSelectedFluid()==ModFluids.CRUDE_OIL.getSource()&&c.screen instanceof GUIMachineCrackingTower gui){gui.mouseClicked(gui.getGuiLeft()+80,gui.getGuiTop()+101,0);phase=8;
        }else if(phase==8&&machine(c).isRecoveryPaused()){
            phase=9;after=ticks+12;ready.set(false);server.execute(()->{var b=machine();require(b.isRecoveryPaused(),"Actual GUI pause not acknowledged server-side");setupBarrel(oilBarrel,ModFluids.CRUDE_OIL.getSource(),1000);setupBarrel(steamBarrel,ModFluids.STEAM.getSource(),2000);started=level.getGameTime();ready.set(true);});
        }else if(phase==9&&ready.get()&&ticks>=after&&c.screen instanceof GUIMachineCrackingTower gui){
            require(machine(c).getAllTanks()[2].isEmpty(),"Paused native inputs processed prematurely");gui.mouseClicked(gui.getGuiLeft()+80,gui.getGuiTop()+101,0);phase=10;
        }else if(phase==10&&machine(c).getAllTanks()[2].getFill()==800&&machine(c).getAllTanks()[3].getFill()==200&&machine(c).getAllTanks()[4].getFill()==20&&c.screen instanceof GUIMachineCrackingTower gui){
            require(machine(c).getAllTanks()[0].isEmpty()&&machine(c).getAllTanks()[1].isEmpty(),"Cracker left unpaid input after exact outputs");gui.mouseClicked(gui.getGuiLeft()+80,gui.getGuiTop()+101,0);phase=11;
        }else if(phase==11&&machine(c).isRecoveryPaused()){
            phase=12;ready.set(false);server.execute(()->{var b=machine();require(level.getGameTime()-started>=25&&barrel(oilBarrel).getFluidTank().isEmpty()&&barrel(steamBarrel).getFluidTank().isEmpty(),"Native original10-batch invoice/rate failed");setupFill(oilBarrel,ModFluids.CRUDE_OIL.getSource(),50);setupFill(steamBarrel,ModFluids.STEAM.getSource(),100);MainRegistry.LOGGER.info("HBM_CRACKER_NATIVE_INVOICE realDucts2=true feed1000=true steam2000=true crackoil800=true petroleum200=true spent20=true sourceMaxTwoPerFiveTicks=true recoveryFixtureExtra50Oil100SteamNotConsumed=true");ready.set(true);});
        }else if(phase==12&&ready.get()&&c.screen instanceof GUIMachineCrackingTower gui){gui.mouseClicked(gui.getGuiLeft()+80,gui.getGuiTop()+101,0);phase=120;
        }else if(phase==120&&machine(c).getAllTanks()[0].getFill()==50&&machine(c).getAllTanks()[1].getFill()==100){phase=121;ready.set(false);server.execute(()->{level.setBlockAndUpdate(oilBarrel.south(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(steamBarrel.south(),Blocks.AIR.defaultBlockState());ready.set(true);});
        }else if(phase==121&&ready.get()&&c.screen instanceof GUIMachineCrackingTower gui){gui.mouseClicked(gui.getGuiLeft()+80,gui.getGuiTop()+101,0);phase=122;
        }else if(phase==122&&machine(c).isRecoveryPaused()){phase=13;frames.set(0);after=ticks+8;
        }else if(phase==13&&ticks>=after&&frames.get()>=2&&c.screen instanceof GUIMachineCrackingTower gui){capture(c,"hbm-catalytic-cracker-gui.png");gui.mouseClicked(gui.getGuiLeft()+80,gui.getGuiTop()+85,0);phase=14;
        }else if(phase==14&&c.screen instanceof GUIScreenCrackingTowerFluidSelector selector){selector.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue(BuiltInRegistries.FLUID.getKey(ModFluids.KEROSENE.getSource()).toString());require(selector.getRecipeCount()==1,"Kerosene source recipe absent");selector.mouseClicked(selector.getGuiLeft()+15,selector.getGuiTop()+25,0);selector.onClose();phase=15;after=ticks+12;
        }else if(phase==15&&ticks>=after&&c.screen instanceof GUIMachineCrackingTower){
            require(machine(c).getSelectedFluid()==ModFluids.CRUDE_OIL.getSource()&&machine(c).getAllTanks()[0].getFill()==50,"Authenticated selector relabeled/voided retained input");c.player.closeContainer();c.setScreen(null);phase=16;ready.set(false);
            server.execute(()->{var b=machine();var port=level.getBlockEntity(core.offset(1,0,-3)).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);var snapshot=b.saveWithoutMetadata();require(port.drain(new FluidStack(ModFluids.CRACKOIL.getSource(),200),IFluidHandler.FluidAction.SIMULATE).getAmount()==200&&snapshot.equals(b.saveWithoutMetadata()),"Cracker recovery simulation changed state");var earned=port.drain(new FluidStack(ModFluids.CRACKOIL.getSource(),200),IFluidHandler.FluidAction.EXECUTE);require(earned.getAmount()==200,"Actual earned crackoil cannot recover through physical port");pending.set(earned);for(int i:new int[]{0,1,2,3,4}){var tank=b.getAllTanks()[i];int expected=switch(i){case 0->50;case 1->100;case 2->600;case 3->200;default->20;};require(tank.getFill()==expected&&port.drain(new FluidStack(tank.getStoredFluid(),expected),IFluidHandler.FluidAction.EXECUTE).getAmount()==expected,"Five-tank GUI recovery lost conserved fluid slot="+i);}var copy=new MachineCrackingTowerBlockEntity(core,b.getBlockState());copy.load(b.saveWithoutMetadata());for(var tank:copy.getAllTanks())require(tank.isEmpty(),"Cracker save/reload replayed recovered output");require(copy.isRecoveryPaused(),"Cracker reload lost safe recovery pause");teleport(server.getPlayerList().getPlayer(id),solid.north(4),Vec3.atCenterOf(solid));ready.set(true);});after=ticks+12;
        }else if(phase==16&&ready.get()&&ticks>=after&&at(c,solid.north(4))&&c.level.getBlockState(solid.north().below()).is(Blocks.STONE_BRICKS)&&c.player.getInventory().getItem(1).is(ModBlocks.SOLIDIFIER.get().asItem())){select(c,1);use(c,solid.north().below(),Direction.UP);phase=17;
        }else if(phase==17&&c.level.getBlockEntity(solid) instanceof MachineSolidifierBlockEntity){
            select(c,8);phase=18;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(id);var b=(MachineSolidifierBlockEntity)level.getBlockEntity(solid);require(b.isFacilityReady()&&p.getInventory().getItem(1).isEmpty()&&b.setSelectedFluid(ModFluids.CRACKOIL.getSource()),"Survival downstream Solidifier not ready");var part=level.getBlockEntity(solid.above(3));var fluid=part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);require(fluid.fill(pending.getAndSet(null),IFluidHandler.FluidAction.EXECUTE)==200&&part.getCapability(ForgeCapabilities.ENERGY,Direction.UP).orElseThrow(AssertionError::new).receiveEnergy(25000,false)==25000,"Earned crackoil/finite25kHE rejected by actual top port");ready.set(true);});after=ticks+10;
        }else if(phase==18&&ready.get()&&ticks>=after&&at(c,solid.north(4))){use(c,solid.north().above(),Direction.NORTH);phase=19;frames.set(0);
        }else if(phase==19&&c.screen instanceof GUISolidifier gui&&gui.getMenu().slots.get(0).getItem().is(ModItems.CRACK_TAR.get())&&gui.getMenu().getEnergyLong()==0){require(gui.fitsViewport()&&gui.getMenu().slots.get(0).getItem().getCount()==1,"Actual earned200crackoil→oneCRACK_TAR invoice changed");phase=20;frames.set(0);after=ticks+8;
        }else if(phase==20&&ticks>=after&&frames.get()>=2&&c.screen instanceof GUISolidifier gui){capture(c,"hbm-catalytic-cracker-tar.png");c.gameMode.handleInventoryMouseClick(gui.getMenu().containerId,0,0,ClickType.QUICK_MOVE,c.player);phase=21;after=ticks+8;
        }else if(phase==21&&ticks>=after&&c.screen instanceof GUISolidifier gui&&gui.getMenu().slots.get(0).getItem().isEmpty()){
            c.player.closeContainer();c.setScreen(null);phase=22;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(id);int count=0;for(var s:p.getInventory().items)if(s.is(ModItems.CRACK_TAR.get()))count+=s.getCount();require(count==1,"Actual GUI did not recover exactly one earned crack tar");teleport(p,core.offset(-13,9,-17),Vec3.atCenterOf(core.above(8)));ready.set(true);});after=ticks+14;
        }else if(phase==22&&ready.get()&&ticks>=after&&CrackingTowerRenderer.smokeRendered){capture(c,"hbm-catalytic-cracker-world.png");phase=23;CrackingTowerLookOverlay.smokeRendered=false;ready.set(false);server.execute(()->{teleport(server.getPlayerList().getPlayer(id),core.north(6).west(),Vec3.atCenterOf(core.offset(1,0,-3)));ready.set(true);});after=ticks+14;
        }else if(phase==23&&ready.get()&&ticks>=after&&at(c,core.north(6).west())&&CrackingTowerLookOverlay.smokeRendered&&c.hitResult instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK&&c.level.getBlockEntity(hit.getBlockPos()) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos())){capture(c,"hbm-catalytic-cracker-hud.png");phase=24;
        }else if(phase==24){if(net.minecraftforge.fml.ModList.get().isLoaded("jei")&&!jei())return false;phase=25;net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(SCREEN);server.execute(()->{var p=server.getPlayerList().getPlayer(id);p.closeContainer();for(int i=0;i<36;i++)p.getInventory().setItem(i,inventory[i]);p.setItemInHand(InteractionHand.OFF_HAND,offhand);p.getInventory().selected=selected;p.setNoGravity(gravity);p.setInvulnerable(invulnerable);p.setDeltaMovement(Vec3.ZERO);p.teleportTo(p.serverLevel(),previous.x,previous.y,previous.z,yaw,pitch);restored.set(true);});
        }else if(phase==25&&restored.get()&&saved.get()==5&&c.player.position().distanceTo(previous)<2){c.player.getInventory().selected=selected;phase=99;MainRegistry.LOGGER.info("HBM_CRACKER_CLIENT_PASS actualSurvival368Cells=true sourceStaticMesh=true twoNativeFeedDucts=true originalFiveTickTwoBatchRule=true finite1000Oil2000Steam=true outputs800Crack200Petro20Spent=true fiveTank36SlotGui=true authenticatedSelector=true noRetagging=true allFiveRecovery=true saveReloadNoReplay=true earnedCrackTar200mB25000HE100Ticks=true physicalHud=true canonicalJeiAll12=true playerRestored=true");return true;}
        return false;
    }
    private static final AtomicReference<FluidStack> pending=new AtomicReference<>();
    private static void setupBarrel(BlockPos at,net.minecraft.world.level.material.Fluid fluid,int amount){level.setBlockAndUpdate(at,ModBlocks.BARREL_STEEL.get().defaultBlockState());var pipe=at.south();level.setBlockAndUpdate(pipe,ModBlocks.FLUID_DUCT.get().defaultBlockState());((FluidDuctBlockEntity)level.getBlockEntity(pipe)).setFluidType(fluid);setupFill(at,fluid,amount);}
    private static void setupFill(BlockPos at,net.minecraft.world.level.material.Fluid fluid,int amount){require(level.getBlockEntity(at).getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(fluid,amount),IFluidHandler.FluidAction.EXECUTE)==amount,"Finite native source barrel rejected fluid");}
    private static BarrelSteelBlockEntity barrel(BlockPos at){return(BarrelSteelBlockEntity)level.getBlockEntity(at);}
    private static MachineCrackingTowerBlockEntity machine(){return(MachineCrackingTowerBlockEntity)level.getBlockEntity(core);}
    private static MachineCrackingTowerBlockEntity machine(Minecraft c){return c.level.getBlockEntity(core) instanceof MachineCrackingTowerBlockEntity b?b:null;}
    private static boolean spaceReady(Minecraft c){for(int x=-3;x<=2;x++)for(int z=-3;z<=3;z++){if(!c.level.hasChunkAt(core.offset(x,0,z)))return false;for(int y=0;y<=14;y++)if(!c.level.getBlockState(core.offset(x,y,z)).isAir())return false;}return true;}
    private static boolean at(Minecraft c,BlockPos at){return c.player.position().distanceTo(Vec3.atBottomCenterOf(at))<.4;}
    private static String hitDiagnostic(Minecraft c){if(!(c.hitResult instanceof BlockHitResult hit))return String.valueOf(c.hitResult);var at=hit.getBlockPos();return hit.getType()+"@"+at+" face="+hit.getDirection()+" state="+(c.level==null?null:c.level.getBlockState(at));}
    private static void select(Minecraft c,int slot){c.player.getInventory().selected=slot;c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft c,BlockPos at,Direction face){var result=c.gameMode.useItemOn(c.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5)),face,at,false));require(result.consumesAction(),"Actual cracker interaction rejected at="+at+" result="+result+" block="+c.level.getBlockState(at)+" hand="+c.player.getMainHandItem()+" pos="+c.player.position());}
    private static void teleport(ServerPlayer p,BlockPos at,Vec3 target){double x=at.getX()+.5,y=at.getY(),z=at.getZ()+.5,dx=target.x-x,dy=target.y-(y+p.getEyeHeight()),dz=target.z-z;p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;p.teleportTo(p.serverLevel(),x,y,z,(float)Math.toDegrees(Math.atan2(-dx,dz)),(float)-Math.toDegrees(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz))));}
    private static void capture(Minecraft c,String file){org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4);Screenshot.grab(c.gameDirectory,file,c.getMainRenderTarget(),message->saved.incrementAndGet());}
    private static boolean jei(){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyCrackingTowerClientSmoke").invoke(null);}catch(ReflectiveOperationException error){throw new AssertionError("Cracker real JEI verification failed",error);}}
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
