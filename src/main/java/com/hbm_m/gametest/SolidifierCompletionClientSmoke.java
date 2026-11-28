package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.client.model.SolidifierCompletionAssetChecks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUISolidifier;
import com.hbm_m.inventory.gui.GUIMachineMixer;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidificationRecipes;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Eleven naturally paid restored routes, followed by real uses of the earned tar, sand and fuels. */
public final class SolidifierCompletionClientSmoke {
    private static final List<String> ROUTES=List.of("mercury","slop","oil","crackoil","heavyoil","heavyoil_vacuum","bitumen","woodoil","lubricant","kerosene","balefire");
    // Eleven 100-world-tick reactions, two actual 200-tick furnace smelts,
    // plus bounded UI/transport/render acknowledgement slack. Client ticks
    // continue at20Hz when the integrated server falls behind: the old2000
    // cap expired eight frames after the final furnace capture despite all
    // eleven paid reactions and nine exact recoveries already being complete.
    // This remains a finite watchdog; no work or quantity oracle is relaxed.
    private static final int MAX_CLIENT_TICKS=2*(ROUTES.size()*100+2*200+500);
    private static int phase,ticks,after,route,selected,lastPhase=-1;
    private static BlockPos core,mixer,normal,bf,fallLand,fallSupport;
    private static Vec3 previous;private static float yaw,pitch,previousDose,previousRadEnv,previousRadBuf;private static boolean gravity,invulnerable;
    private static final ItemStack[] inventory=new ItemStack[36];private static ItemStack offhand=ItemStack.EMPTY;
    private static final AtomicBoolean ready=new AtomicBoolean(),restored=new AtomicBoolean(),sawFall=new AtomicBoolean();
    private static final AtomicBoolean recoveryProbeQueued=new AtomicBoolean(),recoveryAcknowledged=new AtomicBoolean();
    private static volatile String recoveryPending="none";
    private static long lastRecoveryPendingLog=Long.MIN_VALUE;
    private static final AtomicInteger frames=new AtomicInteger(),saved=new AtomicInteger();
    private static final Map<Item,Integer> recovered=new HashMap<>();
    private static volatile ServerLevel level;private static volatile boolean watchFall;
    private static volatile SolidificationRecipes.Entry active;private static long paid;private static long routeStart;
    private static final java.util.function.Consumer<net.minecraftforge.client.event.ScreenEvent.Render.Post> SCREEN=e->{if(e.getScreen() instanceof GUISolidifier||e.getScreen() instanceof GUIMachineMixer||e.getScreen() instanceof FurnaceScreen)frames.incrementAndGet();};
    private static final java.util.function.Consumer<TickEvent.LevelTickEvent> FALL=e->{if(watchFall&&e.phase==TickEvent.Phase.END&&e.level==level&&!e.level.getEntitiesOfClass(FallingBlockEntity.class,new AABB(fallLand).inflate(2,5,2),entity->entity.getBlockState().is(ModBlocks.OIL_SAND.get())).isEmpty())sawFall.set(true);};
    private SolidifierCompletionClientSmoke(){}

    public static boolean verify(Minecraft c){
        if(phase==99)return true;
        if(++ticks>MAX_CLIENT_TICKS)throw new AssertionError("Solidifier completion timeout phase="+phase+" route="+route+" ready="+ready+" screen="+c.screen+" paid="+paid+" recovery="+recoveryPending+" clientBudget="+MAX_CLIENT_TICKS);
        if(lastPhase!=phase){lastPhase=phase;MainRegistry.LOGGER.info("HBM_SOLIDIFIER_COMPLETION_PHASE phase={} route={} tick={}",phase,route,ticks);}
        var server=c.getSingleplayerServer();if(server==null||c.level==null||c.player==null)return false;var id=c.player.getUUID();
        if(phase==0){
            require(c.gameMode.getPlayerMode()==GameType.SURVIVAL,"Completion fixture requires actual Survival");
            previous=c.player.position();yaw=c.player.getYRot();pitch=c.player.getXRot();selected=c.player.getInventory().selected;
            core=new BlockPos(c.player.getBlockX()+128,Math.min(180,c.player.getBlockY()+8),c.player.getBlockZ()+128);mixer=core.east(12);normal=core.east(5);bf=core.east(7);fallLand=core.west(5);fallSupport=fallLand.east().above(3);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SCREEN);net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(FALL);
            phase=1;after=ticks+12;
            server.execute(()->{var p=server.getPlayerList().getPlayer(id);require(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"Server completion mode not Survival");p.closeContainer();previousDose=com.hbm_m.radiation.PlayerHandler.getPlayerRads(p);previousRadEnv=com.hbm_m.extprop.HbmLivingProps.getRadEnv(p);previousRadBuf=com.hbm_m.extprop.HbmLivingProps.getRadBuf(p);gravity=p.isNoGravity();invulnerable=p.isInvulnerable();p.setNoGravity(true);p.setInvulnerable(true);offhand=p.getOffhandItem().copy();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);for(int i=0;i<36;i++){inventory[i]=p.getInventory().getItem(i).copy();p.getInventory().setItem(i,ItemStack.EMPTY);}p.getInventory().setItem(0,new ItemStack(ModBlocks.SOLIDIFIER.get()));level=p.serverLevel();for(int x=-8;x<=15;x++)for(int z=-7;z<=8;z++)for(int y=-1;y<=7;y++)level.setBlockAndUpdate(core.offset(x,y,z),(y==-1?Blocks.STONE_BRICKS:Blocks.AIR).defaultBlockState());level.setBlockAndUpdate(normal,Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING,Direction.SOUTH));level.setBlockAndUpdate(bf,Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING,Direction.SOUTH));level.setBlockAndUpdate(mixer,ModBlocks.MIXER.get().defaultBlockState());teleport(p,core.south(4),Vec3.atCenterOf(core.above()));ready.set(true);});
        } else if(phase==1&&ready.get()&&ticks>=after&&spaceReady(c)&&at(c,core.south(4))&&c.player.getInventory().getItem(0).is(ModBlocks.SOLIDIFIER.get().asItem())){
            c.player.setNoGravity(true);c.player.setDeltaMovement(Vec3.ZERO);c.player.fallDistance=0;select(c,0);use(c,core.south().below(),Direction.UP);phase=2;
        } else if(phase==2&&machine(c)!=null){
            SolidifierCompletionAssetChecks.verify(c);select(c,8);phase=3;ready.set(false);
            server.execute(()->{var p=server.getPlayerList().getPlayer(id);require(p.getInventory().getItem(0).isEmpty()&&machine(level).isFacilityReady(),"Actual36-cell Survival placement unpaid/unformed");ready.set(true);});after=ticks+10;
        } else if(phase==3&&ready.get()&&ticks>=after){use(c,core.south().above(),Direction.SOUTH);phase=4;frames.set(0);after=ticks+8;
        } else if(phase==4&&ticks>=after&&frames.get()>=2&&c.screen instanceof GUISolidifier gui){require(gui.fitsViewport()&&gui.getMenu().slots.size()==41,"Original Solidifier41-slot viewport changed");stage(c);phase=51;
        } else if(phase==51&&ready.get()&&c.screen instanceof GUISolidifier gui&&active!=null&&gui.getMenu().getEnergyLong()>0&&machine(c).getTank().getFill()==active.inputAmount()&&machine(c).getTank().getStoredFluid()==active.input()&&gui.getMenu().slots.get(0).getItem().isEmpty()){phase=5;
        } else if(phase==5&&ready.get()&&c.screen instanceof GUISolidifier gui&&active!=null&&gui.getMenu().getEnergyLong()==0&&machine(c).getTank().isEmpty()&&!gui.getMenu().slots.get(0).getItem().isEmpty()){
            var out=gui.getMenu().slots.get(0).getItem();require(ItemStack.isSameItemSameTags(out,active.output())&&out.getCount()==active.output().getCount()&&gui.getMenu().getProgressTicks()==0,"Restored route produced wrong mass/paid work "+active.id());
            if(route==8){phase=50;frames.set(0);after=ticks+8;}else recover(c);
        } else if(phase==50&&ticks>=after&&frames.get()>=2&&c.screen instanceof GUISolidifier){capture(c,"hbm-solidifier-restored-gui.png");recover(c);
        } else if(phase==6){
            // QUICK_MOVE predicts a locally empty output before its network
            // packet necessarily reaches the integrated server. A direct
            // server.execute task can overtake that packet; only authoritative
            // output+inventory acknowledgement may advance the paid invoice.
            if(recoveryAcknowledged.get()){phase=7;ready.set(true);}else probeRecovery(c);
        } else if(phase==7&&ready.get()){
            if(route<ROUTES.size()){stage(c);phase=51;}else{c.player.closeContainer();c.setScreen(null);phase=8;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(id);var tar=take(p,ModItems.CRUDE_TAR.get(),1);var m=(MachineMixerBlockEntity)level.getBlockEntity(mixer);require(m.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).insertItem(1,tar,false).isEmpty()&&m.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(1000,false)==1000,"Earned tar cannot enter actual solid-only Mixer");teleport(p,mixer.south(3),Vec3.atCenterOf(mixer));ready.set(true);});after=ticks+10;}
        } else if(phase==8&&ready.get()&&ticks>=after&&at(c,mixer.south(3))){use(c,mixer,Direction.SOUTH);phase=9;frames.set(0);
        } else if(phase==9&&c.screen instanceof GUIMachineMixer gui&&((MachineMixerBlockEntity)c.level.getBlockEntity(mixer)).getTanks()[2].getFill()==50&&gui.getMenu().getEnergyLong()==0){
            var m=(MachineMixerBlockEntity)c.level.getBlockEntity(mixer);require(m.getTanks()[2].getStoredFluid()==ModFluids.BITUMEN.getSource()&&m.getTanks()[0].isEmpty()&&m.getTanks()[1].isEmpty()&&m.getInventory().getStackInSlot(1).isEmpty(),"Source earned tar1/1000HE did not make50BITUMEN without fluid input");phase=10;frames.set(0);after=ticks+8;
        } else if(phase==10&&ticks>=after&&frames.get()>=2&&c.screen instanceof GUIMachineMixer){
            capture(c,"hbm-solidifier-tar-mixer.png");c.player.closeContainer();c.setScreen(null);phase=11;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(id);require(p.getInventory().getItem(0).isEmpty(),"Earned OilSand transfer would overwrite QA inventory");p.getInventory().setItem(0,take(p,ModBlocks.OIL_SAND.get().asItem(),1));level.setBlockAndUpdate(fallSupport,Blocks.STONE_BRICKS.defaultBlockState());watchFall=true;teleport(p,fallLand.south(3).above(),Vec3.atCenterOf(fallSupport).add(-.5,0,0));ready.set(true);});after=ticks+10;
        } else if(phase==11&&ready.get()&&ticks>=after&&at(c,fallLand.south(3).above())&&c.player.getInventory().getItem(0).is(ModBlocks.OIL_SAND.get().asItem())&&c.level.getBlockState(fallSupport).is(Blocks.STONE_BRICKS)){
            select(c,0);use(c,fallSupport,Direction.WEST);phase=12;
        } else if(phase==12&&sawFall.get()&&c.level.getBlockState(fallLand).is(ModBlocks.OIL_SAND.get())){
            select(c,8);phase=13;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(id);require(p.getInventory().getItem(0).isEmpty()&&level.getBlockState(fallLand).is(ModBlocks.OIL_SAND.get()),"Earned fallingOilSand was not consumed/landed in real Survival");watchFall=false;teleport(p,normal.south(3),Vec3.atCenterOf(normal));ready.set(true);});after=ticks+10;
        } else if(phase==13&&ready.get()&&ticks>=after&&at(c,normal.south(3))){use(c,normal,Direction.SOUTH);phase=14;frames.set(0);
        } else if(phase==14&&c.screen instanceof FurnaceScreen gui&&gui.getMenu().slots.get(2).getItem().is(Items.IRON_INGOT)&&gui.getMenu().isLit()&&gui.getMenu().getLitProgress()>0){phase=15;frames.set(0);after=ticks+8;
        } else if(phase==15&&ticks>=after&&frames.get()>=2&&c.screen instanceof FurnaceScreen gui){require(gui.getMenu().slots.get(2).getItem().getCount()==1,"Normal source fuel gave incorrect smelt");capture(c,"hbm-solidifier-normal-furnace.png");c.player.closeContainer();c.setScreen(null);phase=16;ready.set(false);server.execute(()->{furnaceInvoice(normal,3200);teleport(server.getPlayerList().getPlayer(id),bf.south(3),Vec3.atCenterOf(bf));ready.set(true);});after=ticks+10;
        } else if(phase==16&&ready.get()&&ticks>=after&&at(c,bf.south(3))){use(c,bf,Direction.SOUTH);phase=17;frames.set(0);
        } else if(phase==17&&c.screen instanceof FurnaceScreen gui&&gui.getMenu().slots.get(2).getItem().is(Items.IRON_INGOT)&&gui.getMenu().isLit()&&gui.getMenu().getLitProgress()>0){phase=18;frames.set(0);after=ticks+8;
        } else if(phase==18&&ticks>=after&&frames.get()>=2&&c.screen instanceof FurnaceScreen){capture(c,"hbm-solidifier-balefire-furnace.png");c.player.closeContainer();c.setScreen(null);phase=19;ready.set(false);server.execute(()->{furnaceInvoice(bf,32000);require(paid==275000&&route==11,"Restored route finite HE invoice mismatch");teleport(server.getPlayerList().getPlayer(id),core.offset(-7,5,10),Vec3.atCenterOf(core.east(4).above()));ready.set(true);});after=ticks+12;
        } else if(phase==19&&ready.get()&&ticks>=after){capture(c,"hbm-solidifier-restored-world.png");phase=20;
        } else if(phase==20){if(net.minecraftforge.fml.ModList.get().isLoaded("jei")&&!jei())return false;phase=21;net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(SCREEN);net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(FALL);server.execute(()->{var p=server.getPlayerList().getPlayer(id);p.closeContainer();for(int i=0;i<36;i++)p.getInventory().setItem(i,inventory[i]);p.setItemInHand(InteractionHand.OFF_HAND,offhand);p.getInventory().selected=selected;com.hbm_m.extprop.HbmLivingProps.setRadEnv(p,previousRadEnv);com.hbm_m.extprop.HbmLivingProps.setRadBuf(p,previousRadBuf);com.hbm_m.radiation.PlayerHandler.setPlayerRads(p,previousDose);require(com.hbm_m.radiation.PlayerHandler.getPlayerRads(p)==previousDose,"QA prior radiation dose was not restored");p.setNoGravity(gravity);p.setInvulnerable(invulnerable);p.setDeltaMovement(Vec3.ZERO);p.teleportTo(p.serverLevel(),previous.x,previous.y,previous.z,yaw,pitch);restored.set(true);});
        } else if(phase==21&&restored.get()&&c.player.position().distanceTo(previous)<2&&saved.get()==5){c.player.getInventory().selected=selected;phase=99;MainRegistry.LOGGER.info("HBM_SOLIDIFIER_COMPLETION_CLIENT_PASS realSurvival36Cells=true restoredRoutes11=true natural100TickWorkEach=true finite275kHE=true exactMercury125FullNotTiny=true fourTarIdentities=true earnedOilSandPlacedAndFell=true earnedTarTo50Bitumen20t1000HE=true earnedNormalAndBfActuallyBurn=true realFurnaceLitBarsAndIron=true originalIconsAndAllCatalogFont=true realGuiRecovery=true screenshotsSettled=true priorPlayerRadiationRestored=true bfNeverCarriedInPlayerInventory=true restoredPlayer=true");return true;}
        return false;
    }
    private static void stage(Minecraft c){ready.set(false);var server=c.getSingleplayerServer();server.execute(()->{var b=machine(level);require(b.getTank().isEmpty()&&b.getEnergyStored()==0&&b.getInventory().getStackInSlot(0).isEmpty(),"Next source route would overwrite retained resources");active=SolidificationRecipes.get(recipeId("solidification/"+ROUTES.get(route)));require(active!=null&&b.setSelectedFluid(active.input()),"Missing actual restored source route "+ROUTES.get(route));var part=level.getBlockEntity(core.above(3));require(part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new).fill(new FluidStack(active.input(),active.inputAmount()),IFluidHandler.FluidAction.EXECUTE)==active.inputAmount()&&part.getCapability(ForgeCapabilities.ENERGY,Direction.UP).orElseThrow(AssertionError::new).receiveEnergy(25000,false)==25000,"Actual physical top port rejected finite restored input/HE");routeStart=level.getGameTime();ready.set(true);});}
    private static void recover(Minecraft c){if(route<9){ready.set(false);recoveryAcknowledged.set(false);recoveryPending="awaiting authoritative QUICK_MOVE route="+route+" recipe="+active.id();c.gameMode.handleInventoryMouseClick(c.player.containerMenu.containerId,0,0,ClickType.QUICK_MOVE,c.player);phase=6;}else{phase=7;ready.set(false);c.getSingleplayerServer().execute(()->{var b=machine(level);var output=level.getBlockEntity(core.above(3)).getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.UP).orElseThrow(AssertionError::new).extractItem(0,64,false);require(ItemStack.isSameItemSameTags(output,active.output())&&output.getCount()==1,"Earned solid fuel automation lost product");var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)level.getBlockEntity(route==9?normal:bf);furnace.setItem(0,new ItemStack(Items.IRON_ORE));furnace.setItem(1,output);invoice();route++;ready.set(true);});}}
    private static void probeRecovery(Minecraft c){
        if(recoveryAcknowledged.get()||!recoveryProbeQueued.compareAndSet(false,true))return;var server=c.getSingleplayerServer();var playerId=c.player.getUUID();var expectedRoute=route;var expectedRecipe=active;
        server.execute(()->{try{
            if(recoveryAcknowledged.get())return;
            var player=server.getPlayerList().getPlayer(playerId);require(player!=null&&route==expectedRoute&&active==expectedRecipe,"Recovery probe crossed its original player/recipe generation");var be=machine(level);var output=expectedRecipe.output();int before=recovered.getOrDefault(output.getItem(),0),expected=before+output.getCount(),actual=count(player,output.getItem());var remaining=be.getInventory().getStackInSlot(0).copy();
            recoveryPending="route="+expectedRoute+" recipe="+expectedRecipe.id()+" expectedPlayerCount="+expected+" actualPlayerCount="+actual+" serverOutput="+remaining+" serverEpoch="+level.getGameTime();
            require(actual<=expected,"Actual GUI recovery duplicated restored material: "+recoveryPending);require(remaining.isEmpty()||ItemStack.isSameItemSameTags(remaining,output)&&remaining.getCount()==output.getCount(),"Actual GUI recovery left an unexpected server product: "+recoveryPending);
            if(remaining.isEmpty()&&actual==expected){recovered.put(output.getItem(),expected);invoice();route++;MainRegistry.LOGGER.info("HBM_SOLIDIFIER_GUI_RECOVERY_ACK {}",recoveryPending);recoveryAcknowledged.set(true);}
            else if(lastRecoveryPendingLog==Long.MIN_VALUE||level.getGameTime()-lastRecoveryPendingLog>=20){lastRecoveryPendingLog=level.getGameTime();MainRegistry.LOGGER.info("HBM_SOLIDIFIER_GUI_RECOVERY_PENDING {}",recoveryPending);}
        }finally{recoveryProbeQueued.set(false);}});
    }
    private static void invoice(){var b=machine(level);require(b.getEnergyStored()==0&&b.getTank().isEmpty()&&b.getProgressTicks()==0&&level.getGameTime()-routeStart>=99,"Restored route did not pay natural100ticks/25kHE "+active.id());paid+=25000;MainRegistry.LOGGER.info("HBM_SOLIDIFIER_RESTORED_ROUTE_PASS id={} inputMb={} traitTuPerBucket={} paidHE=25000 actualWorldTicks={}",active.id(),active.inputAmount(),active.sourceEnergyPerBucket(),level.getGameTime()-routeStart);}
    private static void furnaceInvoice(BlockPos at,int fullBurn){var b=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)level.getBlockEntity(at);var tag=b.saveWithoutMetadata();int remaining=tag.getInt("BurnTime");require(b.getItem(0).isEmpty()&&b.getItem(1).isEmpty()&&b.getItem(2).is(Items.IRON_INGOT)&&b.getItem(2).getCount()==1&&remaining>0&&remaining<fullBurn&&level.getBlockState(at).getValue(FurnaceBlock.LIT),"Actual earned source fuel failed vanilla smelting/burn persistence at "+at+" burn="+remaining);}
    private static ItemStack take(ServerPlayer p,Item item,int amount){for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(item)&&p.getInventory().getItem(i).getCount()>=amount)return p.getInventory().removeItem(i,amount);throw new AssertionError("Actual earned product not present "+item);}
    private static int count(ServerPlayer p,Item item){int total=0;for(var stack:p.getInventory().items)if(stack.is(item))total+=stack.getCount();return total;}
    private static MachineSolidifierBlockEntity machine(Minecraft c){return c.level.getBlockEntity(core) instanceof MachineSolidifierBlockEntity b?b:null;}private static MachineSolidifierBlockEntity machine(ServerLevel l){return(MachineSolidifierBlockEntity)l.getBlockEntity(core);}
    private static boolean spaceReady(Minecraft c){for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){var at=core.offset(x,0,z);if(!c.level.hasChunkAt(at))return false;for(int y=0;y<4;y++)if(!c.level.getBlockState(at.above(y)).isAir())return false;}return c.level.getBlockState(core.south().below()).is(Blocks.STONE_BRICKS);}
    private static boolean at(Minecraft c,BlockPos at){return c.player.position().distanceTo(Vec3.atBottomCenterOf(at))<.5;}
    private static void select(Minecraft c,int slot){c.player.getInventory().selected=slot;c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft c,BlockPos at,Direction face){var result=c.gameMode.useItemOn(c.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5)),face,at,false));require(result.consumesAction(),"Actual restored source use rejected "+at+"="+result);}
    private static void teleport(ServerPlayer p,BlockPos at,Vec3 target){double x=at.getX()+.5,y=at.getY(),z=at.getZ()+.5,dx=target.x-x,dy=target.y-(y+p.getEyeHeight()),dz=target.z-z;p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;p.teleportTo(p.serverLevel(),x,y,z,(float)Math.toDegrees(Math.atan2(-dx,dz)),(float)-Math.toDegrees(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz))));}
    private static net.minecraft.resources.ResourceLocation recipeId(String path){return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static void capture(Minecraft c,String file){org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4);Screenshot.grab(c.gameDirectory,file,c.getMainRenderTarget(),message->saved.incrementAndGet());}
    private static boolean jei(){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifySolidifierCompletionClientSmoke").invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError("Actual restored source JEI verification failed",e);}}
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
