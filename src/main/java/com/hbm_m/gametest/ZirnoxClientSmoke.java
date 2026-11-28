package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNetProvider;
import com.hbm_m.api.network.UniNodespace;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineZirnoxBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineSteamTurbine;
import com.hbm_m.inventory.gui.GUIMachineZirnox;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ZirnoxRodItem;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real Survival menu packets and natural cold-start power; no injected heat, steam, FE, or epochs. */
public final class ZirnoxClientSmoke {
    private static final int WATER = 8000, CO2 = 15_000;
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static volatile int phase;
    private static int ticks, phaseTick, captures, rod, selected, coldReadyTicks;
    private static BlockPos core;
    private static ServerLevel level;
    private static Vec3 previous;
    private static float yaw, pitch, health, absorption, saturation, dose, radEnv, radBuf;
    private static int food, fire;
    private static boolean gravity, invulnerable;
    private static List<MobEffectInstance> effects;
    private static ItemStack offhand;
    private static final ItemStack[] inventory = new ItemStack[36], armor = new ItemStack[4];
    private static volatile long startedAt = Long.MIN_VALUE, stoppedAt, stoppedFuel, exportedFE;
    private static volatile String diagnostic = "not prepared";
    private static boolean sawNativeProvider;
    private static boolean scaledMouseProbed;
    private static final AtomicBoolean prepared = new AtomicBoolean(), confirmed = new AtomicBoolean(), probing = new AtomicBoolean(), restored = new AtomicBoolean();
    private static final AtomicInteger saved = new AtomicInteger();
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private ZirnoxClientSmoke() { }

    public static boolean verify(Minecraft c) {
        if (phase == 99) return true;
        if (++ticks > 1800) throw new AssertionError("ZIRNOX client exhausted1800ticks including restoration: phase="+phase+" "+diagnostic, failure.get());
        var server=c.getSingleplayerServer(); if (server==null || c.player==null || c.level==null) return false;
        var id=c.player.getUUID();
        if (phase<90 && (failure.get()!=null || ticks>1500)) {
            failure.compareAndSet(null,new AssertionError("ZIRNOX client timeout phase="+phase+" "+diagnostic)); beginRestore(c);
        }
        try {
            if (phase<90 && prepared.get()) { c.player.setNoGravity(true); c.player.setDeltaMovement(Vec3.ZERO); }
            if (phase==0) {
                if (c.screen!=null) return false;
                require(c.gameMode.getPlayerMode()==GameType.SURVIVAL,"ZIRNOX menu witness must use actual Survival");
                previous=c.player.position(); yaw=c.player.getYRot(); pitch=c.player.getXRot();
                core=c.player.blockPosition().offset(56,Math.min(220,c.player.getBlockY()+12)-c.player.getBlockY(),16);
                require(c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_zirnox.png")).isPresent(),"Missing original ZIRNOX GUI texture");
                require(net.minecraft.client.resources.language.I18n.exists("block.hbm_m.zirnox"),"Missing reactor name translation");
                advance(1); server.execute(()->guarded(()->prepare(server.getPlayerList().getPlayer(id))));
            } else if (phase==1 && prepared.get() && c.level.getBlockEntity(core) instanceof MachineZirnoxBlockEntity
                    && c.player.position().distanceTo(new Vec3(core.getX()+.5,core.getY()+1,core.getZ()-3.5))<.3) {
                select(c,8); if (!c.player.getMainHandItem().isEmpty()) return false;
                require(c.getBlockRenderer().getBlockModel(c.level.getBlockState(core))!=c.getModelManager().getMissingModel(),"Missing ZIRNOX world model");
                use(c,core.north(2).above(),Direction.NORTH); advance(2);
            } else if (phase==2 && c.screen instanceof GUIMachineZirnox gui) {
                checkGui(gui);
                if (!scaledMouseProbed && rod==0) {
                    if (!gui.getMenu().getCarried().isEmpty() || !gui.getMenu().getSlot(28).getItem().is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get())) return false;
                    clickSlot(gui,28); advance(21); return false;
                }
                if (rod==24) { advance(4); return false; }
                if (!gui.getMenu().getSlot(28+rod).getItem().is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get())) return false;
                quick(c,28+rod); advance(3);
            } else if (phase==21 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->server.getPlayerList().getPlayer(id).containerMenu.getCarried().is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get())
                        && server.getPlayerList().getPlayer(id).getInventory().getItem(9).isEmpty() && !reactor().isOn);
                // Same-slot pickup+putback inside250ms is vanilla PICKUP_ALL,
                // not a placement: let the real double-click interval expire.
                if (confirmed.get() && gui.getMenu().getCarried().is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get()) && ticks-phaseTick>=8) {
                    clickSlot(gui,28); advance(22);
                }
            } else if (phase==22 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->server.getPlayerList().getPlayer(id).containerMenu.getCarried().isEmpty()
                        && server.getPlayerList().getPlayer(id).getInventory().getItem(9).is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get()) && !reactor().isOn);
                if (confirmed.get() && gui.getMenu().getCarried().isEmpty() && gui.getMenu().getSlot(28).getItem().is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get())) {
                    scaledMouseProbed=true;
                    MainRegistry.LOGGER.info("HBM_ZIRNOX_SCALED_INPUT_PASS original203x256ArtAnd64Slots=true localUniformScale={} actualGuiWidth={} actualGuiHeight={} actualScaledMousePickupReleaseAndPutback=true noGlobalGuiSettingChange=true",gui.getViewportScale(),gui.width,gui.height);
                    advance(2);
                }
            } else if (phase==3 && c.screen instanceof GUIMachineZirnox gui) {
                final int loaded=rod;
                observe(c,()->reactor().getInventory().getStackInSlot(loaded).is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get())
                        && server.getPlayerList().getPlayer(id).getInventory().getItem(9+loaded).isEmpty() && !reactor().isOn);
                if (confirmed.get() && gui.getMenu().getSlot(loaded).getItem().is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get())
                        && gui.getMenu().getSlot(28+loaded).getItem().isEmpty()) { rod++; advance(2); }
            } else if (phase==4 && c.screen instanceof GUIMachineZirnox gui) {
                if (!gui.getMenu().getSlot(55).getItem().is(Items.WATER_BUCKET)) return false;
                quick(c,55); advance(5);
            } else if (phase==5 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->reactor().waterTank.getFill()==1000 && reactor().getInventory().getStackInSlot(27).is(Items.BUCKET)
                        && reactor().heat==0 && !reactor().isOn && fuelLife()==0);
                if (confirmed.get() && gui.getMenu().getBlockEntity().waterTank.getFill()==1000 && gui.getMenu().getSlot(27).getItem().is(Items.BUCKET)) {
                    quick(c,27); quick(c,56); advance(6);
                }
            } else if (phase==6 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->reactor().waterTank.getFill()==WATER-2 && reactor().getInventory().getStackInSlot(25).isEmpty()
                        && reactor().heat==0 && !reactor().isOn);
                if (confirmed.get() && gui.getMenu().getBlockEntity().waterTank.getFill()==WATER-2 && gui.getMenu().getSlot(25).getItem().isEmpty()) {
                    advance(61); server.execute(()->guarded(()->externalIdleWater(server.getPlayerList().getPlayer(id),true)));
                }
            } else if (phase==61 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->{
                    idleWaterInvoice(server.getPlayerList().getPlayer(id),WATER-1);
                    return true;
                });
                if (confirmed.get() && gui.getMenu().getBlockEntity().waterTank.getFill()==WATER-1
                        && gui.getMenu().getBlockEntity().heat==0 && gui.getMenu().getBlockEntity().co2Tank.isEmpty()) {
                    advance(62); server.execute(()->guarded(()->externalIdleWater(server.getPlayerList().getPlayer(id),false)));
                }
            } else if (phase==62 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->{
                    idleWaterInvoice(server.getPlayerList().getPlayer(id),WATER);
                    return true;
                });
                if (confirmed.get() && gui.getMenu().getBlockEntity().waterTank.getFill()==WATER
                        && gui.getMenu().getBlockEntity().heat==0 && gui.getMenu().getBlockEntity().co2Tank.isEmpty()) {
                    MainRegistry.LOGGER.info("HBM_ZIRNOX_IDLE_EXTERNAL_SYNC_PASS actualPlayerBarrel2mB=true native1ThenForge1=true clientDisplayed7999Then8000=true noCo2PressureHeatFuelOrSteamChanges=true noClockEdits=true finalWater8000=true");
                    quick(c,57); advance(7);
                }
            } else if (phase==7 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->reactor().co2Tank.getFill()==CO2 && reactor().waterTank.getFill()==WATER
                        && reactor().heat==0 && reactor().steamTank.isEmpty() && fuelLife()==0 && !reactor().isOn);
                boolean coldReady=confirmed.get() && gui.getMenu().getBlockEntity().co2Tank.getFill()==CO2 && gui.getMenu().getBlockEntity().waterTank.getFill()==WATER
                        && gui.getMenu().getSlot(26).getItem().is(ModItems.FLUID_BARREL.get()) && gui.getMenu().getSlot(27).getItem().is(ModItems.FLUID_BARREL.get());
                coldReadyTicks=coldReady?coldReadyTicks+1:0;
                // Let six complete client ticks render the synchronized cold
                // gauges; the phase age includes time before the S2C arrived.
                if (coldReadyTicks>6) {
                    checkGui(gui); capture(c,"hbm-zirnox-cold-gui.png"); control(gui); advance(8);
                }
            } else if (phase==8 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->{
                    invoice(); var be=reactor(); diagnostic="natural heat="+be.heat+" sourceSteam="+be.steamTank.getFill()+" FE="+turbine().getEnergyStored();
                    if (!be.isOn) return false;
                    if (startedAt==Long.MIN_VALUE) startedAt=level.getGameTime();
                    var node=UniNodespace.getNode(level,core.offset(3,1,0),FluidNetProvider.forFluid(ModFluids.SUPERHOTSTEAM.getSource()));
                    sawNativeProvider|=node!=null && node.net!=null && node.net.isProvider(be);
                    return level.getGameTime()-startedAt>=65 && be.heat>10_256 && turbine().getEnergyStored()>0 && barrel().getFluidTank().getFill()>0 && sawNativeProvider;
                });
                if (confirmed.get() && gui.getMenu().getBlockEntity().isOn && gui.getMenu().getBlockEntity().heat>10_256 && ticks-phaseTick>=8) {
                    checkGui(gui); capture(c,"hbm-zirnox-running-gui.png"); control(gui); advance(9);
                }
            } else if (phase==9 && c.screen instanceof GUIMachineZirnox gui) {
                observe(c,()->{
                    invoice(); if (reactor().isOn) return false;
                    if (stoppedAt==0) { stoppedAt=level.getGameTime(); stoppedFuel=fuelLife(); }
                    require(fuelLife()==stoppedFuel,"Actual control packet did not hold stopped source fuel");
                    return level.getGameTime()-stoppedAt>=15;
                });
                if (confirmed.get() && !gui.getMenu().getBlockEntity().isOn) {
                    c.player.closeContainer(); c.setScreen(null); advance(10);
                    server.execute(()->guarded(()->{
                        var p=server.getPlayerList().getPlayer(id); p.closeContainer();
                        p.teleportTo(level,turbinePos().getX()+.5,turbinePos().getY(),turbinePos().getZ()-3.5,0,10);
                    }));
                }
            } else if (phase==10 && c.screen==null && c.player.position().distanceTo(new Vec3(turbinePos().getX()+.5,turbinePos().getY(),turbinePos().getZ()-3.5))<.3) {
                select(c,7); if (!c.player.getMainHandItem().isEmpty()) return false;
                use(c,turbinePos(),Direction.NORTH); advance(11);
            } else if (phase==11 && c.screen instanceof GUIMachineSteamTurbine gui && gui.getMenu().getEnergyStored()>0 && ticks-phaseTick>=10) {
                require(gui.fitsViewport() && gui.getMenu().slots.size()==43,"Earned turbine GUI clipped or omitted actual slots");
                capture(c,"hbm-zirnox-turbine-gui.png"); advance(12);
                server.execute(()->guarded(()->{
                    invoice(); var energy=turbine().getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                    long before=turbine().getEnergyStored(); int preview=energy.extractEnergy(1000,true);
                    require(preview>0 && turbine().getEnergyStored()==before,"External FE simulation changed earned reactor power");
                    exportedFE=energy.extractEnergy(1000,false);
                    require(exportedFE==preview && before-turbine().getEnergyStored()==exportedFE,"Actual Forge export did not debit paid power exactly");
                    invoice(); server.getPlayerList().getPlayer(id).closeContainer();
                    server.getPlayerList().getPlayer(id).teleportTo(level,core.getX()+10.5,core.getY()+6,core.getZ()+11.5,151,18);
                    confirmed.set(true);
                }));
            } else if (phase==12 && confirmed.get() && c.screen==null && exportedFE>0 && ticks-phaseTick>=15
                    && c.player.position().distanceTo(new Vec3(core.getX()+10.5,core.getY()+6,core.getZ()+11.5))<.3) {
                capture(c,"hbm-zirnox-power-world.png");
                MainRegistry.LOGGER.info("HBM_ZIRNOX_CLIENT_INVOICE_PASS actual83CellVessel=true real24FreshNaturalRodsViaSurvivalShiftClick=true actualWaterBucket1000WaterBarrel6998ExternalPlayerBarrel2AndCo2Barrel15000=true actualIdleNativeAndForgeWaterSync=true actual64Slot203x256Gui=true actualControlButtonC2SStartStop=true actual65NaturalColdStartAnd15StoppedEpochs=true noHeatSteamFEEpochInjection=true nativeRemotePortFourDuctsTurbineAndHotBarrel=true exact8000Water15000Co2=true exact18HEPerConvertedMb=true exportedFE={} actualTurbine43SlotGui=true",exportedFE);
                beginRestore(c);
            } else if (phase==90 && restored.get() && c.player.position().distanceTo(previous)<.3) {
                for (int i=0;i<36;i++) if (!ItemStack.matches(inventory[i],c.player.getInventory().getItem(i))) return false;
                for (int i=0;i<4;i++) if (!ItemStack.matches(armor[i],c.player.getInventory().armor.get(i))) return false;
                if (!ItemStack.matches(offhand,c.player.getOffhandItem()) || saved.get()!=captures) return false;
                c.player.getInventory().selected=selected; c.player.setNoGravity(gravity); c.player.setDeltaMovement(Vec3.ZERO);
                if (failure.get()!=null) { phase=98; throw new AssertionError("ZIRNOX client failed; player state restored",failure.get()); }
                phase=99;
                MainRegistry.LOGGER.info("HBM_ZIRNOX_CLIENT_PASS actualSurvivalMenuAndControlPackets=true actualNaturalFiniteFuelPower=true exactResourceAccounting=true coldRunningTurbineWorldScreenshots=true completeInventoryArmorEffectsRadiationAndInvulnerabilityRestored=true captures={}",captures);
                return true;
            }
        } catch (Throwable error) {
            if (phase>=90) throw error instanceof AssertionError assertion ? assertion : new AssertionError(error);
            failure.compareAndSet(null,error); beginRestore(c);
        }
        return false;
    }

    private static void prepare(ServerPlayer p) {
        require(p!=null,"Client test player missing"); level=p.serverLevel(); p.closeContainer(); selected=p.getInventory().selected;
        gravity=p.isNoGravity(); invulnerable=p.isInvulnerable(); health=p.getHealth(); absorption=p.getAbsorptionAmount();
        food=p.getFoodData().getFoodLevel(); saturation=p.getFoodData().getSaturationLevel(); fire=p.getRemainingFireTicks();
        dose=com.hbm_m.radiation.PlayerHandler.getPlayerRads(p); radEnv=com.hbm_m.extprop.HbmLivingProps.getRadEnv(p); radBuf=com.hbm_m.extprop.HbmLivingProps.getRadBuf(p);
        effects=p.getActiveEffects().stream().map(MobEffectInstance::new).toList(); offhand=p.getOffhandItem().copy();
        for (int i=0;i<36;i++) { inventory[i]=p.getInventory().getItem(i).copy(); p.getInventory().setItem(i,ItemStack.EMPTY); }
        for (int i=0;i<4;i++) armor[i]=p.getInventory().armor.get(i).copy();
        p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY); p.setInvulnerable(true); p.setNoGravity(true);
        for (int x=-3;x<=11;x++) for (int z=-4;z<=4;z++) for (int y=-1;y<=6;y++)
            level.setBlock(core.offset(x,y,z),(y==-1?Blocks.SEA_LANTERN:Blocks.AIR).defaultBlockState(),3);
        var be=ZirnoxPowerGameTests.place(level,core);
        require(be.heat==0 && be.pressure==0 && be.waterTank.isEmpty() && be.co2Tank.isEmpty() && be.steamTank.isEmpty() && !be.isOn,"Client source inherited usable process resources");
        level.setBlockAndUpdate(turbinePos(),ModBlocks.STEAM_TURBINE.get().defaultBlockState());
        require(turbine().configureInput(ModFluids.SUPERHOTSTEAM.getSource()) && turbine().getEnergyStored()==0 && turbine().getTanks()[0].isEmpty() && turbine().getTanks()[1].isEmpty(),"Client turbine inherited paid stock");
        level.setBlockAndUpdate(barrelPos(),ModBlocks.BARREL_STEEL.get().defaultBlockState());
        barrel().getFluidTank().setTankType(ModFluids.HOTSTEAM.getSource()); while (barrel().getMode()!=2) barrel().handleModeButton();
        duct(core.offset(3,1,0),ModFluids.SUPERHOTSTEAM.getSource()); duct(core.offset(4,1,0),ModFluids.SUPERHOTSTEAM.getSource());
        duct(core.offset(6,1,0),ModFluids.HOTSTEAM.getSource()); duct(core.offset(7,1,0),ModFluids.HOTSTEAM.getSource());
        for (int i=0;i<24;i++) p.getInventory().setItem(9+i,new ItemStack(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get()));
        p.getInventory().setItem(0,new ItemStack(Items.WATER_BUCKET)); p.getInventory().setItem(1,finiteBarrel(Fluids.WATER,WATER-1002));
        p.getInventory().setItem(2,finiteBarrel(ModFluids.CARBONDIOXIDE.getSource(),CO2)); p.getInventory().setItem(3,finiteBarrel(Fluids.WATER,2)); p.getInventory().selected=8;
        p.teleportTo(level,core.getX()+.5,core.getY()+1,core.getZ()-3.5,0,5);
        p.getInventory().setChanged(); p.inventoryMenu.broadcastChanges(); prepared.set(true);
    }
    private static void duct(BlockPos at,Fluid fluid) {
        level.setBlockAndUpdate(at,ModBlocks.FLUID_DUCT.get().defaultBlockState()); ((FluidDuctBlockEntity)level.getBlockEntity(at)).setFluidType(fluid);
        level.setBlockAndUpdate(at,((FluidDuctBlock)ModBlocks.FLUID_DUCT.get()).getConnectionState(level,at));
    }
    private static ItemStack finiteBarrel(Fluid fluid,int amount) {
        var handler=new ItemStack(ModItems.FLUID_BARREL.get()).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        require(handler.fill(new FluidStack(fluid,amount),EXECUTE)==amount,"Finite input barrel exceeded real item capacity"); return handler.getContainer().copy();
    }
    private static void idleWaterInvoice(ServerPlayer player,int expectedTank) {
        var r=reactor(); var source=player.getInventory().getItem(3).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        var remaining=source.getFluidInTank(0);
        require(r.waterTank.getFill()==expectedTank && r.waterTank.getFill()+remaining.getAmount()==WATER
                && r.co2Tank.isEmpty() && r.heat==0 && r.pressure==0 && r.steamTank.isEmpty() && !r.isOn && fuelLife()==0,
                "Stopped external-water sync proof changed finite material or was masked by CO2, pressure, heat, steam, or fuel work");
    }
    private static void externalIdleWater(ServerPlayer player,boolean nativeRoute) {
        idleWaterInvoice(player,nativeRoute?WATER-2:WATER-1);
        var source=player.getInventory().getItem(3).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        var paid=source.drain(1,EXECUTE);
        require(paid.getFluid()==Fluids.WATER && paid.getAmount()==1,"Actual finite player barrel did not pay the external-water unit");
        if (nativeRoute) require(reactor().transferFluid(Fluids.WATER,0,1)==0,"Idle native water receiver rejected actual paid supply");
        else require(reactor().getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(paid,EXECUTE)==1,
                "Idle Forge water port rejected actual paid supply");
        player.getInventory().setItem(3,source.getContainer().copy()); player.containerMenu.broadcastChanges();
        idleWaterInvoice(player,nativeRoute?WATER-1:WATER);
    }
    private static BlockPos turbinePos() { return core.offset(5,1,0); }
    private static BlockPos barrelPos() { return core.offset(8,1,0); }
    private static MachineZirnoxBlockEntity reactor() { return (MachineZirnoxBlockEntity)level.getBlockEntity(core); }
    private static MachineSteamTurbineBlockEntity turbine() { return (MachineSteamTurbineBlockEntity)level.getBlockEntity(turbinePos()); }
    private static BarrelSteelBlockEntity barrel() { return (BarrelSteelBlockEntity)level.getBlockEntity(barrelPos()); }
    private static long fuelLife() { return ZirnoxPowerGameTests.fuelLife(reactor()); }
    private static void invoice() {
        var r=reactor(); var t=turbine(); long hot=(long)t.getTanks()[1].getFill()+barrel().getFluidTank().getFill();
        require(r.isFacilityReady() && r.isProcessingStateValid() && r.co2Tank.getFill()==CO2
                && 10L*(r.waterTank.getFill()+r.steamTank.getFill()+t.getTanks()[0].getFill())+hot==10L*WATER,
                "Actual client source/duct/turbine/barrel lost or duplicated finite water/CO2/steam");
        require(hot%10==0 && t.getEnergyStored()+exportedFE==hot/10*18 && fuelLife()%92==0,"Actual client fuel/paid first-stage power invoice changed");
    }
    private static void checkGui(GUIMachineZirnox gui) {
        require(gui.fitsViewport() && gui.getMenu().slots.size()==64,"Locally fitted source203x256/64slot ZIRNOX GUI clipped viewport");
        for (var slot:gui.getMenu().slots) require(slot.x>=1 && slot.y>=1 && slot.x+17<=203 && slot.y+17<=256,"ZIRNOX slot escapes original artwork");
        require(!gui.getTitle().getString().equals("block.hbm_m.zirnox"),"Reactor menu displays untranslated language key");
    }
    private static void control(GUIMachineZirnox gui) {
        double x=gui.controlButtonX(),y=gui.controlButtonY();
        require(gui.mouseClicked(x,y,0),"Actual ZIRNOX source control button was not clickable"); gui.mouseReleased(x,y,0);
    }
    private static void clickSlot(GUIMachineZirnox gui,int slot) {
        double x=gui.slotCenterX(slot),y=gui.slotCenterY(slot);
        require(gui.mouseClicked(x,y,0),"Actual scaled inventory mouse click was not handled"); gui.mouseReleased(x,y,0);
    }
    private static void quick(Minecraft c,int slot) { c.gameMode.handleInventoryMouseClick(c.player.containerMenu.containerId,slot,0,ClickType.QUICK_MOVE,c.player); }
    private static void use(Minecraft c,BlockPos at,Direction side) {
        require(c.gameMode.useItemOn(c.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(side.getStepX()*.5,side.getStepY()*.5,side.getStepZ()*.5),side,at,false)).consumesAction(),"Actual world right-click did not open facility menu");
    }
    private static void select(Minecraft c,int slot) { c.player.getInventory().selected=slot; c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot)); }
    private static void advance(int next) { phase=next; phaseTick=ticks; confirmed.set(false); }
    private static void observe(Minecraft c,BooleanSupplier check) {
        if (confirmed.get() || !probing.compareAndSet(false,true)) return; int current=phase;
        c.getSingleplayerServer().execute(()->{try {if (phase==current && check.getAsBoolean()) confirmed.set(true);} catch(Throwable error) {failure.compareAndSet(null,error);} finally {probing.set(false);}});
    }
    private static void guarded(Runnable action) { try {action.run();} catch(Throwable error) {failure.compareAndSet(null,error);} }
    private static void capture(Minecraft c,String name) { captures++; org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4); Screenshot.grab(c.gameDirectory,name,c.getMainRenderTarget(),ignored->saved.incrementAndGet()); }
    private static void beginRestore(Minecraft c) {
        if (phase>=90) return; c.player.closeContainer(); c.setScreen(null); advance(90); var id=c.player.getUUID();
        c.getSingleplayerServer().execute(()->{
            try {
                var p=c.getSingleplayerServer().getPlayerList().getPlayer(id); p.closeContainer();
                if (level!=null && core!=null) {
                    if (level.getBlockEntity(core) instanceof MachineZirnoxBlockEntity be) {
                        be.isOn=false; for(int i=0;i<28;i++) be.getInventory().setStackInSlot(i,ItemStack.EMPTY);
                    }
                    for (var at:List.of(core,turbinePos(),barrelPos(),core.offset(3,1,0),core.offset(4,1,0),core.offset(6,1,0),core.offset(7,1,0))) level.destroyBlock(at,false);
                }
                if (effects!=null) {
                    for(int i=0;i<36;i++) p.getInventory().setItem(i,inventory[i]); for(int i=0;i<4;i++) p.getInventory().armor.set(i,armor[i]);
                    p.setItemInHand(InteractionHand.OFF_HAND,offhand); p.getInventory().selected=selected;
                    p.removeAllEffects(); for(var effect:effects) p.addEffect(new MobEffectInstance(effect));
                    p.setHealth(health); p.setAbsorptionAmount(absorption); p.getFoodData().setFoodLevel(food); p.getFoodData().setSaturation(saturation); p.setRemainingFireTicks(fire);
                    com.hbm_m.radiation.PlayerHandler.setPlayerRads(p,dose); com.hbm_m.extprop.HbmLivingProps.setRadEnv(p,radEnv); com.hbm_m.extprop.HbmLivingProps.setRadBuf(p,radBuf);
                    p.setNoGravity(gravity); p.setInvulnerable(invulnerable); p.setDeltaMovement(Vec3.ZERO); p.teleportTo(level,previous.x,previous.y,previous.z,yaw,pitch);
                }
                p.inventoryMenu.broadcastChanges(); restored.set(true);
            } catch(Throwable error) {failure.compareAndSet(null,error); MainRegistry.LOGGER.error("ZIRNOX client restoration failed",error);}
        });
    }
    private static void require(boolean ok,String message) { if(!ok) throw new AssertionError(message); }
}
