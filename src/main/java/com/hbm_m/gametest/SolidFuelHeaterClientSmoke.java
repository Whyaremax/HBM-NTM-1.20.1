package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.client.model.SolidFuelHeaterAssetChecks;
import com.hbm_m.client.render.implementations.SolidFuelHeaterRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.*;
import com.hbm_m.inventory.menu.HeatingOvenMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Two actual Survival heaters and full naturally elapsed coal burns, not accelerated or injected balances.
 * Explicit admin fixtures are empty ash/smoke infrastructure and finite24coal consumer inputs only. */
public final class SolidFuelHeaterClientSmoke {
    private static volatile int phase,variant;
    private static int ticks,after,lastPhase=-1,selected;
    private static BlockPos[] cores;
    private static volatile ServerLevel level;
    private static final AtomicBoolean prepared=new AtomicBoolean(),confirmed=new AtomicBoolean(),probing=new AtomicBoolean(),restored=new AtomicBoolean();
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private static final AtomicInteger frames=new AtomicInteger(),saved=new AtomicInteger();
    private static volatile String diagnostic="not prepared";
    private static volatile String serverHands="not observed";
    private static volatile int legacySlot=-1;
    private static int legacyVisibleTick=-1,legacyRenderBaseline=-1,legacySettledFrames,legacyLastCheckedFrame=-1;
    private static volatile boolean watching;
    private static final long[] consumerPaid=new long[2],consumerEpoch={Long.MIN_VALUE,Long.MIN_VALUE};
    private static Vec3 previous;
    private static float yaw,pitch,health,absorption,saturation,dose,radEnv,radBuf;
    private static int food,fire;
    private static boolean gravity,invulnerable;
    private static ParticleStatus particles;
    private static List<MobEffectInstance> effects;
    private static final ItemStack[] inventory=new ItemStack[36];
    private static ItemStack offhand;
    private static volatile long since=Long.MIN_VALUE;
    private static final java.util.function.Consumer<net.minecraftforge.client.event.ScreenEvent.Render.Post> SCREEN=e->{if(e.getScreen() instanceof GUIHeatingOven||e.getScreen() instanceof GUIAshpit)frames.incrementAndGet();};
    private static final java.util.function.Consumer<TickEvent.LevelTickEvent> WORK=e->{
        if(!watching||e.phase!=TickEvent.Phase.END||e.level!=level)return;
        guarded(()->{for(int i=0;i<2;i++)if(level.getBlockEntity(cores[i].above()) instanceof MachineCombinationOvenBlockEntity be&&consumerEpoch[i]!=be.getLastProcessEpoch()){
            consumerEpoch[i]=be.getLastProcessEpoch();consumerPaid[i]+=be.getLastHeatConsumed();
            require(consumerPaid[i]<=480000,"Consumer charged more than its explicitly finite24source inputs");
        }});
    };
    private SolidFuelHeaterClientSmoke(){}

    public static boolean verify(Minecraft c){
        if(phase==99)return true;if(failure.get()!=null)throw new AssertionError("Solid-fuel heater server proof failed",failure.get());
        // Firebox coal requires2001 real epochs; twofold allowance also covers menus,250oven epochs and36JEIpages.
        require(++ticks<=6000,"Solid heater timeout phase="+phase+" variant="+variant+" state="+diagnostic);
        var server=c.getSingleplayerServer();if(server==null||c.player==null||c.level==null)return false;var id=c.player.getUUID();
        if(lastPhase!=phase){lastPhase=phase;MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CLIENT_PHASE phase={} variant={} tick={}",phase,variant,ticks);}
        if(phase==0){
            if(c.screen!=null)return false;
            require(c.gameMode.getPlayerMode()==GameType.SURVIVAL,"Solid heater witness must be Survival");
            previous=c.player.position();yaw=c.player.getYRot();pitch=c.player.getXRot();selected=c.player.getInventory().selected;
            particles=c.options.particles().get();c.options.particles().set(ParticleStatus.ALL);
            var first=new BlockPos(c.player.getBlockX()+192,Math.min(170,c.player.getBlockY()+8),c.player.getBlockZ()+192);cores=new BlockPos[]{first,first.east(16)};
            SolidFuelHeaterAssetChecks.verify(c);MinecraftForge.EVENT_BUS.addListener(SCREEN);MinecraftForge.EVENT_BUS.addListener(WORK);
            advance(1);server.execute(()->guarded(()->prepare(server.getPlayerList().getPlayer(id))));
        }else if(phase==1&&prepared.get()){
            if(c.screen!=null||!c.level.hasChunkAt(core()))return false;
            c.player.setNoGravity(true);c.player.setDeltaMovement(Vec3.ZERO);select(c,variant);
            observe(c,()->placement(level,server.getPlayerList().getPlayer(id)));
            if(confirmed.get()&&placement(c.level,c.player)){sneakUse(c,core().north().below(),Direction.UP);advance(2);}
        }else if(phase==2){
            select(c,8);
            observe(c,()->formed(level,server.getPlayerList().getPlayer(id))&&heater().getConsumedFuelItems()==0&&server.getPlayerList().getPlayer(id).getInventory().getItem(variant).isEmpty());
            if(confirmed.get()&&formed(c.level,c.player)&&c.player.getInventory().getItem(variant).isEmpty()){
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PLACEMENT_PASS variant={} actualSurvivalItem=true source9Cells=true offset1=true actual8OwnedParts=true",name());
                use(c,core().north(),Direction.NORTH);frames.set(0);advance(3);
            }
        }else if(phase==3&&frames.get()>=2&&c.screen instanceof GUIHeatingOven gui){
            var cold=SolidFuelHeaterRenderer.SMOKE.get(core());
            if(cold==null||cold.on()||!cold.parts().contains(variant==0?"InnerEmpty":"Inner"))return false;
            checkGui(gui);require(gui.getMenu().getHeatStored()==0&&gui.getMenu().getMaxHeat()==(variant==0?100000:500000),"Cold source heat/cap word pairs wrong");
            int fuel=find(gui,Items.COAL);
            if(variant==0){mouse(gui,fuel,0);mouse(gui,0,1);mouse(gui,1,1);mouse(gui,fuel,0);}
            else quick(c,fuel);
            advance(4);
        }else if(phase==4&&c.screen instanceof GUIHeatingOven gui){
            observe(c,()->heater().getConsumedFuelItems()==1&&heater().getBurnTime()>0&&heater().getInventory().getStackInSlot(variant==0?1:0).is(Items.COAL));
            if(confirmed.get()&&gui.getMenu().isOn()&&gui.getMenu().slots.get(variant==0?1:0).hasItem()){
                quick(c,variant==0?1:0);advance(5);
            }
        }else if(phase==5&&c.screen instanceof GUIHeatingOven gui){
            observe(c,()->{
                var be=heater();return be.getConsumedFuelItems()==1&&be.getInventory().getStackInSlot(0).isEmpty()&&be.getInventory().getStackInSlot(1).isEmpty()
                        &&count(server.getPlayerList().getPlayer(id),Items.COAL)==(variant==0?3:2)&&be.getPlayersUsing()==1;
            });
            var frame=SolidFuelHeaterRenderer.SMOKE.get(core());
            if(confirmed.get()&&gui.getMenu().slots.get(0).getItem().isEmpty()&&gui.getMenu().slots.get(1).getItem().isEmpty()
                    &&gui.getMenu().getHeatStored()>=40000&&gui.getMenu().getHeatStored()<=gui.getMenu().getMaxHeat()
                    &&gui.getMenu().getMaxBurnTime()==(variant==0?2000:250)&&gui.getMenu().getBurnHeat()==(variant==0?200:1000)
                    &&gui.getMenu().getViewers()==1&&frame!=null&&frame.door()>=134&&frame.on()&&frame.parts().contains("InnerBurning")){
                checkGui(gui);capture(c,"hbm-solid-heater-"+name()+"-gui.png");
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_GUI_INPUT_ACK variant={} source38Slots176x168=true actualPickupOrShiftFeed=true queuedFuelRecovered=true freshAuthoritativeCoalItems={} heatAbove32767={} cap={} burn={} rate={} actualViewerDoor135=true",
                        name(),variant==0?3:2,gui.getMenu().getHeatStored(),gui.getMenu().getMaxHeat(),gui.getMenu().getBurnTime(),gui.getMenu().getBurnHeat());
                c.player.closeContainer();c.setScreen(null);after=ticks+25;advance(6);
            }
        }else if(phase==6&&ticks>=after){
            observe(c,()->heater().getPlayersUsing()==0&&heater().getConsumedFuelItems()==1);
            var frame=SolidFuelHeaterRenderer.SMOKE.get(core());
            if(confirmed.get()&&frame!=null&&frame.door()==0&&frame.on()&&c.screen==null){
                capture(c,"hbm-solid-heater-"+name()+"-world.png");advance(7);
                server.execute(()->guarded(()->{
                    level.setBlockAndUpdate(core().above(),ModBlocks.COMBINATION_OVEN.get().defaultBlockState());
                    var consumer=(MachineCombinationOvenBlockEntity)level.getBlockEntity(core().above());
                    require(consumer.isFacilityReady(),"Real above-core consumer did not form");
                    consumer.getInventory().setStackInSlot(0,new ItemStack(Items.COAL,24));watching=true;
                    MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CONSUMER_INPUT variant={} explicitFiniteInputCoal24=true noPositiveHeatOrWorkInjection=true nativeBelowCoreHeat=true",name());
                }));
            }
        }else if(phase==7){
            observe(c,()->level.getBlockEntity(core().above()) instanceof MachineCombinationOvenBlockEntity b&&b.getInventory().getStackInSlot(0).is(Items.COAL));
            if(confirmed.get()){
                if(variant==0){variant=1;advance(8);server.execute(()->guarded(()->teleport(server.getPlayerList().getPlayer(id),core().north(4),Vec3.atCenterOf(core().north()))));}
                else{advance(9);since=Long.MIN_VALUE;}
            }
        }else if(phase==8){
            if(c.screen==null&&c.player.position().distanceTo(Vec3.atBottomCenterOf(core().north(4)))<.1){advance(1);}
        }else if(phase==9){
            if(ticks%100==0)server.execute(()->guarded(()->{diagnostic="fullBurn firebox="+heater(0).getBurnTime()+"/"+heater(0).getConsumedFuelItems()+" oven="+heater(1).getBurnTime()+" paid="+Arrays.toString(consumerPaid);}));
            observe(c,()->{
                for(int i=0;i<2;i++)if(heater(i).getBurnTime()!=0||heater(i).isOn()||heater(i).getConsumedFuelItems()!=1)return false;
                if(since==Long.MIN_VALUE)since=level.getGameTime();
                if(level.getGameTime()-since<30)return false;
                for(int i=0;i<2;i++)invoice(i);
                return true;
            });
            if(confirmed.get()){variant=0;advance(10);server.execute(()->guarded(()->teleport(server.getPlayerList().getPlayer(id),core().north(4).below(),Vec3.atCenterOf(core().north().below()))));}
        }else if(phase==10){
            observe(c,()->server.getPlayerList().getPlayer(id).position().distanceTo(Vec3.atBottomCenterOf(core().north(4).below()))<.1);
            if(confirmed.get()&&c.screen==null&&c.player.position().distanceTo(Vec3.atBottomCenterOf(core().north(4).below()))<.1){use(c,core().north().below(),Direction.NORTH);frames.set(0);advance(11);}
        }else if(phase==11&&frames.get()>=2&&c.screen instanceof GUIAshpit gui){
            int slot=-1;for(int i=0;i<5;i++)if(gui.getMenu().slots.get(i).getItem().is(ModItems.COAL_ASH_POWDER.get()))slot=i;
            if(slot>=0){require(gui.fitsViewport(),"Real earned fuel ash drawer escaped viewport");capture(c,"hbm-solid-heater-"+name()+"-ash.png");quick(c,slot);advance(12);}
        }else if(phase==12){
            observe(c,()->count(server.getPlayerList().getPlayer(id),ModItems.COAL_ASH_POWDER.get())==(variant==0?1:2)&&count((MachineAshpitBlockEntity)level.getBlockEntity(core().below()),ModItems.COAL_ASH_POWDER.get())==0);
            if(confirmed.get()){
                c.player.closeContainer();c.setScreen(null);
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_ASH_INVENTORY_ACK variant={} actualTakeOnlyGuiRecovery=true earnedCoalAsh={} baseCredit2000=true",name(),variant==0?1:2);
                if(variant==0){variant=1;advance(10);server.execute(()->guarded(()->teleport(server.getPlayerList().getPlayer(id),core().north(4).below(),Vec3.atCenterOf(core().north().below()))));}
                else{variant=0;legacySlot=-1;advance(20);prepared.set(false);}
            }
        }else if(phase==20){
            c.player.setNoGravity(true);c.player.setDeltaMovement(Vec3.ZERO);
            if(legacySlot>=0&&c.player.getInventory().getItem(legacySlot).isEmpty()&&c.player.getOffhandItem().isEmpty())select(c,legacySlot);
            diagnostic="legacy variant="+variant+" screen="+c.screen+" emptySlot="+legacySlot+" clientBE="+c.level.getBlockEntity(core())+" pose="+c.player.position()
                    +" clientHands="+hands(c.player)+" serverHands="+serverHands+" frame="+SolidFuelHeaterRenderer.SMOKE.get(core());
            if(!prepared.get()){
                legacyVisibleTick=-1;legacyRenderBaseline=-1;legacySettledFrames=0;legacyLastCheckedFrame=-1;
                prepared.set(true);server.execute(()->guarded(()->{
                    level.destroyBlock(core().above(),false);level.destroyBlock(core(),false);
                    level.setBlockAndUpdate(core().north(),Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(core(),(variant==0?ModBlocks.FIREBOX:ModBlocks.HEATING_OVEN).get().defaultBlockState().setValue(SolidFuelHeaterBlock.FACING,Direction.NORTH));
                    require(legacy(level),"Explicit zero plain-block legacy fixture formed through neighboring stone");
                    var p=server.getPlayerList().getPlayer(id);
                    require(count(p,Items.COAL)==2&&count(p,ModItems.COAL_ASH_POWDER.get())==2,"Recovery fixture lost earned coal or ash");
                    legacySlot=emptyHotbar(p);
                    teleport(p,core().south(3),Vec3.atCenterOf(core()));
                }));
            }
            observe(c,()->{var p=server.getPlayerList().getPlayer(id);serverHands=hands(p);return legacy(level)&&legacyReady(level,p);});
            var frame=SolidFuelHeaterRenderer.SMOKE.get(core());
            if(confirmed.get()&&c.screen==null&&legacy(c.level)&&legacyReady(c.level,c.player)&&frame!=null&&frame.recovery()
                    &&core().equals(com.hbm_m.client.overlay.SolidFuelHeaterLookOverlay.smokeCore)){
                if(legacyCaptureSettled(c,frame)){
                    MainRegistry.LOGGER.info("HBM_SOLID_HEATER_LEGACY_CAPTURE_SETTLED variant={} visibleClientTicks={} actualRendererFrames={} aboveConsumer18CellsAirAndNoBe=true publicRenderQueueEmpty=true confirmedSettledFrames={} naturalActionbarAndParticleExpiry=true",
                            name(),ticks-legacyVisibleTick,frame.frames()-legacyRenderBaseline,legacySettledFrames);
                    capture(c,"hbm-solid-heater-"+name()+"-legacy.png");sneakUse(c,core(),Direction.SOUTH);since=Long.MIN_VALUE;advance(21);
                }
            }
        }else if(phase==21){
            observe(c,()->{require(legacy(level),"Blocked heater recovery changed stone, balances or footprint");if(since==Long.MIN_VALUE)since=level.getGameTime();return level.getGameTime()-since>=12;});
            if(confirmed.get()&&legacy(c.level)){advance(22);server.execute(()->guarded(()->level.setBlockAndUpdate(core().north(),Blocks.AIR.defaultBlockState())));}
        }else if(phase==22){
            observe(c,()->heater().isLegacyRecoveryMode()&&zero(heater())&&level.getBlockState(core().north()).isAir()&&legacyReady(level,server.getPlayerList().getPlayer(id)));
            if(confirmed.get()&&c.level.getBlockState(core().north()).isAir()&&legacyReady(c.level,c.player)){sneakUse(c,core(),Direction.SOUTH);advance(23);}
        }else if(phase==23){
            observe(c,()->heater().isFacilityReady()&&!heater().isLegacyRecoveryMode()&&zero(heater()));
            var frame=SolidFuelHeaterRenderer.SMOKE.get(core());
            if(confirmed.get()&&c.level.getBlockEntity(core()) instanceof SolidFuelHeaterBlockEntity be&&be.isFacilityReady()&&!be.isLegacyRecoveryMode()
                    &&frame!=null&&!frame.recovery()&&!frame.on()&&frame.parts().contains(variant==0?"InnerEmpty":"Inner")){
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_LEGACY_PASS variant={} explicitNonEarnedZeroFixture=true compactOriginalOneCellPreview=true actualRecoveryHud=true actualBlockedEmptyHandSneakUse=true neighborStonePreserved=true clearThenActual9CellRebuild=true zeroWorkAndHeat=true normalOriginalModelRestored=true",name());
                if(variant==0){variant=1;legacySlot=-1;prepared.set(false);advance(20);}else advance(13);
            }
        }else if(phase==13){
            if(Boolean.getBoolean("hbm_m.expectJei")&&!jei())return false;
            MinecraftForge.EVENT_BUS.unregister(SCREEN);MinecraftForge.EVENT_BUS.unregister(WORK);watching=false;c.options.particles().set(particles);
            advance(14);server.execute(()->guarded(()->restore(server.getPlayerList().getPlayer(id))));
        }else if(phase==14&&restored.get()&&saved.get()==8&&c.player.position().distanceTo(previous)<2){
            c.player.getInventory().selected=selected;c.player.setNoGravity(gravity);c.player.setDeltaMovement(Vec3.ZERO);
            phase=99;MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CLIENT_PASS actualTwoSurvival9CellPlacements=true original38Slot176x168Guis=true mouseAndShiftInputsAndRecovery=true actualHeatAboveShortRange=true viewersOnlySourceDoors=true bothOriginalBurningAndEmptyParts=true naturalFullCoal400200And251000TU=true finiteNativeConsumer=true realFuelAshAndNativeSmokeCapture=true actualEarnedAshGuiRecovery=true bothSafeLegacyRebuilds=true actualSourceFuelJei={} playerRestored=true",Boolean.getBoolean("hbm_m.expectJei"));return true;
        }
        return false;
    }

    private static void prepare(ServerPlayer p){
        level=p.serverLevel();p.closeContainer();gravity=p.isNoGravity();invulnerable=p.isInvulnerable();health=p.getHealth();absorption=p.getAbsorptionAmount();
        food=p.getFoodData().getFoodLevel();saturation=p.getFoodData().getSaturationLevel();fire=p.getRemainingFireTicks();dose=com.hbm_m.radiation.PlayerHandler.getPlayerRads(p);radEnv=com.hbm_m.extprop.HbmLivingProps.getRadEnv(p);radBuf=com.hbm_m.extprop.HbmLivingProps.getRadBuf(p);
        effects=p.getActiveEffects().stream().map(MobEffectInstance::new).toList();offhand=p.getOffhandItem().copy();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setNoGravity(true);p.setInvulnerable(true);
        for(int i=0;i<36;i++){inventory[i]=p.getInventory().getItem(i).copy();p.getInventory().setItem(i,ItemStack.EMPTY);}
        p.getInventory().setItem(0,new ItemStack(ModBlocks.FIREBOX.get()));p.getInventory().setItem(1,new ItemStack(ModBlocks.HEATING_OVEN.get()));p.getInventory().setItem(2,new ItemStack(Items.COAL,4));
        var area=new AABB(cores[0].offset(-7,-2,-7),cores[1].offset(9,27,8));level.getEntities((net.minecraft.world.entity.Entity)null,area,e->!(e instanceof Player)&&area.contains(e.position())).forEach(net.minecraft.world.entity.Entity::discard);
        for(int x=-7;x<=24;x++)for(int z=-7;z<=7;z++)for(int y=-2;y<=26;y++)level.setBlockAndUpdate(cores[0].offset(x,y,z),(y==-2?Blocks.SEA_LANTERN:Blocks.AIR).defaultBlockState());
        for(var at:cores){
            level.setBlockAndUpdate(at.below(),ModBlocks.ASHPIT.get().defaultBlockState());
            level.setBlockAndUpdate(at.east(5).below(),ModBlocks.ASHPIT.get().defaultBlockState());level.setBlockAndUpdate(at.east(5),ModBlocks.CHIMNEY_INDUSTRIAL.get().defaultBlockState());
            for(int i=2;i<=3;i++){var duct=at.east(i);level.setBlockAndUpdate(duct,ModBlocks.FLUID_DUCT.get().defaultBlockState());((FluidDuctBlockEntity)level.getBlockEntity(duct)).setFluidType(ModFluids.SMOKE.getSource());}
        }
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_FIXTURE emptyAshpitsAndChimneysAndDucts=true explicitlyNonEarnedInfrastructure=true playerFuelCoal4=true onlyOneConsumedPerHeater=true");
        teleport(p,core().north(4),Vec3.atCenterOf(core().north()));prepared.set(true);
    }
    private static void invoice(int i){
        var be=heater(i);var quote=Objects.requireNonNull(SolidFuelHeaterFuel.resolve(new ItemStack(Items.COAL),i==1));
        require(be.getConsumedFuelItems()==1&&be.getFuelPotentialTU()==quote.potentialTU()&&be.getFuelSpentTU()==quote.potentialTU()
                &&be.getGeneratedTU()==quote.potentialTU()&&be.getWastedTU()==0&&be.getHeldEpochs()==0&&be.getPulledTU()==0
                &&be.getHeatStored()+be.getLostTU()+be.getExportedTU()==quote.potentialTU(),"Actual full natural coal thermal invoice changed variant="+i);
        var pit=(MachineAshpitBlockEntity)level.getBlockEntity(cores[i].below());
        require(be.getGeneratedAsh(SolidFuelHeaterFuel.AshKind.COAL)==2000&&be.getDeliveredAsh(SolidFuelHeaterFuel.AshKind.COAL)==2000
                &&be.getVentedAsh(SolidFuelHeaterFuel.AshKind.COAL)==0&&pit.getFuelAshReceived(SolidFuelHeaterFuel.AshKind.COAL)==2000
                &&pit.getFuelAshItems(SolidFuelHeaterFuel.AshKind.COAL)==1&&pit.getFuelAshRemainder(SolidFuelHeaterFuel.AshKind.COAL)==0
                &&count(pit,ModItems.COAL_ASH_POWDER.get())==1,"Source coal ash credit was not physically delivered/processed");
        var chimney=(MachineChimneyIndustrialBlockEntity)level.getBlockEntity(cores[i].east(5));
        require(be.getGeneratedSmoke()>0&&be.getGeneratedSmoke()%12==0&&be.getVentedSmoke()==0&&be.getSmokeTank().isEmpty()
                &&be.getExtractedSmoke()==be.getGeneratedSmoke()&&chimney.getAcceptedSmoke()==be.getGeneratedSmoke()
                &&chimney.getCapturedSmoke()==be.getGeneratedSmoke()&&chimney.getVentedSmoke()==0,"Actual source twelve-face native smoke/ash capture invoice changed");
        var consumer=(MachineCombinationOvenBlockEntity)level.getBlockEntity(cores[i].above());
        int products=consumer.getInventory().getStackInSlot(1).getCount();
        require(products>0&&consumer.getInventory().getStackInSlot(1).is(ModItems.COAL_COKE.get())&&consumerPaid[i]==products*20000L+consumer.getProgress()
                &&consumer.getInventory().getStackInSlot(0).getCount()+products==24&&consumer.getTank().getFill()==products*100
                &&consumer.getHeat()+consumerPaid[i]<=be.getExportedTU(),"Real above-core finite24coal consumer lost paid work/products");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_NATURAL_INVOICE variant={} fuelCoal1=true sourceSpent={} generated={} exported={} retained={} idleDecay={} sourceAsh2000OneItem=true smoke={} nativeCaptured=true consumerPaid={} realCoke={} retainedConsumerCoal={} noHeatOrProgressInjection=true",
                i==0?"firebox":"oven",be.getFuelSpentTU(),be.getGeneratedTU(),be.getExportedTU(),be.getHeatStored(),be.getLostTU(),be.getGeneratedSmoke(),consumerPaid[i],products,consumer.getInventory().getStackInSlot(0).getCount());
    }
    private static boolean placement(Level world,Player p){
        if(!p.getMainHandItem().is((variant==0?ModBlocks.FIREBOX:ModBlocks.HEATING_OVEN).get().asItem()))return false;
        var at=core().north().below();var hit=new BlockHitResult(Vec3.atCenterOf(at).add(0,.5,0),Direction.UP,at,false);
        var context=((BlockItem)p.getMainHandItem().getItem()).updatePlacementContext(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,p.getMainHandItem(),hit));
        var state=context==null?null:((BlockItem)p.getMainHandItem().getItem()).getBlock().getStateForPlacement(context);
        boolean valid=context!=null&&core().equals(context.getClickedPos())&&state!=null&&state.getValue(SolidFuelHeaterBlock.FACING)==Direction.NORTH
                &&state.canSurvive(world,core())&&world.isUnobstructed(state,core(),net.minecraft.world.phys.shapes.CollisionContext.of(p))
                &&p.isNoGravity()&&p.position().distanceTo(Vec3.atBottomCenterOf(core().north(4)))<.1;
        diagnostic="placement side="+world.isClientSide+" valid="+valid+" state="+state+" pose="+p.position();return valid;
    }
    private static boolean formed(Level world,Player p){
        if(!(world.getBlockEntity(core()) instanceof SolidFuelHeaterBlockEntity be)||!be.isFacilityReady()||!be.canPlayerAccess(p))return false;
        int owned=0;for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(x!=0||z!=0)if(world.getBlockEntity(core().offset(x,0,z)) instanceof UniversalMachinePartBlockEntity part&&core().equals(part.getControllerPos()))owned++;
        return owned==8&&p.getMainHandItem().isEmpty()&&p.getInventory().selected==8&&p.position().distanceTo(Vec3.atBottomCenterOf(core().north(4)))<.1;
    }
    private static boolean zero(SolidFuelHeaterBlockEntity be){return be.getHeatStored()==0&&be.getConsumedFuelItems()==0&&be.getFuelPotentialTU()==0&&be.getFuelSpentTU()==0&&be.getGeneratedTU()==0&&be.getInventory().getStackInSlot(0).isEmpty()&&be.getInventory().getStackInSlot(1).isEmpty()&&!be.isOn();}
    private static boolean legacy(Level world){
        if(!(world.getBlockEntity(core()) instanceof SolidFuelHeaterBlockEntity be)||!be.isLegacyRecoveryMode()||be.isFacilityReady()||!zero(be)||!world.getBlockState(core().north()).is(Blocks.STONE))return false;
        var box=be.getBlockState().getShape(world,core()).bounds();if(box.minX!=0||box.minY!=0||box.minZ!=0||box.maxX!=1||box.maxY!=1||box.maxZ!=1)return false;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(world.getBlockEntity(core().offset(x,0,z)) instanceof UniversalMachinePartBlockEntity part&&core().equals(part.getControllerPos()))return false;
        return true;
    }
    private static boolean legacyReady(Level world,Player p){return legacySlot>=0&&world.getBlockEntity(core()) instanceof SolidFuelHeaterBlockEntity be&&be.canPlayerAccess(p)
            &&p.getMainHandItem().isEmpty()&&p.getOffhandItem().isEmpty()&&p.containerMenu.getCarried().isEmpty()
            &&p.getInventory().selected==legacySlot&&p.position().distanceTo(Vec3.atBottomCenterOf(core().south(3)))<.1;}
    private static boolean legacyCaptureSettled(Minecraft c,SolidFuelHeaterRenderer.Frame frame){
        if(legacyVisibleTick<0){legacyVisibleTick=ticks;legacyRenderBaseline=frame.frames();legacyLastCheckedFrame=frame.frames();}
        boolean air=true;
        for(int y=1;y<=2;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            var at=core().offset(x,y,z);
            if(!c.level.hasChunkAt(at)||!c.level.getBlockState(at).isAir()||c.level.getBlockEntity(at)!=null)air=false;
        }
        // Verified against the exact47.4.20 named jar: hasRenderedAllChunks delegates to
        // ChunkRenderDispatcher.isQueueEmpty. Do not force/hide/reset any world rendering.
        boolean queueEmpty=c.levelRenderer.hasRenderedAllChunks();
        // Vanilla actionbar lifetime is60clientticks;70 naturally expires the previous profile's
        // rebuild feedback and block-break particles, while >=40 actual BER frames prove visibility.
        boolean settled=air&&queueEmpty&&ticks-legacyVisibleTick>=70&&frame.frames()-legacyRenderBaseline>=40;
        if(!settled)legacySettledFrames=0;
        else if(frame.frames()!=legacyLastCheckedFrame)legacySettledFrames++;
        legacyLastCheckedFrame=frame.frames();
        diagnostic+=" captureAir="+air+" renderQueueEmpty="+queueEmpty+" visibleTicks="+(ticks-legacyVisibleTick)
                +" rendererFrames="+(frame.frames()-legacyRenderBaseline)+" settledFrames="+legacySettledFrames;
        return settled&&legacySettledFrames>=2;
    }
    private static int emptyHotbar(ServerPlayer p){for(int i=0;i<9;i++)if(p.getInventory().getItem(i).isEmpty())return i;throw new AssertionError("No genuinely empty recovery hotbar slot; earned inputs must remain intact: "+hands(p));}
    private static String hands(Player p){return "selected="+p.getInventory().selected+" main="+p.getMainHandItem()+" off="+p.getOffhandItem()+" carried="+p.containerMenu.getCarried()
            +" hotbar="+java.util.stream.IntStream.range(0,9).mapToObj(i->i+"="+p.getInventory().getItem(i)).toList();}
    private static void checkGui(GUIHeatingOven gui){
        var m=gui.getMenu();require(gui.fitsViewport()&&m.slots.size()==38&&m.slots.get(0).x==44&&m.slots.get(0).y==27&&m.slots.get(1).x==62&&m.slots.get(1).y==27
                &&m.slots.get(2).y==86&&m.slots.get(29).y==144&&m.getHeatScaled(69)<=69&&m.getBurnTimeScaled(70)<=70
                &&!m.slots.get(0).mayPlace(new ItemStack(Items.DIRT))&&!m.slots.get(1).mayPlace(new ItemStack(Items.DIRT)),"Original two-slot176x168/38-slot fuel GUI contract changed");
    }
    private static BlockPos core(){return cores[variant];}private static String name(){return variant==0?"firebox":"oven";}
    private static SolidFuelHeaterBlockEntity heater(){return heater(variant);}private static SolidFuelHeaterBlockEntity heater(int i){return(SolidFuelHeaterBlockEntity)level.getBlockEntity(cores[i]);}
    private static int count(ServerPlayer p,Item item){int n=0;for(var stack:p.getInventory().items)if(stack.is(item))n+=stack.getCount();return n;}
    private static int count(MachineAshpitBlockEntity pit,Item item){int n=0;for(int i=0;i<5;i++)if(pit.getInventory().getStackInSlot(i).is(item))n+=pit.getInventory().getStackInSlot(i).getCount();return n;}
    private static int find(GUIHeatingOven gui,Item item){for(int i=2;i<gui.getMenu().slots.size();i++)if(gui.getMenu().slots.get(i).getItem().is(item))return i;throw new AssertionError("Real heater GUI input absent "+item);}
    private static void mouse(GUIHeatingOven gui,int slot,int button){var s=gui.getMenu().slots.get(slot);double x=gui.getGuiLeft()+s.x+8,y=gui.getGuiTop()+s.y+8;require(gui.mouseClicked(x,y,button),"Actual GUI mouse click rejected");gui.mouseReleased(x,y,button);}
    private static void quick(Minecraft c,int slot){c.gameMode.handleInventoryMouseClick(c.player.containerMenu.containerId,slot,0,ClickType.QUICK_MOVE,c.player);}
    private static void select(Minecraft c,int slot){c.player.getInventory().selected=slot;c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft c,BlockPos at,Direction face){var result=c.gameMode.useItemOn(c.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5)),face,at,false));require(result.consumesAction(),"Actual solid-heater use rejected "+at+" result="+result+" hand="+c.player.getMainHandItem());}
    private static void sneakUse(Minecraft c,BlockPos at,Direction face){boolean old=c.player.input.shiftKeyDown,key=c.options.keyShift.isDown();c.player.input.shiftKeyDown=true;c.options.keyShift.setDown(true);c.player.setShiftKeyDown(true);c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(c.player,net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY));try{use(c,at,face);}finally{c.player.input.shiftKeyDown=old;c.options.keyShift.setDown(key);c.player.setShiftKeyDown(old);c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(c.player,old?net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY:net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));}}
    private static void teleport(ServerPlayer p,BlockPos at,Vec3 target){double x=at.getX()+.5,y=at.getY(),z=at.getZ()+.5,dx=target.x-x,dy=target.y-y-p.getEyeHeight(),dz=target.z-z;p.setDeltaMovement(Vec3.ZERO);p.teleportTo(level,x,y,z,(float)Math.toDegrees(Math.atan2(-dx,dz)),(float)-Math.toDegrees(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz))));}
    private static void capture(Minecraft c,String file){org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4);Screenshot.grab(c.gameDirectory,file,c.getMainRenderTarget(),m->saved.incrementAndGet());}
    private static void advance(int next){phase=next;confirmed.set(false);}
    private static void observe(Minecraft c,BooleanSupplier check){if(confirmed.get()||!probing.compareAndSet(false,true))return;int expected=phase,expectedVariant=variant;c.getSingleplayerServer().execute(()->{try{if(phase==expected&&variant==expectedVariant&&!confirmed.get()&&check.getAsBoolean())confirmed.set(true);}catch(Throwable e){failure.compareAndSet(null,e);}finally{probing.set(false);}});}
    private static void guarded(Runnable task){try{task.run();}catch(Throwable e){failure.compareAndSet(null,e);}}
    private static boolean jei(){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifySolidFuelHeaterClientSmoke").invoke(null);}catch(ReflectiveOperationException error){throw new AssertionError(error);}}
    private static void restore(ServerPlayer p){
        p.closeContainer();for(int i=0;i<36;i++)p.getInventory().setItem(i,inventory[i]);p.setItemInHand(InteractionHand.OFF_HAND,offhand);p.getInventory().selected=selected;p.removeAllEffects();for(var effect:effects)p.addEffect(new MobEffectInstance(effect));p.setHealth(health);p.setAbsorptionAmount(absorption);p.getFoodData().setFoodLevel(food);p.getFoodData().setSaturation(saturation);p.setRemainingFireTicks(fire);com.hbm_m.radiation.PlayerHandler.setPlayerRads(p,dose);com.hbm_m.extprop.HbmLivingProps.setRadEnv(p,radEnv);com.hbm_m.extprop.HbmLivingProps.setRadBuf(p,radBuf);p.setNoGravity(gravity);p.setInvulnerable(invulnerable);p.setDeltaMovement(Vec3.ZERO);p.teleportTo(level,previous.x,previous.y,previous.z,yaw,pitch);restored.set(true);
    }
    private static void require(boolean test,String message){if(!test)throw new AssertionError(message);}
}
