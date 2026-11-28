package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCombinationOvenBlock;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.client.model.SteamFacilityModelChecks;
import com.hbm_m.client.render.implementations.CombinationOvenRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineCombinationOven;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.multiblock.PartRole;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.*;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** One genuine Survival furnace; naturally paid dual, item-only and fluid-only source reactions. */
public final class CombinationFacilityClientSmoke {
    private static volatile int phase, route;
    private static int ticks, after, lastPhase=-1, selected;
    private static BlockPos core;
    private static volatile ServerLevel level;
    private static final AtomicBoolean ready=new AtomicBoolean(), confirmed=new AtomicBoolean(), probing=new AtomicBoolean(), restored=new AtomicBoolean();
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private static final AtomicInteger frames=new AtomicInteger(), saved=new AtomicInteger();
    private static volatile long observedEpoch=Long.MIN_VALUE, sourceEpoch=Long.MIN_VALUE, since=Long.MIN_VALUE;
    private static final long[] work=new long[3];
    private static volatile boolean watching;
    private static volatile String diagnostic="not observed";
    private static volatile SoundInstance lastSound;
    private static boolean soundActive;
    private static long idleFlameEpoch;
    private static Vec3 previous;
    private static float yaw,pitch,health,absorption,saturation,dose,radEnv,radBuf;
    private static int food,fire;
    private static boolean gravity,invulnerable;
    private static List<MobEffectInstance> effects;
    private static final ItemStack[] inventory=new ItemStack[36];
    private static ItemStack offhand=ItemStack.EMPTY;
    private static final java.util.function.Consumer<net.minecraftforge.client.event.ScreenEvent.Render.Post> SCREEN=e->{if(e.getScreen() instanceof GUIMachineCombinationOven)frames.incrementAndGet();};
    private static final java.util.function.Consumer<net.minecraftforge.client.event.sound.PlaySoundSourceEvent> SOUND=e->{var sound=e.getSound();if(core!=null&&sound.getLocation().equals(com.hbm_m.sound.ModSounds.COMBINATION_OPERATE.getId())&&!sound.isLooping()&&sound.getPitch()==.5F&&sound.getVolume()==.25F&&Math.abs(sound.getX()-core.getX()-.5)<1&&Math.abs(sound.getZ()-core.getZ()-.5)<1)lastSound=sound;};
    private static final java.util.function.Consumer<net.minecraftforge.event.TickEvent.LevelTickEvent> HEAT=e->{
        if(!watching||e.phase!=net.minecraftforge.event.TickEvent.Phase.END||e.level!=level||!(level.getBlockEntity(core) instanceof MachineCombinationOvenBlockEntity be))return;
        guarded(()->{long epoch=be.getLastProcessEpoch();if(epoch!=observedEpoch){observedEpoch=epoch;work[route]+=be.getLastHeatConsumed();require(work[route]<=(route==0?640000:20000),"Combination charged more than the exact source work");}});
    };
    private CombinationFacilityClientSmoke(){}

    public static boolean verify(Minecraft client){
        if(phase==99)return true;if(failure.get()!=null)throw new AssertionError("Combination facility server observation failed",failure.get());
        require(++ticks<=4000,"Combination facility timeout phase="+phase+" route="+route+" work="+Arrays.toString(work)+" state="+diagnostic);
        var server=client.getSingleplayerServer();if(server==null||client.player==null||client.level==null)return false;var uuid=client.player.getUUID();
        if(lastPhase!=phase){lastPhase=phase;MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_PHASE phase={} route={} tick={}",phase,route,ticks);}
        if(lastSound!=null&&client.getSoundManager().isActive(lastSound))soundActive=true;
        if(phase==0){
            require(client.gameMode.getPlayerMode()==GameType.SURVIVAL,"Combination witness requires actual Survival");
            previous=client.player.position();yaw=client.player.getYRot();pitch=client.player.getXRot();selected=client.player.getInventory().selected;
            core=new BlockPos(client.player.getBlockX()+192,Math.min(170,client.player.getBlockY()+8),client.player.getBlockZ()-192);
            assets(client);MinecraftForge.EVENT_BUS.addListener(SCREEN);MinecraftForge.EVENT_BUS.addListener(SOUND);MinecraftForge.EVENT_BUS.addListener(HEAT);advance(1);after=ticks+15;
            server.execute(()->guarded(()->prepare(server.getPlayerList().getPlayer(uuid))));
        }else if(phase==1&&ready.get()&&ticks>=after){
            client.player.setNoGravity(true);client.player.setDeltaMovement(Vec3.ZERO);select(client,0);
            observe(client,()->placement(level,server.getPlayerList().getPlayer(uuid)));
            if(confirmed.get()&&placement(client.level,client.player)){use(client,core.north().below(),Direction.UP);advance(2);}
        }else if(phase==2&&be(client)!=null){
            observe(client,()->{var player=server.getPlayerList().getPlayer(uuid);var be=oven();if(!be.isFacilityReady())return false;require(player.getInventory().getItem(0).isEmpty()&&be.getBlockState().getValue(MachineCombinationOvenBlock.FACING)==Direction.NORTH&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Survival placement did not pay/form a source thermal-only controller");int parts=0;for(int y=0;y<2;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0){require(level.getBlockEntity(core.offset(x,y,z)) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos())&&part.getPartRole()==PartRole.FLUID_CONNECTOR,"Source18-cell ownership missing");parts++;}require(parts==17&&be.getConnectionPositions().size()==33,"Source17proxies/33lateral-top connections changed");MainRegistry.LOGGER.info("HBM_COMBINATION_PLACEMENT_PASS actualSurvivalItem=true facadeOffset1=true cells18=true ownedProxies17=true originalConnections33=true noFE=true");return true;});
            if(confirmed.get()){select(client,8);advance(201);}
        }else if(phase==201){
            observe(client,()->canUse(level,server.getPlayerList().getPlayer(uuid)));
            if(confirmed.get()&&canUse(client.level,client.player)){use(client,core.north(),Direction.NORTH);advance(3);frames.set(0);}
        }else if(phase==3&&frames.get()>=2&&client.screen instanceof GUIMachineCombinationOven gui){
            checkGui(gui);capture(client,"hbm-combination-facility-gui.png");quick(client,find(gui,ModItems.WOOD_BRIQUETTE.get()));advance(4);
        }else if(phase==4){
            observe(client,()->{var player=server.getPlayerList().getPlayer(uuid);var be=oven();if(be.getInventory().getStackInSlot(0).getCount()!=32||count(player,ModItems.WOOD_BRIQUETTE.get())!=0)return false;if(since==Long.MIN_VALUE)since=level.getGameTime();require(be.getProgress()==0&&be.getHeat()==0&&!be.isActive()&&be.getTank().isEmpty()&&work[0]==0,"Cold facility manufactured source work");return level.getGameTime()-since>=10;});
            if(confirmed.get()){advance(5);since=Long.MIN_VALUE;server.execute(()->guarded(()->{var be=oven();be.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.setBlockAndUpdate(core.offset(x,-1,z),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(core.below(),ModBlocks.HEATEX.get().defaultBlockState());var source=(HeatExBlockEntity)level.getBlockEntity(core.below());require(source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),5000),IFluidHandler.FluidAction.EXECUTE)==5000,"Real finite5000hot coolant rejected");sourceEpoch=level.getGameTime();}));}
        }else if(phase==5){
            observe(client,()->{var be=oven();var source=(HeatExBlockEntity)level.getBlockEntity(core.below());if(source==null||be.getHeat()==0)return false;if(since==Long.MIN_VALUE)since=level.getGameTime();require(be.getProgress()==0&&work[0]==0&&be.getInventory().getStackInSlot(0).getCount()==32&&be.getTank().isEmpty(),"Explicit solid-output obstruction charged a source batch");return level.getGameTime()-since>=10;});
            if(confirmed.get()){advance(6);ready.set(false);client.player.closeContainer();client.setScreen(null);server.execute(()->guarded(()->{var be=oven();var obstruction=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(1,64,false);require(obstruction.is(Items.DIRT)&&obstruction.getCount()==64,"Explicit non-earned obstruction could not be recovered");MainRegistry.LOGGER.info("HBM_COMBINATION_BACKPRESSURE_PASS coldWork0=true hotBlockedWork0=true explicitDirtBaselineNotEarned=true actualOutputRecovery=true");teleport(server.getPlayerList().getPlayer(uuid),core.north(5).above(2),Vec3.atCenterOf(core.above(3)));ready.set(true);}));after=ticks+10;}
        }else if(phase==6&&ready.get()&&ticks>=after&&core.equals(CombinationOvenRenderer.lastFlameCore)&&CombinationOvenRenderer.lastFlameEpoch>=client.level.getGameTime()-4&&soundActive){
            capture(client,"hbm-combination-facility-active.png");advance(7);ready.set(false);server.execute(()->guarded(()->{teleport(server.getPlayerList().getPlayer(uuid),core.north(4),Vec3.atCenterOf(core.north()));ready.set(true);}));after=ticks+12;
        }else if(phase==7&&ready.get()&&ticks>=after){
            observe(client,()->canUse(level,server.getPlayerList().getPlayer(uuid)));
            if(confirmed.get()&&canUse(client.level,client.player)){use(client,core.north(),Direction.NORTH);advance(8);}
        }
        else if(phase==8&&client.screen instanceof GUIMachineCombinationOven gui&&gui.getMenu().slots.get(1).getItem().getCount()==32&&gui.getMenu().getBlockEntity().getTank().getFill()==16000){
            checkGui(gui);quick(client,find(gui,ModItems.FLUID_BARREL.get()));advance(9);
        }else if(phase==9&&client.screen instanceof GUIMachineCombinationOven gui&&gui.getMenu().slots.get(3).hasItem()&&gui.getMenu().getBlockEntity().getTank().isEmpty()){
            var fluid=FluidBarrelItem.getFluid(gui.getMenu().slots.get(3).getItem());require(fluid.getFluid()==ModFluids.WOODOIL.getSource()&&fluid.getAmount()==16000&&gui.getMenu().getBlockEntity().getTank().isEmpty(),"Real container slots did not collect the earned16kwood oil");advance(90);frames.set(0);after=ticks+8;
        }else if(phase==90&&ticks>=after&&frames.get()>=2&&client.screen instanceof GUIMachineCombinationOven){
            capture(client,"hbm-combination-facility-container.png");quick(client,1);quick(client,3);advance(10);
        }else if(phase==10){
            observe(client,()->{var player=server.getPlayerList().getPlayer(uuid);var be=oven();if(!be.getInventory().getStackInSlot(1).isEmpty()||!be.getInventory().getStackInSlot(3).isEmpty()||count(player,Items.CHARCOAL)!=32)return false;var barrels=player.getInventory().items.stream().filter(stack->stack.is(ModItems.FLUID_BARREL.get())).toList();if(barrels.size()!=1)return false;var fluid=FluidBarrelItem.getFluid(barrels.get(0));require(fluid.getFluid()==ModFluids.WOODOIL.getSource()&&fluid.getAmount()==16000&&work[0]==640000&&be.getInventory().getStackInSlot(2).isEmpty()&&be.getTank().isEmpty(),"Authoritative full source container invoice lost material/work");ledger();return true;});
            if(confirmed.get()){MainRegistry.LOGGER.info("HBM_COMBINATION_CONTAINER_PASS actualGuiSlots2to3=true fullRealBarrel16000=true earned32WoodBriquettesTo32Charcoal=true sourcePaid640000TU=true noInjectedOutput=true");route=1;quick(client,find((GUIMachineCombinationOven)client.screen,ModItems.CRUDE_TAR.get()));advance(11);}
        }else if(phase==11&&client.screen instanceof GUIMachineCombinationOven gui&&gui.getMenu().slots.get(1).getItem().is(ModItems.PETROLEUM_COKE.get())){
            require(gui.getMenu().slots.get(1).getItem().getCount()==1&&gui.getMenu().getBlockEntity().getTank().isEmpty(),"Item-only source tar fabricated a fluid coproduct");advance(110);frames.set(0);after=ticks+8;
        }else if(phase==110&&ticks>=after&&frames.get()>=2&&client.screen instanceof GUIMachineCombinationOven){
            capture(client,"hbm-combination-facility-tar.png");quick(client,1);advance(12);
        }else if(phase==12){
            observe(client,()->oven().getInventory().getStackInSlot(1).isEmpty()&&count(server.getPlayerList().getPlayer(uuid),ModItems.PETROLEUM_COKE.get())==1&&work[1]==20000);
            if(confirmed.get()){route=2;quick(client,find((GUIMachineCombinationOven)client.screen,ModItems.POWDER_SODIUM.get()));advance(13);}
        }else if(phase==13&&client.screen instanceof GUIMachineCombinationOven gui&&gui.getMenu().getBlockEntity().getTank().getFill()==100){
            require(gui.getMenu().slots.get(1).getItem().isEmpty()&&gui.getMenu().getBlockEntity().getTank().getStoredFluid()==ModFluids.SODIUM.getSource(),"Fluid-only sodium fabricated a solid output");advance(130);frames.set(0);after=ticks+8;
        }else if(phase==130&&ticks>=after&&frames.get()>=2&&client.screen instanceof GUIMachineCombinationOven){
            capture(client,"hbm-combination-facility-sodium.png");advance(14);since=Long.MIN_VALUE;
        }else if(phase==14){
            observe(client,()->{var be=oven();if(be.isActive())return false;if(since==Long.MIN_VALUE)since=level.getGameTime();require(work[0]==640000&&work[1]==20000&&work[2]==20000&&be.getProgress()==0&&be.getInventory().getStackInSlot(0).isEmpty()&&be.getTank().getFill()==100,"Optional source output bill/idle state changed");if(level.getGameTime()-since<10)return false;ledger();return true;});
            if(confirmed.get()&&be(client)!=null&&!be(client).isActive()){MainRegistry.LOGGER.info("HBM_COMBINATION_OPTIONAL_CLIENT_PASS actualTarItemOnly=true actualSodiumFluidOnly=true each20kTU=true noPhantomProducts=true totalPaid680000TU=true");client.player.closeContainer();client.setScreen(null);advance(15);ready.set(false);server.execute(()->guarded(()->{teleport(server.getPlayerList().getPlayer(uuid),core.north(5).above(2),Vec3.atCenterOf(core.above(2)));ready.set(true);}));after=ticks+100;idleFlameEpoch=CombinationOvenRenderer.lastFlameEpoch;}
        }else if(phase==15&&ready.get()&&ticks>=after){
            require((!core.equals(CombinationOvenRenderer.lastFlameCore)||CombinationOvenRenderer.lastFlameEpoch==idleFlameEpoch)&&(lastSound==null||!client.getSoundManager().isActive(lastSound)),"Idle source furnace retained flame or active short sound");capture(client,"hbm-combination-facility-idle.png");MainRegistry.LOGGER.info("HBM_COMBINATION_EFFECTS_PASS actualActiveFlameDraw=true sourceShortSoundObservedActive=true finishedFlameAndSoundStopped=true humanHearingNotClaimed=true");advance(16);
        }else if(phase==16){
            if(net.minecraftforge.fml.ModList.get().isLoaded("jei")&&!jei())return false;
            MinecraftForge.EVENT_BUS.unregister(SCREEN);MinecraftForge.EVENT_BUS.unregister(SOUND);MinecraftForge.EVENT_BUS.unregister(HEAT);watching=false;advance(17);server.execute(()->guarded(()->restore(server.getPlayerList().getPlayer(uuid))));
        }else if(phase==17&&restored.get()&&saved.get()==6&&client.player.position().distanceTo(previous)<.1){
            client.player.getInventory().selected=selected;client.player.setNoGravity(gravity);client.player.setDeltaMovement(Vec3.ZERO);phase=99;MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_CLIENT_PASS actualSurvival18Cells=true original40Slot176x186Gui=true genuineContainerRecovery16000=true itemOnlyAndFluidOnlyPaid20k=true finite5000HotCoolant=true total680kWork=true originalModelsGuiFlameAndShortSound=true actual53SelectedJeiPages=true playerRestored=true");return true;
        }
        return false;
    }

    private static void prepare(ServerPlayer player){
        require(player.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"Server fixture must remain Survival");level=player.serverLevel();player.closeContainer();gravity=player.isNoGravity();invulnerable=player.isInvulnerable();health=player.getHealth();absorption=player.getAbsorptionAmount();food=player.getFoodData().getFoodLevel();saturation=player.getFoodData().getSaturationLevel();fire=player.getRemainingFireTicks();dose=com.hbm_m.radiation.PlayerHandler.getPlayerRads(player);radEnv=com.hbm_m.extprop.HbmLivingProps.getRadEnv(player);radBuf=com.hbm_m.extprop.HbmLivingProps.getRadBuf(player);effects=player.getActiveEffects().stream().map(MobEffectInstance::new).toList();player.setNoGravity(true);player.setInvulnerable(true);offhand=player.getOffhandItem().copy();player.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);for(int i=0;i<36;i++){inventory[i]=player.getInventory().getItem(i).copy();player.getInventory().setItem(i,ItemStack.EMPTY);}player.getInventory().setItem(0,new ItemStack(ModBlocks.COMBINATION_OVEN.get()));player.getInventory().setItem(1,new ItemStack(ModItems.WOOD_BRIQUETTE.get(),32));player.getInventory().setItem(2,new ItemStack(ModItems.CRUDE_TAR.get()));player.getInventory().setItem(3,new ItemStack(ModItems.POWDER_SODIUM.get()));player.getInventory().setItem(4,new ItemStack(ModItems.FLUID_BARREL.get()));var volume=new AABB(core.offset(-6,-1,-7),core.offset(7,8,7));level.getEntities((net.minecraft.world.entity.Entity)null,volume,e->!(e instanceof Player)&&volume.contains(e.position())).forEach(net.minecraft.world.entity.Entity::discard);for(int x=-6;x<=6;x++)for(int z=-7;z<=6;z++)for(int y=-1;y<=6;y++)level.setBlockAndUpdate(core.offset(x,y,z),(y==-1?Blocks.SEA_LANTERN:Blocks.AIR).defaultBlockState());level.setBlockAndUpdate(core.north().below(),Blocks.STONE_BRICKS.defaultBlockState());level.setBlockAndUpdate(core.north(4).below(),Blocks.STONE_BRICKS.defaultBlockState());teleport(player,core.north(4),Vec3.atCenterOf(core.north()));watching=true;ready.set(true);
    }
    private static boolean placement(Level world,Player player){var stack=player.getMainHandItem();if(!stack.is(ModBlocks.COMBINATION_OVEN.get().asItem()))return false;var clicked=core.north().below();var original=new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,new BlockHitResult(Vec3.atCenterOf(clicked).add(0,.5,0),Direction.UP,clicked,false));var adjusted=((BlockItem)stack.getItem()).updatePlacementContext(original);var state=adjusted==null?null:ModBlocks.COMBINATION_OVEN.get().getStateForPlacement(adjusted);boolean valid=adjusted!=null&&core.equals(adjusted.getClickedPos())&&state!=null&&state.getValue(MachineCombinationOvenBlock.FACING)==Direction.NORTH&&state.canSurvive(world,core)&&world.isUnobstructed(state,core,net.minecraft.world.phys.shapes.CollisionContext.of(player))&&player.position().distanceTo(Vec3.atBottomCenterOf(core.north(4)))<.1&&player.isNoGravity();diagnostic="placement side="+(world.isClientSide?"client":"server")+" valid="+valid+" pos="+player.position()+" state="+state;return valid;}
    private static boolean canUse(Level world,Player player){
        int owned=0;String missing="none";
        for(int y=0;y<2;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0){var at=core.offset(x,y,z);if(world.hasChunkAt(at)&&world.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos())&&part.getPartRole()==PartRole.FLUID_CONNECTOR)owned++;else if(missing.equals("none"))missing=at+"="+world.getBlockEntity(at);}
        boolean facility=false,access=false,live=false,sameLevel=false;
        if(world.getBlockEntity(core) instanceof MachineCombinationOvenBlockEntity be){facility=be.isFacilityReady();access=be.canPlayerAccess(player);live=be.isLoaded();sameLevel=be.getLevel()==player.level();}
        boolean valid=owned==17&&facility&&access&&player.getInventory().selected==8&&player.getMainHandItem().isEmpty()&&player.isNoGravity()&&player.position().distanceTo(Vec3.atBottomCenterOf(core.north(4)))<.1;
        diagnostic="use side="+(world.isClientSide?"client":"server")+" valid="+valid+" owned="+owned+" firstMissing="+missing+" facility="+facility+" access="+access+" live="+live+" sameLevel="+sameLevel+" spectator="+player.isSpectator()+" mayInteract="+world.mayInteract(player,core)+" pos="+player.position()+" slot="+player.getInventory().selected+" hand="+player.getMainHandItem();return valid;
    }
    private static void checkGui(GUIMachineCombinationOven gui){var slots=gui.getMenu().slots;require(gui.fitsViewport()&&slots.size()==40&&slots.get(2).x==136&&slots.get(2).y==18&&slots.get(3).x==136&&slots.get(3).y==54&&!slots.get(1).mayPlace(new ItemStack(Items.DIRT))&&!slots.get(3).mayPlace(new ItemStack(ModItems.FLUID_BARREL.get())),"Original176x186/four-slot container GUI contract changed");}
    private static void ledger(){var be=oven();var source=(HeatExBlockEntity)level.getBlockEntity(core.below());int cold=source.getTanks()[1].getFill(),hot=source.getTanks()[0].getFill();long paid=work[0]+work[1]+work[2],produced=300L*cold,remaining=source.getHeatStored()+be.getHeat(),loss=produced-remaining-paid;require(cold+hot==5000&&source.getTanks()[1].getStoredFluid()==ModFluids.COOLANT.getSource()&&loss>=0&&loss<=1600*(level.getGameTime()-sourceEpoch+1),"Finite Combination source heat/coolant invoice is unbalanced");MainRegistry.LOGGER.info("HBM_COMBINATION_THERMAL_INVOICE hotInput5000=true cold={} hotRetained={} producedTU={} paidTU={} retainedTU={} explicitDecayTU={} noWorkInjection=true",cold,hot,produced,paid,remaining,loss);}
    private static MachineCombinationOvenBlockEntity oven(){return(MachineCombinationOvenBlockEntity)level.getBlockEntity(core);}private static MachineCombinationOvenBlockEntity be(Minecraft c){return c.level.getBlockEntity(core) instanceof MachineCombinationOvenBlockEntity b?b:null;}
    private static void advance(int next){phase=next;confirmed.set(false);}private static void observe(Minecraft c,BooleanSupplier check){if(confirmed.get()||!probing.compareAndSet(false,true))return;int expected=phase;c.getSingleplayerServer().execute(()->{try{if(phase==expected&&!confirmed.get()&&check.getAsBoolean())confirmed.set(true);}catch(Throwable error){failure.compareAndSet(null,error);}finally{probing.set(false);}});}private static void guarded(Runnable work){try{work.run();}catch(Throwable error){failure.compareAndSet(null,error);}}
    private static int count(ServerPlayer p,Item item){int n=0;for(var stack:p.getInventory().items)if(stack.is(item))n+=stack.getCount();return n;}private static int find(GUIMachineCombinationOven gui,Item item){for(int i=4;i<gui.getMenu().slots.size();i++)if(gui.getMenu().slots.get(i).getItem().is(item))return i;throw new AssertionError("Actual GUI source item absent: "+item);}private static void quick(Minecraft c,int slot){c.gameMode.handleInventoryMouseClick(c.player.containerMenu.containerId,slot,0,ClickType.QUICK_MOVE,c.player);}private static void select(Minecraft c,int slot){c.player.getInventory().selected=slot;c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}private static void use(Minecraft c,BlockPos at,Direction side){require(c.gameMode.useItemOn(c.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(side.getNormal()).scale(.5)),side,at,false)).consumesAction(),"Real Combination use/placement rejected at "+at);}private static void teleport(ServerPlayer p,BlockPos at,Vec3 target){double x=at.getX()+.5,y=at.getY(),z=at.getZ()+.5,dx=target.x-x,dy=target.y-(y+p.getEyeHeight()),dz=target.z-z;p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;p.teleportTo(p.serverLevel(),x,y,z,(float)Math.toDegrees(Math.atan2(-dx,dz)),(float)-Math.toDegrees(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz))));}private static void capture(Minecraft c,String file){org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4);Screenshot.grab(c.gameDirectory,file,c.getMainRenderTarget(),m->saved.incrementAndGet());}private static boolean jei(){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyCombinationFacilityClientSmoke").invoke(null);}catch(ReflectiveOperationException error){throw new AssertionError(error);}}private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static void restore(ServerPlayer p){p.closeContainer();for(int i=0;i<36;i++)p.getInventory().setItem(i,inventory[i]);p.setItemInHand(InteractionHand.OFF_HAND,offhand);p.getInventory().selected=selected;p.removeAllEffects();for(var effect:effects)p.addEffect(new MobEffectInstance(effect));p.setHealth(health);p.setAbsorptionAmount(absorption);p.getFoodData().setFoodLevel(food);p.getFoodData().setSaturation(saturation);p.setRemainingFireTicks(fire);com.hbm_m.radiation.PlayerHandler.setPlayerRads(p,dose);com.hbm_m.extprop.HbmLivingProps.setRadEnv(p,radEnv);com.hbm_m.extprop.HbmLivingProps.setRadBuf(p,radBuf);p.setNoGravity(gravity);p.setInvulnerable(invulnerable);p.setDeltaMovement(Vec3.ZERO);p.teleportTo(p.serverLevel(),previous.x,previous.y,previous.z,yaw,pitch);restored.set(true);}
    private static void assets(Minecraft c){var bounds=SteamFacilityModelChecks.verify(c,ModBlocks.COMBINATION_OVEN.get(),Set.of());var hashes=Map.of("textures/block/machine/combination_oven.png","d0f12bd7901e92307403a23a56a6b6656537d6a80ec9a059cd4fe6ae44ac6fb2","textures/gui/processing/gui_furnace_combination.png","3962961e9154803d7071373a227ce222566ac67fef821e9c34e496227659c94c","textures/particle/rbmk_fire.png","fa14b655e196a0c12f787ee8ae6c22b5aa66a319872312a7cf479542c94b048e","sounds/block/combination_operate.ogg","9df5ffa3451b70346818d9993bfbabd1c7d8cf26cd3aa5d3990d7f813ec2b4f3");for(var e:hashes.entrySet())try(var stream=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m",e.getKey())).orElseThrow().open()){require(HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes())).equals(e.getValue()),"Original Combination artwork/audio changed: "+e.getKey());}catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError(error);}try(var reader=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","models/block/machines/combination_oven.obj")).orElseThrow().openAsReader()){var mesh=new java.io.BufferedReader(reader).lines().filter(line->!line.startsWith("mtllib ")&&!line.startsWith("usemtl ")).collect(java.util.stream.Collectors.joining("\n","","\n"));require(HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(mesh.getBytes(java.nio.charset.StandardCharsets.UTF_8))).equals("81c821f80c74e030c35125e2ab2e45a1badc5e92148fecf32a7bef83b8cd7beb"),"Original Combination geometry changed");}catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError(error);}MainRegistry.LOGGER.info("HBM_COMBINATION_ASSET_PASS bounds={} originalMeshAndSkin=true original176x186Gui=true sourceFlameAtlasAndShortAudio=true",bounds);}
}
